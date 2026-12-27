import AVFoundation
import CryptoKit
import Darwin
import Security

// Each caption session has a new loopback port and encryption key. The first
// Keychain access group is shared only by the app and its signed extension.
final class AudioPipe {
    private let fd = socket(AF_INET, SOCK_DGRAM, 0)
    private var key: SymmetricKey?
    private var reader = false
    private var sequence: UInt64 = 0
    private var buffer = [UInt8](repeating: 0, count: 8192)
    private let item: [String: Any] = [
        kSecClass as String: kSecClassGenericPassword,
        kSecAttrService as String: "OpenTrans.audio",
        kSecAttrAccount as String: "current"
    ]

    private func configure(port: UInt16, receive: Bool) -> UInt16? {
        guard fd >= 0, fcntl(fd, F_SETFL, O_NONBLOCK) == 0 else { return nil }
        var address = sockaddr_in()
        address.sin_len = UInt8(MemoryLayout<sockaddr_in>.size)
        address.sin_family = sa_family_t(AF_INET)
        address.sin_addr.s_addr = inet_addr("127.0.0.1")
        address.sin_port = port.bigEndian
        var length = socklen_t(MemoryLayout<sockaddr_in>.size)
        let ok = withUnsafeMutablePointer(to: &address) { ptr in
            ptr.withMemoryRebound(to: sockaddr.self, capacity: 1) {
                if receive {
                    return Darwin.bind(fd, $0, length) == 0 && getsockname(fd, $0, &length) == 0
                }
                return Darwin.connect(fd, $0, length) == 0
            }
        }
        return ok ? UInt16(bigEndian: address.sin_port) : nil
    }

    func openReader() -> Bool {
        guard let port = configure(port: 0, receive: true) else { return false }
        let secret = SymmetricKey(size: .bits256)
        var data = Data([UInt8(port >> 8), UInt8(truncatingIfNeeded: port)])
        secret.withUnsafeBytes { data.append(contentsOf: $0) }
        var entry = item
        entry[kSecValueData as String] = data
        entry[kSecAttrAccessible as String] = kSecAttrAccessibleWhenUnlockedThisDeviceOnly
        SecItemDelete(item as CFDictionary)
        guard SecItemAdd(entry as CFDictionary, nil) == errSecSuccess else { return false }
        key = secret
        reader = true
        return true
    }

    func openWriter() -> Bool {
        var query = item
        query[kSecReturnData as String] = true
        var result: CFTypeRef?
        guard SecItemCopyMatching(query as CFDictionary, &result) == errSecSuccess,
              let data = result as? Data, data.count == 34 else { return false }
        let port = UInt16(data[0]) << 8 | UInt16(data[1])
        guard port > 0, configure(port: port, receive: false) != nil else { return false }
        key = SymmetricKey(data: data.suffix(32))
        return true
    }

    private func writePacket(_ bytes: Data) -> Bool {
        guard let key else { return false }
        sequence += 1
        var body = withUnsafeBytes(of: sequence.bigEndian) { Data($0) }
        body.append(bytes)
        guard let packet = try? AES.GCM.seal(body, using: key).combined else { return false }
        let n = packet.withUnsafeBytes { Darwin.send(fd, $0.baseAddress, $0.count, 0) }
        return n == packet.count || (n < 0 && (errno == EAGAIN || errno == ENOBUFS))
    }

    func send(_ audio: [Float]) -> Bool {
        audio.withUnsafeBytes { raw in
            for offset in stride(from: 0, to: raw.count, by: 4096) {
                if !writePacket(Data(raw[offset..<min(offset+4096, raw.count)])) { return false }
            }
            return true
        }
    }

    func drain() -> [Float]? {
        guard let key else { return nil }
        var samples = [Float]()
        for _ in 0..<64 {
            let n = buffer.withUnsafeMutableBytes { recv(fd, $0.baseAddress, $0.count, 0) }
            if n < 0 { break }
            guard let box = try? AES.GCM.SealedBox(combined: Data(buffer.prefix(n))),
                  let body = try? AES.GCM.open(box, using: key),
                  body.count >= 8, body.count.isMultiple(of: 4) else { continue }
            let order = body.prefix(8).reduce(UInt64(0)) { ($0 << 8) | UInt64($1) }
            guard order > sequence else { continue }
            sequence = order
            if body.count == 8 { return nil }
            body.withUnsafeBytes { raw in
                for offset in stride(from: 8, to: raw.count, by: 4) {
                    samples.append(raw.loadUnaligned(fromByteOffset: offset, as: Float.self))
                }
            }
        }
        return samples
    }

    deinit {
        if reader { SecItemDelete(item as CFDictionary) }
        else if key != nil { _ = writePacket(Data()) }
        if fd >= 0 { close(fd) }
    }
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
