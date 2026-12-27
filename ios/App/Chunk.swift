// 16 kHz mono. Detect pauses in short frames even when ReplayKit batches packets.
struct Chunk {
    private var buffer = [Float]()
    private var quiet = 0
    private var peakPower: Float = 0
    private var voiced = 0
    private var recentPause: Int?

    mutating func append(_ samples: [Float], end: Bool) -> [Float]? {
        for start in stride(from: 0, to: samples.count, by: 320) {
            let frame = samples[start..<min(start + 320, samples.count)]
            let power = frame.reduce(Float.zero) { $0 + $1 * $1 } / Float(frame.count)
            if buffer.isEmpty && power < 0.000004 { continue }
            peakPower = max(peakPower, power)
            let threshold = min(0.0004, max(0.000004, peakPower * 0.01))
            buffer.append(contentsOf: frame)
            if power < threshold {
                quiet += frame.count
                if buffer.count >= 32000 && quiet >= 1280 { recentPause = buffer.count }
            } else {
                quiet = 0
                voiced += frame.count
            }
        }

        // Wait through short hesitations. After two seconds a shorter pause is enough.
        let atPause = quiet >= (buffer.count < 32000 ? 4800 : 2880)
        guard end || atPause || buffer.count >= 64000 else { return nil }
        if !end && !atPause, let cut = recentPause, buffer.count - cut <= 24000 {
            // Reuse the audio after a natural break instead of losing the next word.
            let result = Array(buffer.prefix(cut))
            buffer = Array(buffer.dropFirst(cut))
            voiced = max(0, buffer.count - quiet)
            recentPause = nil
            peakPower = buffer.reduce(Float.zero) { max($0, $1 * $1) }
            return result
        }
        defer { self = Chunk() }
        return voiced >= 3200 ? buffer : nil
    }
}
