import SwiftUI
import Translation
import AVKit

struct Job: Identifiable {
    let id = UUID()
    let phrase: Phrase
    let target: String
    func language(_ code: String) -> Locale.Language {
        Locale.Language(identifier: code == "zh" ? "zh-Hans" : code)
    }
}

@MainActor
final class Session: ObservableObject {
    @Published var active = false
    @Published var player: AVPlayer?
    @Published var caption = ""
    @Published var original = ""
    private var timeline = CaptionTimeline()
    @Published var notice = ""
    @Published var job: Job?
    let floating = Floating()
    private let speech = Speech()
    private var pipe: AudioPipe?
    private var file: URL?
    private var producer: Task<Void, Never>?
    private var consumer: Task<Void, Never>?
    private var expiry: Task<Void, Never>?
    private var settings = Settings()
    private var generation = UUID()
    private var waiting: Phrase?
    private var remote: Task<Void, Never>?
    private var dialogue = Dialogue()
    private var switched = false

    func begin(_ config: Settings, url: URL?) {
        stop()
        settings = config
        let stream = AsyncStream<([Float],UUID)>.makeStream(bufferingPolicy: .bufferingNewest(1))
        active = true
        do {
            let audio = AVAudioSession.sharedInstance()
            try audio.setCategory(.playback, mode: .default, options: url == nil ? [.mixWithOthers] : [])
            try audio.setActive(true)
            var movie: Movie?
            if let url {
                if url.startAccessingSecurityScopedResource() { file = url }
                movie = Movie(url: url)
                player = AVPlayer(url: url)
                player?.play()
            } else {
                let pipe = AudioPipe()
                guard pipe.openReader() else { stop(String(localized: "Audio connection failed. Check your signing settings.")); return }
                self.pipe = pipe
                floating.prepare()
                floating.closed = { [weak self] in self?.stop(String(localized: "Also stop the broadcast in Control Center.")) }
                floating.failed = { [weak self] in self?.notice = String(localized: "Cannot open the caption window. Try again shortly.") }
            }
            show(String(localized: "Waiting for video audio…"))
            producer = Task {
                defer { stream.continuation.finish() }
                var chunk = Chunk()
                var lastAudio = Date()
                while !Task.isCancelled {
                    do {
                        try await Task.sleep(for: .milliseconds(80))
                        var samples: [Float] = []
                        var end = false
                        if let movie, let player {
                            if player.status == .failed || player.currentItem?.status == .failed { throw CaptionError.media }
                            let time = player.currentTime().seconds
                            guard player.rate > 0, time.isFinite else { continue }
                            let part = try await movie.read(at: max(0,time))
                            try Task.checkCancellation()
                            if part.reset {
                                generation = UUID()
                                chunk = Chunk()
                                job = nil
                                waiting = nil
                                resetCaptions()
                            }
                            samples = part.samples
                            end = part.end
                        } else if let pipe {
                            guard let next = pipe.drain() else { stop(String(localized: "Broadcast ended.")); return }
                            samples = next
                            if floating.paused { chunk = Chunk(); continue }
                            if samples.contains(where: { abs($0) > 0.005 }) { lastAudio = Date() }
                            if Date().timeIntervalSince(lastAudio) > 10 && timeline.current == nil && timeline.pending == nil {
                                show(String(localized: "No audio. Check the broadcast and video playback."))
                                lastAudio = Date()
                            }
                        }
                        if let audio = chunk.append(samples, end: end) {
                            stream.continuation.yield((audio,generation))
                        }
                    } catch {
                        if !Task.isCancelled { stop(String(localized: "Cannot read audio from this video.")) }
                        return
                    }
                }
            }
            consumer = Task {
                for await (samples, token) in stream.stream {
                    do {
                        guard let phrase = try await speech.decode(samples), token == generation, !Task.isCancelled else { continue }
                        if job != nil || remote != nil {
                            waiting = phrase
                            preview(phrase)
                        } else { submit(phrase) }
                    } catch {
                        guard token == generation && !Task.isCancelled else { continue }
                        if case CaptionError.model = error { stop(String(localized: "Speech model missing. Run prepare.sh and rebuild.")) }
                        else { stop(String(localized: "Translation failed. Check the address, model and credentials.")) }
                        return
                    }
                }
            }
        } catch { stop(String(localized: "Cannot start the audio session.")) }
    }

