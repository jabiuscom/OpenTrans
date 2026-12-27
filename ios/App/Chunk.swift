struct Chunk {
    private var buffer = [Float]()
    private var quiet = 0

    mutating func append(_ samples: [Float], end: Bool) -> [Float]? {
        if samples.contains(where: { abs($0) > 0.005 }) { quiet = 0 }
        else {
            guard !buffer.isEmpty else { return nil }
            quiet += samples.count
        }
        buffer += samples
        guard end || quiet >= 4800 || buffer.count >= 38400 else { return nil }
        defer { buffer.removeAll(keepingCapacity: true); quiet = 0 }
        return buffer.count - quiet >= 3200 ? buffer : nil
    }
}
