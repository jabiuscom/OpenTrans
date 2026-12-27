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

    func render(_ text: String) {
        let width = 960, height = 320
        var pixel: CVPixelBuffer?
        guard CVPixelBufferCreate(nil, width, height, kCVPixelFormatType_32BGRA,
            [kCVPixelBufferIOSurfacePropertiesKey: [:] as [String: Any]] as CFDictionary, &pixel) == kCVReturnSuccess,
              let pixel else { return }
        CVPixelBufferLockBaseAddress(pixel, [])
        if let ctx = CGContext(data: CVPixelBufferGetBaseAddress(pixel), width: width, height: height,
                               bitsPerComponent: 8, bytesPerRow: CVPixelBufferGetBytesPerRow(pixel),
                               space: CGColorSpaceCreateDeviceRGB(),
                               bitmapInfo: CGImageAlphaInfo.premultipliedFirst.rawValue | CGBitmapInfo.byteOrder32Little.rawValue) {
            ctx.translateBy(x: 0, y: 320)
            ctx.scaleBy(x: 1, y: -1)
            UIGraphicsPushContext(ctx)
            UIColor(red: 0.035, green: 0.047, blue: 0.075, alpha: 1).setFill()
            UIRectFill(CGRect(x: 0, y: 0, width: 960, height: 320))
            let style = NSMutableParagraphStyle()
            style.alignment = .center
            let attributes: [NSAttributedString.Key: Any] = [
                .paragraphStyle: style, .foregroundColor: UIColor.white,
                .font: UIFont.systemFont(ofSize: text.count > 40 ? 40 : 50, weight: .semibold)]
            let size = (text as NSString).boundingRect(with: CGSize(width: 892, height: 290),
                options: .usesLineFragmentOrigin, attributes: attributes, context: nil)
            (text as NSString).draw(in: CGRect(x: 34, y: max(12, (320-size.height)/2), width: 892,
                                               height: 296), withAttributes: attributes)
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
