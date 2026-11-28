/** A part of a book's name, marked when it is the part the search matched. */
export interface NameSegment {
  readonly text: string
  readonly isMatch: boolean
}

/** Lowercase without accents, as the ViewModel compares a name with the search (removeAccents, ignoring case). */
function fold(text: string): string {
  return text.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase()
}

/**
 * Splits a name around the first part that matches the query, matched like the ViewModel filters: ignoring case and
 * accents, so "Genese" marks "Gênese". The name is one unmarked segment when the query is blank or not in it.
 */
export function highlightMatch(name: string, query: string): NameSegment[] {
  const foldedQuery = fold(query)
  if (!foldedQuery.trim()) return [{ text: name, isMatch: false }]
  // Why: folding can change a character's length, so each folded character remembers where it came from in the name.
  let folded = ''
  const sourceIndex: number[] = []
  let index = 0
  for (const char of name) {
    const foldedChar = fold(char)
    folded += foldedChar
    for (let i = 0; i < foldedChar.length; i++) sourceIndex.push(index)
    index += char.length
  }
  sourceIndex.push(name.length)
  const start = folded.indexOf(foldedQuery)
  if (start < 0) return [{ text: name, isMatch: false }]
  const from = sourceIndex[start] ?? 0
  const lastSource = sourceIndex[start + foldedQuery.length - 1] ?? from
  const lastChar = name.slice(lastSource).codePointAt(0)
  let to = lastSource + (lastChar !== undefined && lastChar > 0xffff ? 2 : 1)
  // Why: a decomposed accent after the last matched letter belongs to it; split from it, it renders on its own.
  while (to < name.length && /\p{M}/u.test(name.charAt(to))) to++
  return [
    { text: name.slice(0, from), isMatch: false },
    { text: name.slice(from, to), isMatch: true },
    { text: name.slice(to), isMatch: false },
  ].filter((segment) => segment.text !== '')
}
