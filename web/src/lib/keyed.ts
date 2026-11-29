/** Whether key names one of the record's own entries, so a key Kotlin adds later can take a fallback instead. */
export function hasKey<K extends string>(
  record: Readonly<Record<K, unknown>>,
  key: string | null | undefined,
): key is K {
  return key != null && Object.hasOwn(record, key)
}

/** The record's entry for a key the shared state sends, or the fallback for one it has no entry for. */
export function keyedLookup<K extends string, V, F>(
  record: Readonly<Record<K, V>>,
  key: string | null | undefined,
  fallback: F,
): V | F {
  return hasKey(record, key) ? record[key] : fallback
}
