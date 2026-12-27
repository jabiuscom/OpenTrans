// Monotonic milliseconds. A queued translation gets its full time on presentation.
struct CaptionTimeline {
    struct Line: Equatable {
        let original: String
        let translation: String
    }
    private(set) var current: Line?
    private(set) var pending: String?
    private var ready: [Line] = []
    private var releaseAt = 0
    private var clearAt = 0

    mutating func preview(_ source: String) { pending = source }

    mutating func finish(_ original: String, _ translation: String) {
        pending = nil
        if ready.count == 2 { ready.removeFirst() }
        ready.append(Line(original: original, translation: translation))
    }

    mutating func advance(_ now: Int, extraSeconds: Int = 0) {
        if current != nil && now < releaseAt { return }
        if !ready.isEmpty {
            let line = ready.removeFirst()
            current = line
            let hold = min(7000, max(2500, 1000 + 90 * line.translation.unicodeScalars.count))
            let extra = 1000 * min(5, max(0, extraSeconds))
            releaseAt = now + hold + extra
            clearAt = now + max(6000, hold + 3000) + extra
        } else if pending != nil || now >= clearAt {
            current = nil
        }
    }

    var next: Int? {
        guard current != nil else { return nil }
        return ready.isEmpty && pending == nil ? clearAt : releaseAt
    }
}
