import { describe, expect, it } from 'vitest'

import { highlightMatch } from './format'

describe('highlightMatch', () => {
  it('leaves the name whole for a blank query', () => {
    expect(highlightMatch('Genesis', '  ')).toEqual([{ text: 'Genesis', isMatch: false }])
  })

  it('leaves the name whole when the query is not in it', () => {
    expect(highlightMatch('Genesis', 'xyz')).toEqual([{ text: 'Genesis', isMatch: false }])
  })

  it('marks the first match ignoring case', () => {
    expect(highlightMatch('1 Samuel', 'SAM')).toEqual([
      { text: '1 ', isMatch: false },
      { text: 'Sam', isMatch: true },
      { text: 'uel', isMatch: false },
    ])
  })

  it('matches ignoring accents in the name and the query, keeping the name as written', () => {
    expect(highlightMatch('Gênesis', 'genes')).toEqual([
      { text: 'Gênes', isMatch: true },
      { text: 'is', isMatch: false },
    ])
    expect(highlightMatch('Exodus', 'ÉXO')).toEqual([
      { text: 'Exo', isMatch: true },
      { text: 'dus', isMatch: false },
    ])
  })

  it('keeps a decomposed accent inside the match', () => {
    const name = 'Gênesis'

    expect(highlightMatch(name, 'gen')).toEqual([
      { text: 'Gên', isMatch: true },
      { text: 'esis', isMatch: false },
    ])
  })

  it('keeps the decomposed accent of the last matched letter inside the match', () => {
    expect(highlightMatch('Gênesis', 'ge')).toEqual([
      { text: 'Gê', isMatch: true },
      { text: 'nesis', isMatch: false },
    ])
  })

  it('marks a match at the end of the name', () => {
    expect(highlightMatch('Ruth', 'uth')).toEqual([
      { text: 'R', isMatch: false },
      { text: 'uth', isMatch: true },
    ])
  })
})
