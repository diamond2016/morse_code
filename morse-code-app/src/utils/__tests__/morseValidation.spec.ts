import { describe, expect, it } from 'vitest'

import { validateDecodeMorse, validateEncodeText } from '../morseValidation'

const dictionary = {
  A: '.-',
  '1': '.----',
  '?': '..--..',
} as const

describe('validateEncodeText', () => {
  it('accepts either case, supported punctuation, digits, and whitespace', () => {
    expect(validateEncodeText('aA 1?\n', dictionary)).toEqual({
      isValid: true,
      invalidCharacters: [],
    })
  })

  it('reports distinct unsupported characters without rejecting supported input', () => {
    expect(validateEncodeText('A@!@', dictionary)).toEqual({
      isValid: false,
      invalidCharacters: ['@', '!'],
    })
  })
})

describe('validateDecodeMorse', () => {
  it('accepts dots, dashes, and literal spaces', () => {
    expect(validateDecodeMorse('.- -- .')).toEqual({
      isValid: true,
      invalidCharacters: [],
    })
  })

  it('rejects newlines, tabs, and other characters', () => {
    expect(validateDecodeMorse('.-\tX\n')).toEqual({
      isValid: false,
      invalidCharacters: ['\t', 'X', '\n'],
    })
  })
})