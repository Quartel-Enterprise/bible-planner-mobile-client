package com.quare.bibleplanner.image

import com.quare.bibleplanner.core.image.AVATAR_JPEG_QUALITY
import com.quare.bibleplanner.core.image.AVATAR_OUTPUT_SIZE_PX
import com.quare.bibleplanner.core.image.AvatarImageCropper
import com.quare.bibleplanner.core.image.CropParams
import com.quare.bibleplanner.core.image.EncodedImage
import com.quare.bibleplanner.core.image.ImageTooLargeException
import com.quare.bibleplanner.core.image.ReadEncodedImage
import com.quare.bibleplanner.core.image.UnsupportedImageFormatException
import com.quare.bibleplanner.core.image.computeCropRect
import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.size
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.await
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.HIGH
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLImageElement
import org.w3c.dom.ImageSmoothingQuality
import org.w3c.dom.url.URL
import org.w3c.files.Blob
import kotlin.js.Promise
import kotlin.math.PI
import kotlin.math.min

/*
 * Why: the shared photo reader and cropper read and draw pixels with Skia, which the React app's JS library doesn't
 * load, so a picked photo would always fail as unreadable. On JS the browser decodes it instead. Reading decodes the
 * photo once (its natural size is the upright one, EXIF orientation applied, as the browser draws it), and the
 * decoded image stays here for the crop, since a canvas can only draw a decoded image and the cropper is synchronous.
 * Each crop screen makes its own, hands it to its reader and cropper, and clears it as it closes, so nothing else
 * reads into it; the screen shows the photo from the same object URL instead of copying the bytes again.
 */
internal class BrowserDecodedPhotos {
    private var bytes: ByteArray? = null
    private var image: HTMLImageElement? = null

    // Why: the object URL stays alive with the image, since a browser may decode it again from its source to draw it.
    private var url: String? = null

    fun keep(
        bytes: ByteArray,
        image: HTMLImageElement,
        url: String,
    ) {
        clear()
        this.bytes = bytes
        this.image = image
        this.url = url
    }

    // Why: the crop gets back the very bytes the reader returned, so identity finds the decoded image without a copy.
    fun find(bytes: ByteArray): HTMLImageElement? = image.takeIf { this.bytes === bytes }

    fun findUrl(bytes: ByteArray): String? = url.takeIf { this.bytes === bytes }

    fun clear() {
        url?.let(URL::revokeObjectURL)
        bytes = null
        image = null
        url = null
    }
}

internal class BrowserReadEncodedImage(
    private val photos: BrowserDecodedPhotos,
) : ReadEncodedImage {
    /*
     * Why: reading the file can reject with a DOMException (a file moved or no longer readable), which isn't a Kotlin
     * Exception, so suspendRunCatching would let it escape and leave the crop screen loading for good.
     */
    override suspend fun invoke(
        file: PlatformFile,
        maxSizeBytes: Long,
    ): Result<EncodedImage> = suspendRunCatching {
        try {
            read(
                file = file,
                maxSizeBytes = maxSizeBytes,
            )
        } catch (error: Throwable) {
            throw error as? Exception ?: UnsupportedImageFormatException()
        }
    }

    private suspend fun read(
        file: PlatformFile,
        maxSizeBytes: Long,
    ): EncodedImage {
        if (file.size() > maxSizeBytes) throw ImageTooLargeException()
        val bytes = file.readBytes()
        val url = URL.createObjectURL(Blob(arrayOf<dynamic>(bytes)))
        val image = try {
            decode(url)
        } catch (error: Throwable) {
            URL.revokeObjectURL(url)
            throw error
        }
        photos.keep(
            bytes = bytes,
            image = image,
            url = url,
        )
        return EncodedImage(
            bytes = bytes,
            width = image.naturalWidth,
            height = image.naturalHeight,
        )
    }

    /*
     * Why: decode() rejects for bytes that aren't an image the browser can draw, with a DOMException, which isn't a
     * Kotlin Exception, so the rejection becomes one the ViewModel's unreadable path catches.
     */
    private suspend fun decode(url: String): HTMLImageElement {
        val image = document.createElement("img") as HTMLImageElement
        image.src = url
        image
            .asDynamic()
            .decode()
            .unsafeCast<Promise<Any?>>()
            .catch<Any?> { throw UnsupportedImageFormatException() }
            .await()
        if (image.naturalWidth <= 0 || image.naturalHeight <= 0) throw UnsupportedImageFormatException()
        return image
    }
}

/*
 * Why: crops the square computeCropRect finds, as the other platforms' croppers do, from the image the reader decoded:
 * the canvas draws the photo turned and flipped about its center, then scales the crop square to the avatar's size.
 */
internal class BrowserAvatarImageCropper(
    private val photos: BrowserDecodedPhotos,
) : AvatarImageCropper {
    // Why: a canvas throws DOM errors, which aren't Kotlin Exceptions, so they reach the ViewModel as unreadable.
    override fun invoke(
        source: ByteArray,
        params: CropParams,
    ): ByteArray = try {
        crop(
            source = source,
            params = params,
        )
    } catch (error: Throwable) {
        throw error as? Exception ?: UnsupportedImageFormatException()
    }

    private fun crop(
        source: ByteArray,
        params: CropParams,
    ): ByteArray {
        val image = photos.find(source) ?: throw UnsupportedImageFormatException()
        val crop = computeCropRect(params)
        val orientedWidth = params.orientedWidth.toDouble()
        val orientedHeight = params.orientedHeight.toDouble()
        val side = crop.size * min(orientedWidth, orientedHeight)
        val canvas = document.createElement("canvas") as HTMLCanvasElement
        canvas.width = AVATAR_OUTPUT_SIZE_PX
        canvas.height = AVATAR_OUTPUT_SIZE_PX
        val context = canvas.getContext("2d") as? CanvasRenderingContext2D ?: throw UnsupportedImageFormatException()
        context.imageSmoothingEnabled = true
        // Why: the default "low" smoothing aliases a photo of thousands of pixels drawn down to the avatar's size.
        context.imageSmoothingQuality = ImageSmoothingQuality.HIGH
        val outputScale = AVATAR_OUTPUT_SIZE_PX / side
        context.scale(
            outputScale,
            outputScale,
        )
        context.translate(
            -crop.left * orientedWidth,
            -crop.top * orientedHeight,
        )
        context.translate(
            orientedWidth / HALF,
            orientedHeight / HALF,
        )
        context.rotate(params.orientation.rotationDegrees * PI / STRAIGHT_ANGLE_DEGREES)
        context.scale(
            params.orientation.horizontalScale.toDouble(),
            params.orientation.verticalScale.toDouble(),
        )
        context.drawImage(
            image,
            -params.imageWidth / HALF,
            -params.imageHeight / HALF,
            params.imageWidth.toDouble(),
            params.imageHeight.toDouble(),
        )
        val dataUrl = canvas.toDataURL(
            JPEG_TYPE,
            AVATAR_JPEG_QUALITY / PERCENT,
        )
        return decodeBase64(dataUrl.substringAfter(BASE64_MARKER))
    }

    private fun decodeBase64(encoded: String): ByteArray {
        val binary = window.atob(encoded)
        return ByteArray(binary.length) { index -> binary[index].code.toByte() }
    }

    private companion object {
        const val HALF = 2.0
        const val STRAIGHT_ANGLE_DEGREES = 180.0
        const val PERCENT = 100.0
        const val JPEG_TYPE = "image/jpeg"
        const val BASE64_MARKER = "base64,"
    }
}
