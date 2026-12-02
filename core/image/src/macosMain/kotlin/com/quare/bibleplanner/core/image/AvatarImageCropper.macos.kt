package com.quare.bibleplanner.core.image

import com.quare.bibleplanner.core.utils.toByteArray
import com.quare.bibleplanner.core.utils.toNSData
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AppKit.NSBitmapImageFileType
import platform.AppKit.NSBitmapImageRep
import platform.AppKit.NSCompositingOperation
import platform.AppKit.NSDeviceRGBColorSpace
import platform.AppKit.NSGraphicsContext
import platform.AppKit.NSImage
import platform.AppKit.NSImageCompressionFactor
import platform.AppKit.representationUsingType
import platform.CoreGraphics.CGContextRef
import platform.CoreGraphics.CGContextRotateCTM
import platform.CoreGraphics.CGContextScaleCTM
import platform.CoreGraphics.CGContextTranslateCTM
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSMakeRect
import platform.Foundation.NSNumber
import kotlin.math.PI

actual fun createAvatarImageCropper(): AvatarImageCropper = MacosAvatarImageCropper()

/*
 * Why: the iOS cropper draws with UIKit, which the Mac doesn't have, so this one draws the same steps into AppKit
 * bitmaps, sized in pixels (an NSImage's own size is in points from the photo's resolution) and flipped, so the
 * coordinates are UIKit's top-left ones.
 */
@OptIn(ExperimentalForeignApi::class)
internal class MacosAvatarImageCropper : AvatarImageCropper {
    override fun invoke(
        source: ByteArray,
        params: CropParams,
    ): ByteArray {
        val crop = computeCropRect(params)
        val decoded = NSBitmapImageRep.imageRepWithData(source.toNSData())
            ?: throw UnsupportedImageFormatException()
        val decodedWidth = decoded.pixelsWide.toDouble()
        val decodedHeight = decoded.pixelsHigh.toDouble()
        if (decodedWidth <= 0.0 || decodedHeight <= 0.0) throw UnsupportedImageFormatException()
        val oriented = if (params.orientation.isOriginal) {
            decoded
        } else {
            orient(createImage(decoded, decodedWidth, decodedHeight), decodedWidth, decodedHeight, params)
        }
        val width = oriented.pixelsWide.toDouble()
        val height = oriented.pixelsHigh.toDouble()
        val side = crop.size * minOf(width, height)
        val scale = AVATAR_OUTPUT_SIZE_PX / side
        val output = AVATAR_OUTPUT_SIZE_PX.toDouble()

        val cropped = createBitmap(output, output) {
            createImage(oriented, width, height).drawInRect(
                NSMakeRect(-crop.left * width * scale, -crop.top * height * scale, width * scale, height * scale),
                fromRect = NSMakeRect(0.0, 0.0, 0.0, 0.0),
                operation = NSCompositingOperation.NSCompositingOperationCopy,
                fraction = 1.0,
                respectFlipped = true,
                hints = null,
            )
        }
        val jpeg = cropped.representationUsingType(
            NSBitmapImageFileType.NSBitmapImageFileTypeJPEG,
            properties = mapOf<Any?, Any?>(NSImageCompressionFactor to NSNumber(AVATAR_JPEG_QUALITY / QUALITY_SCALE)),
        ) ?: throw UnsupportedImageFormatException()
        return jpeg.toByteArray()
    }

    private fun orient(
        image: NSImage,
        width: Double,
        height: Double,
        params: CropParams,
    ): NSBitmapImageRep {
        val orientation = params.orientation
        val targetWidth = if (orientation.isQuarterTurned) height else width
        val targetHeight = if (orientation.isQuarterTurned) width else height
        return createBitmap(targetWidth, targetHeight) { context ->
            CGContextTranslateCTM(context, targetWidth / HALF, targetHeight / HALF)
            CGContextRotateCTM(context, orientation.rotationDegrees * PI / STRAIGHT_ANGLE_DEGREES)
            CGContextScaleCTM(
                context,
                orientation.horizontalScale.toDouble(),
                orientation.verticalScale.toDouble(),
            )
            image.drawInRect(
                NSMakeRect(-width / HALF, -height / HALF, width, height),
                fromRect = NSMakeRect(0.0, 0.0, 0.0, 0.0),
                operation = NSCompositingOperation.NSCompositingOperationCopy,
                fraction = 1.0,
                respectFlipped = true,
                hints = null,
            )
        }
    }

    private fun createImage(
        bitmap: NSBitmapImageRep,
        width: Double,
        height: Double,
    ): NSImage = NSImage(size = CGSizeMake(width, height)).apply { addRepresentation(bitmap) }

    private fun createBitmap(
        width: Double,
        height: Double,
        draw: (CGContextRef?) -> Unit,
    ): NSBitmapImageRep {
        val bitmap = NSBitmapImageRep(
            bitmapDataPlanes = null,
            pixelsWide = width.toLong(),
            pixelsHigh = height.toLong(),
            bitsPerSample = BITS_PER_SAMPLE,
            samplesPerPixel = SAMPLES_PER_PIXEL,
            hasAlpha = true,
            isPlanar = false,
            colorSpaceName = NSDeviceRGBColorSpace,
            bytesPerRow = 0,
            bitsPerPixel = 0,
        )
        val bitmapContext = NSGraphicsContext.graphicsContextWithBitmapImageRep(bitmap)
            ?: throw UnsupportedImageFormatException()
        val context = bitmapContext.CGContext
        CGContextTranslateCTM(context, 0.0, height)
        CGContextScaleCTM(context, 1.0, -1.0)
        NSGraphicsContext.saveGraphicsState()
        NSGraphicsContext.currentContext = NSGraphicsContext.graphicsContextWithCGContext(context, flipped = true)
        draw(context)
        NSGraphicsContext.restoreGraphicsState()
        return bitmap
    }

    private companion object {
        const val QUALITY_SCALE = 100.0
        const val HALF = 2.0
        const val STRAIGHT_ANGLE_DEGREES = 180.0
        const val BITS_PER_SAMPLE = 8L
        const val SAMPLES_PER_PIXEL = 4L
    }
}
