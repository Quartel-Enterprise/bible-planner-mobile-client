import Shared

/// Decodes the encoded photo a shared state carries (`EncodedImage.bytes`) once: a new state holding the same byte
/// array keeps the image decoded before. Reports pixels that don't decode, which the ViewModel falls back from.
final class EncodedPhotoDecoder {
    private var source: KotlinByteArray?
    private var image: PlatformImage?

    /// The image for these bytes, or nil without a photo or when they don't decode; `onFailure` runs once per photo.
    func image(for bytes: KotlinByteArray?, onFailure: @escaping () -> Void) -> PlatformImage? {
        guard let bytes else {
            source = nil
            image = nil
            return nil
        }
        guard bytes !== source else { return image }
        source = bytes
        image = PlatformImage(data: NativeBytes.shared.toData(bytes: bytes))
        if image == nil {
            // Later, so the ViewModel isn't sent an event from inside its own state's delivery.
            DispatchQueue.main.async(execute: onFailure)
        }
        return image
    }
}
