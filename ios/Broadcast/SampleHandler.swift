import ReplayKit

final class SampleHandler: RPBroadcastSampleHandler {
    private var pipe: AudioPipe?
    private let audio = MonoAudio()

    override func broadcastStarted(withSetupInfo setupInfo: [String: NSObject]?) {
        let output = AudioPipe()
        guard output.openWriter() else { stop(); return }
        pipe = output
    }

    override func processSampleBuffer(_ sampleBuffer: CMSampleBuffer, with type: RPSampleBufferType) {
        guard type == .audioApp, let pipe else { return }
        if !pipe.send(audio.samples(sampleBuffer)) { stop() }
    }

    override func broadcastFinished() { pipe = nil }

    private func stop() {
        pipe = nil
        finishBroadcastWithError(NSError(domain: "OpenTrans", code: 1,
            userInfo: [NSLocalizedDescriptionKey: "Open OpenTrans and start live captions first."]))
    }
}
