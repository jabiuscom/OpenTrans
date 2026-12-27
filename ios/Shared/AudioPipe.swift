import AVFoundation
import Darwin

// Named pipe in the signed App Group. Only the FIFO name lives on disk.
// Producer never blocks ReplayKit and never stores audio for a future reader.
final class AudioPipe {
    private var fd: Int32 = -1
    private var received = false
    private var path: String? {
        guard let group = Bundle.main.infoDictionary?["OTGroup"] as? String else { return nil }
        return FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: group)?
            .appendingPathComponent("live.pcm").path
    }

    func openReader() -> Bool {
        guard let path else { return false }
        unlink(path)
        guard mkfifo(path, 0o600) == 0 else { return false }
        fd = open(path, O_RDONLY | O_NONBLOCK | O_NOFOLLOW)
        return fd >= 0
    }

    func openWriter() -> Bool {
        guard let path else { return false }
        fd = open(path, O_WRONLY | O_NONBLOCK | O_NOFOLLOW)
        return fd >= 0 && fcntl(fd, F_SETNOSIGPIPE, 1) == 0
    }

    func send(_ audio: [Float]) -> Bool {
        audio.withUnsafeBytes { raw in
            guard let start = raw.baseAddress else { return true }
            var offset = 0
            while offset < raw.count {
                let n = write(fd, start.advanced(by: offset), min(512, raw.count - offset))
                if n <= 0 { return errno == EAGAIN }
                offset += n
            }
            return true
        }
    }

    func drain() -> [Float]? {
        var buffer = [Float](repeating: 0, count: 8192)
        let count = buffer.withUnsafeMutableBytes { read(fd, $0.baseAddress, $0.count) }
        if count == 0 && received { return nil }
        if count > 0 { received = true }
        return count > 0 ? Array(buffer.prefix(count / 4)) : []
    }

    deinit { if fd >= 0 { close(fd) } }
}

final class MonoAudio {
    private let format = AVAudioFormat(standardFormatWithSampleRate: 16000, channels: 1)!
    private var converter: AVAudioConverter?

    func samples(_ sample: CMSampleBuffer) -> [Float] {
        let frames = CMSampleBufferGetNumSamples(sample)
        guard frames > 0, let desc = CMSampleBufferGetFormatDescription(sample),
              let asbd = CMAudioFormatDescriptionGetStreamBasicDescription(desc),
              let input = AVAudioFormat(streamDescription: asbd),
              let pcm = AVAudioPCMBuffer(pcmFormat: input, frameCapacity: AVAudioFrameCount(frames))
        else { return [] }
        pcm.frameLength = pcm.frameCapacity
        do { try sample.copyPCMData(fromRange: 0..<frames, into: pcm.mutableAudioBufferList) }
        catch { return [] }
        if converter?.inputFormat != input {
            converter = AVAudioConverter(from: input, to: format)
        }
        let capacity = AVAudioFrameCount(ceil(Double(frames) * 16000 / input.sampleRate)) + 64
        guard let converter, let out = AVAudioPCMBuffer(pcmFormat: format, frameCapacity: capacity) else { return [] }
        var supplied = false
        let status = converter.convert(to: out, error: nil) { _, flag in
            if supplied { flag.pointee = .noDataNow; return nil }
            supplied = true
            flag.pointee = .haveData
            return pcm
        }
        guard status != .error, let channel = out.floatChannelData else { return [] }
        return Array(UnsafeBufferPointer(start: channel[0], count: Int(out.frameLength)))
    }
}
