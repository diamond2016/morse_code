import type { MorseDictionary } from '../services/morseApi'

export interface ValidationResult {
  isValid: boolean
  invalidCharacters: string[]
}

/** Validates text against the backend dictionary while allowing word-separating whitespace. */
export function validateEncodeText(text: string, dictionary: MorseDictionary): ValidationResult {
  const invalidCharacters = new Set<string>()

  for (const character of text) {
    if (character.trim() !== '' && !Object.hasOwn(dictionary, character.toUpperCase())) {
      invalidCharacters.add(character)
    }
  }

  const characters = [...invalidCharacters]
  return {
    isValid: characters.length === 0,
    invalidCharacters: characters,
  }
}

/** Validates that Morse input contains only dots, dashes, and literal spaces. */
export function validateDecodeMorse(morse: string): ValidationResult {
  const invalidCharacters = [...new Set([...morse].filter((character) => character !== '.' && character !== '-' && character !== ' '))]
  return {
    isValid: invalidCharacters.length === 0,
    invalidCharacters,
  }
}