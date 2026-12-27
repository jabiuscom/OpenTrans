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
                guard pipe.openReader() else { stop("오디오 연결 실패 · 서명 설정을 확인하세요"); return }
                self.pipe = pipe
                floating.prepare()
                floating.closed = { [weak self] in self?.stop("제어 센터에서 화면 방송도 종료하세요.") }
                floating.failed = { [weak self] in self?.notice = "작은 창을 시작할 수 없습니다. 잠시 후 다시 시도하세요." }
            }
            show("영상 소리를 기다리는 중…")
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
                            guard let next = pipe.drain() else { stop("방송이 종료되었습니다."); return }
                            samples = next
                            if floating.paused { chunk = Chunk(); continue }
                            if samples.contains(where: { abs($0) > 0.005 }) { lastAudio = Date() }
                            if Date().timeIntervalSince(lastAudio) > 10 && timeline.current == nil && timeline.pending == nil {
                                show("소리가 없습니다 · 방송과 재생 상태를 확인하세요")
                                lastAudio = Date()
                            }
                        }
                        if let audio = chunk.append(samples, end: end) {
                            stream.continuation.yield((audio,generation))
                        }
                    } catch {
                        if !Task.isCancelled { stop("이 영상의 오디오를 읽을 수 없습니다.") }
                        return
                    }
                }
            }
            consumer = Task {
                for await (samples, token) in stream.stream {
                    do {
                        guard let phrase = try await speech.decode(samples), token == generation, !Task.isCancelled else { continue }
                        if settings.engine == .device {
                            if job != nil { waiting = phrase }
                            else { local(phrase) }
                        } else {
                            preview(phrase)
                            let result = phrase.source == settings.target ? phrase.text : try await settings.translate(phrase)
                            if token == generation && !Task.isCancelled { display(phrase, result) }
                        }
                    } catch {
                        guard token == generation && !Task.isCancelled else { continue }
                        if case CaptionError.model = error { stop("음성 모델을 찾을 수 없습니다. prepare.sh로 다시 빌드하세요.") }
                        else { stop("서버 번역 실패 · 주소, 모델과 인증 정보를 확인하세요.") }
                        return
                    }
                }
            }
        } catch { stop("오디오 세션을 열 수 없습니다.") }
    }

    private func local(_ phrase: Phrase) {
        if phrase.source == settings.target { display(phrase, phrase.text) }
        else {
            preview(phrase)
            job = Job(phrase: phrase, target: settings.target)
        }
    }

    func finish(_ done: Job, result: String?) {
        guard job?.id == done.id else { return }
        job = nil
        if let result { display(done.phrase, result) }
        else {
            notice = "번역 언어 팩을 확인하세요. 원문을 표시합니다."
            enqueue(done.phrase, done.phrase.text)
        }
        if let waiting { self.waiting = nil; local(waiting) }
    }

    private func display(_ phrase: Phrase, _ text: String) {
        notice = ""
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
        timeline.advance(now)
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
        settings = Settings()
        notice = message
    }
}
