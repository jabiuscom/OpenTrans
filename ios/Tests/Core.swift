import Foundation

@main
struct CoreTests {
    static func main() async throws {
        var chunk = Chunk()
        let pause = [Float](repeating: 0, count: 4800)
        let voice = [Float](repeating: 0.15, count: 12800)
        precondition(chunk.append(pause, end: false) == nil)
        precondition(chunk.append(voice, end: false) == nil)
        precondition(chunk.append(pause, end: false)?.count == 17600)
        precondition(chunk.append(voice + voice + voice, end: false)?.count == 38400)
        precondition(chunk.append(voice, end: true)?.count == voice.count)
        var config = Settings()
        precondition(config.engine == .device && config.endpoint == nil)
        config.engine = .ollama
        config.model = "test"
        for url in ["http://server.test/api/chat", "https://secret@server.test/", "https://server.test/?key=x"] {
            config.address = url
            precondition(config.endpoint == nil)
        }
        config.address = "https://server.test/api/chat"
        precondition(config.endpoint != nil)
        print("Chunk and endpoint checks passed")
        guard let fixtures = CommandLine.arguments.dropFirst().first else { return }
        let recognizer = Speech()
        for code in ["en", "ja", "zh", "ko"] {
            let data = try Data(contentsOf: URL(fileURLWithPath: fixtures + "/" + code + ".pcm"))
            let samples = data.withUnsafeBytes { $0.bindMemory(to: Int16.self).map { Float($0) / 32768 } }
            let phrase = try await recognizer.decode(samples)
            print(code, phrase?.source ?? "und", phrase?.text.count ?? 0)
            precondition(phrase?.source == code && phrase?.text.isEmpty == false)
        }
    }
}
