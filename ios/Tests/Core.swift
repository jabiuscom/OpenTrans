import Foundation

@main
struct CoreTests {
    static func main() async throws {
        var clock = CaptionTimeline()
        clock.preview("first")
        clock.advance(0)
        precondition(clock.pending == "first" && clock.next == nil)
        clock.finish("first", String(repeating: "가", count: 90))
        clock.advance(11000)
        precondition(clock.next == 21000)
        clock.preview("second")
        clock.advance(11100)
        precondition(clock.next == 18000 && clock.current?.original == "first")
        clock.finish("second", "두 번째")
        clock.advance(17999)
        precondition(clock.current?.original == "first")
        clock.advance(18100)
        precondition(clock.current?.translation == "두 번째" && clock.next == 24100)
        clock.advance(21000)
        precondition(clock.current != nil)
        clock.advance(24100)
        precondition(clock.current == nil)
        clock.finish("a", "A")
        clock.advance(25000)
        clock.preview("b")
        clock.advance(27500)
        precondition(clock.current == nil && clock.pending == "b")
        print("Caption timing checks passed")
        var delayed = CaptionTimeline()
        delayed.finish("first", "첫 문장")
        delayed.advance(100, extraSeconds: 4)
        delayed.preview("next")
        precondition(delayed.next == 6600)
        var memory = Dialogue()
        let lines = ["A","B","C","A","B","C"]
        for (index,text) in lines.enumerated() {
            let phrase = Phrase(text: text,source: "en")
            let result = memory.lookup(phrase,now: Double(index))
            precondition((result != nil) == (index == 5))
            memory.remember(phrase,result: "번역")
            precondition(memory.previous.count <= 2)
        }
        let late = memory.lookup(Phrase(text: "C",source: "en"),now: 18)
        precondition(late == nil && memory.previous.isEmpty)
        var chunk = Chunk()
        let pause = [Float](repeating: 0, count: 4800)
        let voice = [Float](repeating: 0.15, count: 12800)
        precondition(chunk.append(pause, end: false) == nil)
        precondition(chunk.append(voice, end: false) == nil)
        precondition(chunk.append(pause, end: false)?.count == 17600)
        precondition(chunk.append(voice + voice + voice, end: false) == nil)
        precondition(chunk.append(voice + voice, end: false)?.count == 64000)
        let soft = [Float](repeating: 0.009, count: 3200)
        precondition(chunk.append(voice + voice + voice + soft, end: false)?.count == 41600)
        let gap = [Float](repeating: 0, count: 1600)
        let first = [Float](repeating: 0.12, count: 48000)
        let next = [Float](repeating: 0.18, count: 14400)
        precondition(chunk.append(first + gap + next, end: false)?.count == 49600)
        precondition(chunk.append([], end: true) == next)
        precondition(chunk.append([Float](repeating: 0.0009, count: 64000), end: false) == nil)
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
        precondition(config.endpoint != nil && config.fallback)
        let contextual = try config.request(Phrase(text:"line",source:"en"),context:["old","one","two"])
        let jsonBody = String(decoding:contextual.httpBody!,as:UTF8.self)
        precondition(jsonBody.contains("current") && jsonBody.contains("two") && !jsonBody.contains("old"))
        for (engine,host,header) in [(Engine.openAI,"api.openai.com","Authorization"),
                                     (.claude,"api.anthropic.com","x-api-key"),
                                     (.gemini,"generativelanguage.googleapis.com","x-goog-api-key")] {
            var client = Settings()
            client.engine = engine
            client.model = engine.preset!
            client.address = "https://wrong.test"
            precondition(client.endpoint == nil)
            client.key = "fake-key"
            let req = try client.request(Phrase(text:"ありがとう",source:"ja"))
            precondition(req.url?.host == host && req.url?.query == nil)
            precondition(req.value(forHTTPHeaderField: header) == (engine == .openAI ? "Bearer fake-key" : "fake-key"))
            precondition(!String(decoding:req.httpBody!,as:UTF8.self).contains("fake-key"))
            let json: [String:Any]
            switch engine {
            case .claude: json = ["content":[["type":"text","text":"감사합니다"]]]
            case .gemini: json = ["candidates":[["finishReason":"STOP","content":["parts":[["thought":true,"text":"skip"],["text":"감사합니다"]]]]]]
            default: json = ["choices":[["message":["content":"감사합니다"]]]]
            }
            let result = try client.parse(json)
            precondition(result == "감사합니다")
            client.model = "../other?key=test"
            precondition(client.endpoint == nil)
        }
        print("Chunk, endpoint and provider checks passed")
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
