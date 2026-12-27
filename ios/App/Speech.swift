import Foundation

struct Phrase {
    let text: String
    let source: String
}

actor Speech {
    private var model: OpaquePointer?
    deinit { if let model { SherpaOnnxDestroyOfflineRecognizer(model) } }

    func decode(_ samples: [Float]) throws -> Phrase? {
        if model == nil, let path = Bundle.main.path(forResource: "model.int8", ofType: "onnx", inDirectory: "Models"),
           let tokens = Bundle.main.path(forResource: "tokens", ofType: "txt", inDirectory: "Models") {
            model = OTCreate(path, tokens)
        }
        guard let model, let stream = SherpaOnnxCreateOfflineStream(model) else { throw CaptionError.model }
        defer { SherpaOnnxDestroyOfflineStream(stream) }
        SherpaOnnxAcceptWaveformOffline(stream, 16000, samples, Int32(samples.count))
        SherpaOnnxDecodeOfflineStream(model, stream)
        guard let result = SherpaOnnxGetOfflineStreamResult(stream) else { return nil }
        defer { SherpaOnnxDestroyOfflineRecognizerResult(result) }
        guard let text = result.pointee.text, let language = result.pointee.lang else { return nil }
        let source = String(cString: language).filter { $0.isLetter }
        let words = String(cString: text).replacingOccurrences(of: "<\\|.*?\\|>", with: "",
            options: .regularExpression).trimmingCharacters(in: .whitespacesAndNewlines)
        guard ["ko","en","ja","zh","yue"].contains(source), !words.isEmpty else { return nil }
        return Phrase(text: words, source: source == "yue" ? "zh" : source)
    }
}
