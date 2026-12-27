import SwiftUI
import AVKit

final class CaptionSurface: UIView {
    override class var layerClass: AnyClass { AVSampleBufferDisplayLayer.self }
    var display: AVSampleBufferDisplayLayer { layer as! AVSampleBufferDisplayLayer }
}

struct Preview: UIViewRepresentable {
    let surface: CaptionSurface
    func makeUIView(context: Context) -> CaptionSurface { surface }
    func updateUIView(_ view: CaptionSurface, context: Context) {}
}

@MainActor
final class Floating: NSObject, AVPictureInPictureSampleBufferPlaybackDelegate, AVPictureInPictureControllerDelegate {
    let surface = CaptionSurface()
    private var pip: AVPictureInPictureController?
    private(set) var paused = false
    var closed: (() -> Void)?
    var failed: (() -> Void)?

    func prepare() {
        guard AVPictureInPictureController.isPictureInPictureSupported() else { return }
        let source = AVPictureInPictureController.ContentSource(sampleBufferDisplayLayer: surface.display,
                                                                playbackDelegate: self)
        pip = AVPictureInPictureController(contentSource: source)
        pip?.delegate = self
        pip?.requiresLinearPlayback = true
    }

    func start() {
        guard let pip, pip.isPictureInPicturePossible else { failed?(); return }
        pip.startPictureInPicture()
    }

    func stop() {
        closed = nil
        pip?.stopPictureInPicture()
        pip = nil
        paused = false
        surface.display.sampleBufferRenderer.flush()
    }

    static let width = 960
    static let height = 384
    static let aspect = CGFloat(width) / CGFloat(height)

    func render(_ text: String, original: String = "") {
        let width = Self.width, height = Self.height
        var pixel: CVPixelBuffer?
        guard CVPixelBufferCreate(nil, width, height, kCVPixelFormatType_32BGRA,
            [kCVPixelBufferIOSurfacePropertiesKey: [:] as [String: Any]] as CFDictionary, &pixel) == kCVReturnSuccess,
              let pixel else { return }
        CVPixelBufferLockBaseAddress(pixel, [])
        if let ctx = CGContext(data: CVPixelBufferGetBaseAddress(pixel), width: width, height: height,
                               bitsPerComponent: 8, bytesPerRow: CVPixelBufferGetBytesPerRow(pixel),
                               space: CGColorSpaceCreateDeviceRGB(),
                               bitmapInfo: CGImageAlphaInfo.premultipliedFirst.rawValue | CGBitmapInfo.byteOrder32Little.rawValue) {
            ctx.translateBy(x: 0, y: CGFloat(height))
            ctx.scaleBy(x: 1, y: -1)
            UIGraphicsPushContext(ctx)
            UIColor(red: 0.035, green: 0.047, blue: 0.075, alpha: 1).setFill()
            UIRectFill(CGRect(x: 0, y: 0, width: CGFloat(width), height: CGFloat(height)))
            let style = NSMutableParagraphStyle()
            style.alignment = .center
            style.lineBreakStrategy = [.hangulWordPriority, .pushOut]
            let column = CGFloat(width) - 64
            let available = CGFloat(height) - 40
            let bounds = CGSize(width: column, height: 10000)
            let sourceFont = UIFont.systemFont(ofSize: 42, weight: .medium)
            let sourceAttributes: [NSAttributedString.Key: Any] = [
                .font: sourceFont, .paragraphStyle: style,
                .foregroundColor: UIColor(red: 0.65, green: 0.92, blue: 0.88, alpha: 1)]
            let line = ceil(sourceFont.lineHeight) + 3
            let sourceHeight = original.isEmpty ? 0 : min(2 * line, ceil(
                (original as NSString).boundingRect(with: bounds, options: .usesLineFragmentOrigin,
                    attributes: sourceAttributes, context: nil).height) + 3)
            var attributes: [NSAttributedString.Key: Any] = [
                .paragraphStyle: style, .foregroundColor: UIColor.white]
            var textHeight: CGFloat = 0
            var reserved: CGFloat = 0
            // Keep the original readable on short captions. Reclaim its space for long translations.
            for size in stride(from: 76, through: 22, by: -2) {
                attributes[.font] = UIFont.systemFont(ofSize: CGFloat(size), weight: .bold)
                textHeight = ceil((text as NSString).boundingRect(with: bounds,
                    options: .usesLineFragmentOrigin, attributes: attributes, context: nil).height) + 4
                reserved = sourceHeight
                if size <= 60 && textHeight + reserved + 14 > available { reserved = min(line, reserved) }
                if size <= 42 && textHeight + reserved + 14 > available { reserved = 0 }
                if textHeight + reserved + (reserved > 0 ? 14 : 0) <= available { break }
            }
            let offset = reserved > 0 ? reserved + 14 : 0
            let top = max(16, (CGFloat(height) - textHeight - offset) / 2)
            let y = top + offset
            let options: NSStringDrawingOptions = [.usesLineFragmentOrigin, .truncatesLastVisibleLine]
            (text as NSString).draw(with: CGRect(x: 32, y: y, width: column, height: CGFloat(height) - y - 12),
                                    options: options, attributes: attributes, context: nil)
            if reserved > 0 {
                (original as NSString).draw(with: CGRect(x: 32, y: top, width: column, height: reserved),
                    options: options, attributes: sourceAttributes, context: nil)
            }
            UIGraphicsPopContext()
        }
        CVPixelBufferUnlockBaseAddress(pixel, [])
        var desc: CMVideoFormatDescription?
        var timing = CMSampleTimingInfo(duration: .invalid, presentationTimeStamp: CMClockGetTime(CMClockGetHostTimeClock()),
                                        decodeTimeStamp: .invalid)
        var buffer: CMSampleBuffer?
        guard CMVideoFormatDescriptionCreateForImageBuffer(allocator: nil, imageBuffer: pixel,
              formatDescriptionOut: &desc) == noErr, let desc,
              CMSampleBufferCreateReadyWithImageBuffer(allocator: nil, imageBuffer: pixel, formatDescription: desc,
              sampleTiming: &timing, sampleBufferOut: &buffer) == noErr, let buffer else { return }
        if let attachments = CMSampleBufferGetSampleAttachmentsArray(buffer, createIfNecessary: true),
           let first = (attachments as NSArray).firstObject as? NSMutableDictionary {
            first[kCMSampleAttachmentKey_DisplayImmediately] = true
        }
        let renderer = surface.display.sampleBufferRenderer
        if renderer.status == .failed { renderer.flush() }
        renderer.enqueue(buffer)
    }

    func pictureInPictureController(_ controller: AVPictureInPictureController, setPlaying playing: Bool) {
        paused = !playing
        controller.invalidatePlaybackState()
    }
    func pictureInPictureControllerTimeRangeForPlayback(_ controller: AVPictureInPictureController) -> CMTimeRange {
        CMTimeRange(start: .zero, duration: .positiveInfinity)
    }
    func pictureInPictureControllerIsPlaybackPaused(_ controller: AVPictureInPictureController) -> Bool { paused }
    func pictureInPictureController(_ controller: AVPictureInPictureController,
                                    didTransitionToRenderSize newRenderSize: CMVideoDimensions) {}
    func pictureInPictureController(_ controller: AVPictureInPictureController, skipByInterval interval: CMTime,
                                    completion completionHandler: @escaping () -> Void) { completionHandler() }
    func pictureInPictureControllerDidStopPictureInPicture(_ controller: AVPictureInPictureController) { closed?() }
    func pictureInPictureController(_ controller: AVPictureInPictureController,
                                    failedToStartPictureInPictureWithError error: Error) { failed?() }
}
