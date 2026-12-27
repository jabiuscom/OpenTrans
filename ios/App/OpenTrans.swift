import AVKit
import ReplayKit
import SwiftUI
import Translation
import UniformTypeIdentifiers

@main
struct OpenTransApp: App {
    var body: some Scene { WindowGroup { Home().preferredColorScheme(.dark) } }
}

private let mint = Color(red: 0.54, green: 0.94, blue: 0.87)
private let lavender = Color(red: 0.67, green: 0.61, blue: 1)
private let night = Color(red: 0.035, green: 0.047, blue: 0.075)

struct BroadcastButton: UIViewRepresentable {
    func makeUIView(context: Context) -> RPSystemBroadcastPickerView {
        let picker = RPSystemBroadcastPickerView(frame: CGRect(x: 0, y: 0, width: 52, height: 52))
        picker.preferredExtension = (Bundle.main.bundleIdentifier ?? "") + ".Broadcast"
        picker.showsMicrophoneButton = false
        picker.tintColor = mint.uiColor
        return picker
    }
    func updateUIView(_ view: RPSystemBroadcastPickerView, context: Context) {}
}

private extension Color { var uiColor: UIColor { UIColor(self) } }

struct Signal: View {
    var body: some View {
        Canvas { context, size in
            for row in 0..<48 {
                var path = Path()
                let t = CGFloat(row) / 47
                for x in stride(from: 0.0, through: size.width, by: 1.5) {
                    let u = x / size.width
                    let y = sin(u * 13 + t * 3) * sin(u * .pi) * 56 + (t - 0.5) * 28
                    let p = CGPoint(x: x, y: size.height / 2 + y)
                    if x == 0 { path.move(to: p) } else { path.addLine(to: p) }
                }
                context.stroke(path, with: .linearGradient(Gradient(colors: [.clear,mint,lavender,.clear]),
                    startPoint: .zero, endPoint: CGPoint(x: size.width, y: 0)), lineWidth: 0.55)
            }
        }.frame(height: 180).accessibilityHidden(true)
    }
}

private struct Probe: View {
    let settings: Settings
    @State private var started = false
    @State private var status = ""

    var body: some View {
        Button(started ? "연결 확인 중…" : "‘Hello’로 연결 확인") { started = true }
            .disabled(started || settings.endpoint == nil)
            .task(id: started) {
                guard started else { return }
                let before = Date()
                do {
                    let answer = try await settings.translate(Phrase(text: "Hello", source: "en"))
                    try Task.checkCancellation()
                    status = "연결 성공 · \(Int(Date().timeIntervalSince(before)*1000))ms · \(answer.prefix(60))"
                } catch {
                    if !Task.isCancelled { status = "연결 실패 · 키와 모델, 사용 한도를 확인하세요." }
                }
                started = false
            }
        if !status.isEmpty { Text(status).font(.footnote) }
    }
}

struct Home: View {
    @StateObject private var session = Session()
    @AppStorage("target") private var target = "ko"
    @AppStorage("dual") private var dual = true
    @State private var config = Settings()
    @State private var settingsOpen = false
    @State private var picking = false
    @State private var confirm = false
    @State private var selected: URL?
    private let languages = ["ko":"한국어", "en":"English", "ja":"日本語", "zh":"中文", "es":"Español",
                             "fr":"Français", "de":"Deutsch", "it":"Italiano", "pt":"Português"]

    var body: some View {
        ZStack {
            night.ignoresSafeArea()
            ViewThatFits(in: .vertical) {
                content
                ScrollView { content }
            }
            if let job = session.job {
                Color.clear.frame(width: 1, height: 1)
                    .translationTask(source: job.language(job.phrase.source), target: job.language(job.target)) { translator in
                        let result = try? await translator.translate(job.phrase.text)
                        await session.finish(job, result: result?.targetText)
                    }.id(job.id)
            }
        }
        .tint(mint)
        .sheet(isPresented: $settingsOpen) { preferences }
        .fileImporter(isPresented: $picking, allowedContentTypes: [.movie]) { result in
            if case .success(let url) = result { request(url) }
        }
        .alert("서버로 대사를 보낼까요?", isPresented: $confirm) {
            Button("취소", role: .cancel) { selected = nil }
            Button("시작") { begin() }
        } message: { Text("인식한 문장을 아래 주소로 계속 전송합니다. 요금이 발생할 수 있습니다.\n" + (config.endpoint?.absoluteString ?? "")) }
    }

    private var content: some View {
        VStack(spacing: 20) {
            HStack {
                Image(systemName: "waveform.circle").font(.title).foregroundStyle(mint)
                Text("OpenTrans").font(.title3.bold())
                Spacer()
                if !session.active {
                    Button { settingsOpen = true } label: {
                        Image(systemName: "slider.horizontal.3").frame(width: 44, height: 44)
                    }.accessibilityLabel("설정")
                }
            }.padding(.horizontal, 20)
            Spacer(minLength: 4)
            if session.active { watching } else { idle }
            if !session.notice.isEmpty {
                Text(session.notice).font(.footnote).foregroundStyle(.orange).padding(.horizontal)
            }
            Spacer(minLength: 4)
            if session.active {
                Button("자막 종료") {
                    session.stop(session.player == nil ? "제어 센터에서 화면 방송도 종료하세요." : "")
                }.buttonStyle(.borderedProminent).foregroundStyle(night).controlSize(.large)
            } else {
                VStack(spacing: 0) {
                    Menu {
                        ForEach(languages.keys.sorted(), id: \.self) { code in
                            Button(languages[code]!) { target = code }
                        }
                    } label: { row("globe", "자막 언어", languages[target] ?? target, mint) }
                    Divider()
                    Button { settingsOpen = true } label: {
                        row("cpu", "번역 방식", config.engine.rawValue, lavender)
                    }
                }.padding(.horizontal).background(.white.opacity(0.06), in: RoundedRectangle(cornerRadius: 22))
                    .padding(.horizontal, 20)
            }
        }.padding(.vertical, 18).frame(maxWidth: 600)
    }

