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
        Button(started ? String(localized: "Checking…") : String(localized: "Test with “Hello”")) { started = true }
            .disabled(started || settings.endpoint == nil)
            .task(id: started) {
                guard started else { return }
                let before = Date()
                do {
                    let answer = try await settings.translate(Phrase(text: "Hello", source: "en"))
                    try Task.checkCancellation()
                    status = String(localized: "Connected") + " · \(Int(Date().timeIntervalSince(before)*1000))ms · \(answer.prefix(60))"
                } catch {
                    if !Task.isCancelled { status = String(localized: "Connection failed. Check your key, model and usage limits.") }
                }
                started = false
            }
        if !status.isEmpty { Text(status).font(.footnote) }
    }
}

private extension Engine {
    var title: String {
        switch self {
        case .device: return String(localized: "Apple Translation")
        case .chat: return String(localized: "OpenAI compatible")
        default: return rawValue
        }
    }
}

struct Home: View {
    @StateObject private var session = Session()
    @AppStorage("target") private var target = Bundle.main.preferredLocalizations.first == "ko" ? "ko" : "en"
    @AppStorage("extraSeconds") private var extraSeconds = 0
    @AppStorage("fallback") private var fallback = true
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
        .alert(String(localized: "Send dialogue to this server?"), isPresented: $confirm) {
            Button(String(localized: "Cancel"), role: .cancel) { selected = nil }
            Button(String(localized: "Start")) { begin() }
        } message: { Text(String(localized: "Recognized text will be sent to this address throughout the session. Charges may apply.\n") + (config.endpoint?.absoluteString ?? "")) }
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
                    }.accessibilityLabel(String(localized: "Settings"))
                }
            }.padding(.horizontal, 20)
            Spacer(minLength: 4)
            if session.active { watching } else { idle }
            if !session.notice.isEmpty {
                Text(session.notice).font(.footnote).foregroundStyle(.orange).padding(.horizontal)
            }
            Spacer(minLength: 4)
            if session.active {
                Button(String(localized: "Stop captions")) {
                    session.stop(session.player == nil ? String(localized: "Also stop the broadcast in Control Center.") : "")
                }.buttonStyle(.borderedProminent).foregroundStyle(night).controlSize(.large)
            } else {
                VStack(spacing: 0) {
                    Menu {
                        ForEach(languages.keys.sorted(), id: \.self) { code in
                            Button(languages[code]!) { target = code }
                        }
                    } label: { row("globe", String(localized: "Subtitle language"), languages[target] ?? target, mint) }
                    Divider()
                    Button { settingsOpen = true } label: {
                        row("cpu", String(localized: "Translation engine"), config.engine.title, lavender)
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
            }.accessibilityLabel(String(localized: "Start live captions"))
            Text(String(localized: "Start captions")).font(.title2.bold())
            Text(String(localized: "Audio from other apps · Experimental")).font(.subheadline).foregroundStyle(.secondary)
            Button { picking = true } label: {
                Label(String(localized: "Open video file"), systemImage: "film").padding(.vertical, 12)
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
            Preview(surface: session.floating.surface).aspectRatio(Floating.aspect, contentMode: .fit)
            HStack {
                Text(String(localized: "1   Start screen broadcast"))
                Spacer()
                BroadcastButton().frame(width: 52, height: 52).background(.white, in: Circle())
            }.padding(.horizontal, 28)
            Button(String(localized: "2   Open caption window")) { session.floating.start() }.buttonStyle(.bordered)
            Text(String(localized: "Switch to your video app once the window opens.\nVideos that block audio capture cannot be translated."))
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
                Picker(String(localized: "Translation engine"), selection: $config.engine) {
                    ForEach(Engine.allCases, id: \.self) { Text($0.title).tag($0) }
                }.onChange(of: config.engine) { config.key = ""; config.address = ""; config.model = config.engine.preset ?? "" }
                if config.engine != .device {
                    Section(String(localized: "Private server or external API")) {
                        if config.engine.preset == nil {
                            TextField("https://…", text: $config.address).keyboardType(.URL)
                                .onChange(of: config.address) { config.key = "" }
                        }
                        if config.engine != .libre { TextField(String(localized: "Model name"), text: $config.model) }
                        SecureField(config.engine.preset == nil ? String(localized: "API key (optional)") : String(localized: "API key for this session"), text: $config.key)
                        Probe(settings: probeSettings)
                            .id(probeRevision)
                        Text(String(localized: "Your iPhone processes the audio. Only recognized dialogue is sent for translation. API charges may apply."))
                            .font(.footnote).foregroundStyle(.secondary)
                    }.textInputAutocapitalization(.never).autocorrectionDisabled()
                } else {
                    Text(String(localized: "Translation runs on this device. You may need to download language packs first.")).font(.footnote)
                }
                if config.engine != .device {
                    Toggle(String(localized: "Use Apple Translation on server error"), isOn: $fallback)
                }
                Toggle(String(localized: "Show original text"), isOn: $dual)
                Stepper(value: $extraSeconds, in: 0...5) {
                    Text(String(localized: "Extra reading time") + "  +\(extraSeconds)s")
                }
                Link(String(localized: "Free setup guide"), destination: URL(string:
                    Bundle.main.preferredLocalizations.first == "ko"
                        ? "https://github.com/jabiuscom/OpenTrans/blob/main/README.ko.md#무료로-사용하기"
                        : "https://github.com/jabiuscom/OpenTrans#use-opentrans-for-free")!)
            }.navigationTitle(String(localized: "Settings")).navigationBarTitleDisplayMode(.inline)
                .toolbar { Button(String(localized: "Done")) { settingsOpen = false } }
        }.presentationDetents([.fraction(0.66), .large])
            .onChange(of: config) { probeRevision = UUID() }
    }

    private func request(_ url: URL?) {
        selected = url
        if config.engine == .device { begin() }
        else if config.endpoint != nil { confirm = true }
        else { session.notice = String(localized: "Check your API key, model and server address."); settingsOpen = true }
    }

    private func begin() {
        config.target = target
        config.dual = dual
        config.fallback = fallback
        config.extraSeconds = extraSeconds
        session.begin(config, url: selected)
        config.key = ""
        selected = nil
    }
}