    // Recognition keeps running while a single translation is in flight.
    private func submit(_ phrase: Phrase) {
        if phrase.source == settings.target {
            dialogue = Dialogue()
            display(phrase, phrase.text)
            return
        }
        preview(phrase)
        if settings.engine == .device {
            job = Job(phrase: phrase, target: settings.target)
            return
        }
        if let hit = dialogue.lookup(phrase, now: ProcessInfo.processInfo.systemUptime) {
            dialogue.remember(phrase, result: hit)
            display(phrase, hit)
            return
        }
        let token = generation
        remote = Task {
            do {
                let result = try await settings.translate(phrase, context: dialogue.previous)
                guard generation == token, !Task.isCancelled else { return }
                remote = nil
                dialogue.remember(phrase, result: result)
                display(phrase, result)
                nextPhrase()
            } catch {
                guard generation == token, !Task.isCancelled else { return }
                remote = nil
                guard settings.fallback else {
                    stop(String(localized: "Translation failed. Check the address, model and credentials."))
                    return
                }
                settings.engine = .device
                settings.key = ""
                dialogue = Dialogue()
                switched = true
                notice = String(localized: "Server unavailable. Using Apple Translation for this session.")
                job = Job(phrase: phrase, target: settings.target)
            }
        }
    }

    private func nextPhrase() {
        if let waiting { self.waiting = nil; submit(waiting) }
    }

    func finish(_ done: Job, result: String?) {
        guard job?.id == done.id else { return }
        job = nil
        if let result { display(done.phrase, result) }
        else {
            notice = String(localized: "Check your language packs. Showing the original text.")
            enqueue(done.phrase, done.phrase.text)
        }
        nextPhrase()
    }

    private func display(_ phrase: Phrase, _ text: String) {
        notice = switched ? String(localized: "Server unavailable. Using Apple Translation for this session.") : ""
        enqueue(phrase, text)
    }

    private func preview(_ phrase: Phrase) {
        guard settings.dual && phrase.source != settings.target else { return }
        timeline.preview(phrase.text)
        refresh()
    }

    private func enqueue(_ phrase: Phrase, _ text: String) {
        timeline.finish(phrase.text, text)
        refresh()
    }

    private func refresh() {
        expiry?.cancel()
        expiry = nil
        let now = Int(ProcessInfo.processInfo.systemUptime * 1000)
        timeline.advance(now, extraSeconds: settings.extraSeconds)
        if let line = timeline.current {
            show(line.translation, source: settings.dual && line.original != line.translation ? line.original : "")
        } else { show(timeline.pending ?? "") }
        guard let next = timeline.next else { return }
        expiry = Task { [weak self] in
            do { try await Task.sleep(for: .milliseconds(max(1, next - now))) }
            catch { return }
            guard !Task.isCancelled else { return }
            self?.refresh()
        }
    }

    private func show(_ value: String, source: String = "") {
        guard original != source || caption != value else { return }
        original = source
        caption = value
        if pipe != nil { floating.render(value, original: source) }
    }

    private func resetCaptions() {
        remote?.cancel()
        remote = nil
        dialogue = Dialogue()
        expiry?.cancel()
        expiry = nil
        timeline = CaptionTimeline()
        show("")
    }

    func stop(_ message: String = "") {
        generation = UUID()
        producer?.cancel()
        consumer?.cancel()
        resetCaptions()
        producer = nil
        consumer = nil
        pipe = nil
        job = nil
        waiting = nil
        player?.pause()
        player = nil
        file?.stopAccessingSecurityScopedResource()
        file = nil
        floating.stop()
        if active { try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation) }
        active = false
        switched = false
        settings = Settings()
        notice = message
    }
}
