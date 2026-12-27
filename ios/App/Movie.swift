import AVFoundation

// Decode on a separate track so protected playback isn't intercepted.
// Resynchronize after seeks instead of replaying stale speech.
actor Movie {
    private let asset: AVURLAsset
    private var reader: AVAssetReader?
    private var output: AVAssetReaderTrackOutput?
    private var cursor = -1.0
    private let audio = MonoAudio()
    init(url: URL) { asset = AVURLAsset(url: url) }

    func read(at time: Double) async throws -> (samples: [Float], reset: Bool, end: Bool) {
        let reset = cursor < 0 || time < cursor - 1.6 || time > cursor + 1
        if reset {
            reader?.cancelReading()
            guard let track = try await asset.loadTracks(withMediaType: .audio).first else { throw CaptionError.media }
            let reader = try AVAssetReader(asset: asset)
            let output = AVAssetReaderTrackOutput(track: track, outputSettings: [AVFormatIDKey: kAudioFormatLinearPCM])
            guard reader.canAdd(output) else { throw CaptionError.media }
            reader.add(output)
            reader.timeRange = CMTimeRange(start: CMTime(seconds: time, preferredTimescale: 16000),
                                           duration: .positiveInfinity)
            guard reader.startReading() else { throw CaptionError.media }
            self.reader = reader
            self.output = output
            cursor = time
        }
        var samples: [Float] = []
        while cursor < time + 1, let buffer = output?.copyNextSampleBuffer() {
            try Task.checkCancellation()
            samples += audio.samples(buffer)
            cursor = buffer.presentationTimeStamp.seconds + buffer.duration.seconds
        }
        if reader?.status == .failed { throw CaptionError.media }
        return (samples, reset, reader?.status == .completed)
    }
}