    private var idle: some View {
        VStack(spacing: 12) {
            Button { request(nil) } label: {
                ZStack {
                    Signal()
                    Circle().stroke(mint.opacity(0.3)).frame(width: 142, height: 142)
                    Image(systemName: "play.fill").font(.system(size: 42)).offset(x: 3)
                        .frame(width: 122, height: 122).foregroundStyle(night)
                        .background(mint.gradient, in: Circle()).shadow(color: mint.opacity(0.25), radius: 24)
                }
            }.accessibilityLabel("실시간 자막 시작")
            Text("자막 시작").font(.title2.bold())
            Text("다른 앱의 영상 소리 · 실험 기능").font(.subheadline).foregroundStyle(.secondary)
            Button { picking = true } label: {
                Label("동영상 파일 열기", systemImage: "film").padding(.vertical, 12)
            }
        }
    }

    @ViewBuilder private var watching: some View {
        if let player = session.player {
            VideoPlayer(player: player).aspectRatio(16/9, contentMode: .fit)
                .overlay(alignment: .bottom) {
                    if !session.caption.isEmpty {
                        VStack(spacing: 3) {
                            if !session.original.isEmpty {
                                Text(session.original).font(.subheadline).foregroundStyle(.white.opacity(0.85))
                                    .lineLimit(2).truncationMode(.tail)
                            }
                            Text(session.caption).font(.headline).foregroundStyle(.white)
                                .minimumScaleFactor(0.68).layoutPriority(1)
                        }
                        .multilineTextAlignment(.center)
                        .padding(8).background(.black.opacity(0.78), in: RoundedRectangle(cornerRadius: 10))
                        .padding(.bottom, 36).allowsHitTesting(false)
                    }
                }
        } else {
            Preview(surface: session.floating.surface).aspectRatio(3, contentMode: .fit)
            HStack {
                Text("1   화면 방송 시작")
                Spacer()
                BroadcastButton().frame(width: 52, height: 52).background(.white, in: Circle())
            }.padding(.horizontal, 28)
            Button("2   작은 자막 창 열기") { session.floating.start() }.buttonStyle(.bordered)
            Text("작은 창이 뜨면 영상 앱으로 전환하세요.\n소리가 차단된 영상은 번역할 수 없습니다.")
                .multilineTextAlignment(.center).font(.footnote).foregroundStyle(.secondary)
        }
    }

    private func row(_ symbol: String, _ title: String, _ value: String, _ color: Color) -> some View {
        HStack(spacing: 12) {
            Image(systemName: symbol).foregroundStyle(color).frame(width: 34, height: 34)
                .background(color.opacity(0.1), in: RoundedRectangle(cornerRadius: 10))
            Text(title).foregroundStyle(.white)
            Spacer()
            Text(value).font(.subheadline).foregroundStyle(.secondary)
            Image(systemName: "chevron.right").font(.caption)
        }.frame(minHeight: 64)
    }

    @State private var probeRevision = UUID()
    private var probeSettings: Settings {
        var test = config
        test.target = target == "en" ? "ko" : target
        return test
    }

    private var preferences: some View {
        NavigationStack {
            Form {
                Picker("번역 방식", selection: $config.engine) {
                    ForEach(Engine.allCases, id: \.self) { Text($0.rawValue).tag($0) }
                }.onChange(of: config.engine) { config.key = ""; config.address = ""; config.model = config.engine.preset ?? "" }
                if config.engine != .device {
                    Section("개인 서버 또는 외부 API") {
                        if config.engine.preset == nil {
                            TextField("https://…", text: $config.address).keyboardType(.URL)
                                .onChange(of: config.address) { config.key = "" }
                        }
                        if config.engine != .libre { TextField("모델 이름", text: $config.model) }
                        SecureField(config.engine.preset == nil ? "API 키 (선택)" : "API 키 · 이번 세션만", text: $config.key)
                        Probe(settings: probeSettings)
                            .id(probeRevision)
                        Text("음성은 iPhone에서 처리합니다. 인식한 대사만 서버로 전송하며 API 요금이 발생할 수 있습니다.")
                            .font(.footnote).foregroundStyle(.secondary)
                    }.textInputAutocapitalization(.never).autocorrectionDisabled()
                } else {
                    Text("기기에서 번역합니다. 처음에는 언어 팩을 내려받아야 할 수 있습니다.").font(.footnote)
                }
                Toggle("원문 함께 표시", isOn: $dual)
            }.navigationTitle("설정").navigationBarTitleDisplayMode(.inline)
                .toolbar { Button("완료") { settingsOpen = false } }
        }.presentationDetents([.fraction(0.66), .large])
            .onChange(of: config) { probeRevision = UUID() }
    }

    private func request(_ url: URL?) {
        selected = url
        if config.engine == .device { begin() }
        else if config.endpoint != nil { confirm = true }
        else { session.notice = "API 키와 모델, 서버 주소를 확인하세요."; settingsOpen = true }
    }

    private func begin() {
        config.target = target
        config.dual = dual
        session.begin(config, url: selected)
        config.key = ""
        selected = nil
    }
}
