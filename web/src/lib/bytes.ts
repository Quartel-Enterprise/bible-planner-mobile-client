/**
 * The bytes the shared library hands over (a Kotlin ByteArray, an Int8Array) as the Uint8Array over a plain
 * ArrayBuffer a Blob takes, without copying them.
 */
export function toUint8Array(bytes: Int8Array): Uint8Array<ArrayBuffer> {
  return new Uint8Array(bytes.buffer as ArrayBuffer, bytes.byteOffset, bytes.byteLength)
}
