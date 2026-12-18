<script setup lang="ts">
import { computed, ref } from 'vue'

import decodeImg from '@/assets/decode.png'
import { decodeMorse } from '@/services/morseApi'
import { validateDecodeMorse } from '@/utils/morseValidation'
import type { StatusMessage } from '@/types'

const emit = defineEmits<{
  status: [message: StatusMessage]
}>()

const input = ref('')
const decodedText = ref('')
const skippedTokens = ref<string[]>([])
const isDecoding = ref(false)

const validation = computed(() => validateDecodeMorse(input.value))
const validationMessage = computed(() => {
  if (validation.value.isValid) {
    return ''
  }
  const characters = validation.value.invalidCharacters.map((character) => {
    if (character === '\n') {
      return 'newline'
    }
    if (character === '\t') {
      return 'tab'
    }
    return `“${character}”`
  }).join(', ')
  return `Only dots, dashes, and literal spaces are allowed. Invalid: ${characters}`
})

function sendStatus(message: string, severity: StatusMessage['severity']): void {
  emit('status', { message, severity })
}

async function handleDecode(): Promise<void> {
  if (input.value.trim() === '') {
    sendStatus('Enter Morse code before decoding.', 'error')
    return
  }

  if (!validation.value.isValid) {
    sendStatus(validationMessage.value, 'error')
    return
  }

  isDecoding.value = true
  decodedText.value = ''
  skippedTokens.value = []
  try {
    const response = await decodeMorse(input.value)
    decodedText.value = response.text
    skippedTokens.value = response.skippedTokens
    if (response.skippedTokens.length > 0) {
      sendStatus(`Decoded with skipped Morse tokens: ${response.skippedTokens.join(', ')}`, 'warning')
    } else {
      sendStatus('Morse code decoded successfully.', 'success')
    }
  } catch (error: unknown) {
    sendStatus(error instanceof Error ? error.message : 'Decoding failed. Please try again.', 'error')
  } finally {
    isDecoding.value = false
  }
}
</script>

<template>
  <section class="decode-section bg-white dark:bg-gray-900 border border-gray-200 dark:border-gray-800 rounded-xl p-6 shadow-sm flex flex-col justify-between h-full">
    <div>
      <div class="flex items-center gap-3 mb-4 pb-3 border-b border-gray-100 dark:border-gray-800">
        <img :src="decodeImg" class="w-8 h-8 object-contain rounded" alt="Decode Icon" />
        <h2 class="text-lg font-bold text-gray-900 dark:text-gray-100">Decode</h2>
      </div>

      <form class="mb-4" @submit.prevent="handleDecode">
        <label for="decode-input" class="block text-xs font-semibold uppercase tracking-wider text-gray-500 dark:text-gray-400 mb-1.5">Morse Input</label>
        <textarea
          id="decode-input"
          v-model="input"
          aria-label="Morse code input to decode"
          :aria-invalid="!validation.isValid"
          aria-describedby="decode-validation"
          placeholder="Enter Morse code (.- .. -.-.)..."
          class="w-full p-3 border border-gray-300 dark:border-gray-700 rounded-lg resize-none min-h-[110px] focus:ring-2 focus:ring-green-500 focus:outline-hidden bg-gray-50 dark:bg-gray-950 text-gray-900 dark:text-gray-100 font-mono text-sm"
          rows="3"
          :disabled="isDecoding"
        />
        <p id="decode-validation" class="mt-2 text-sm text-red-600 dark:text-red-400" aria-live="polite">
          {{ validationMessage }}
        </p>

        <div class="flex items-center justify-between gap-4 mt-4">
          <button
            type="submit"
            :disabled="isDecoding"
            class="btn-decode px-5 py-2.5 bg-green-600 hover:bg-green-700 disabled:opacity-50 disabled:cursor-not-allowed text-white font-medium rounded-lg shadow-xs transition-colors flex items-center gap-2 cursor-pointer"
          >
            <span>{{ isDecoding ? 'Decoding…' : 'Decode' }}</span>
          </button>
        </div>
      </form>
    </div>

    <div class="mt-4 pt-4 border-t border-gray-100 dark:border-gray-800 bg-gray-50 dark:bg-gray-950 p-4 rounded-lg">
      <h3 class="text-xs font-semibold uppercase tracking-wider text-gray-500 dark:text-gray-400 mb-2">Decoded Text Output</h3>
      <pre class="whitespace-pre-wrap font-mono text-sm text-gray-800 dark:text-gray-200 min-h-[50px]" aria-label="Decoded text result" aria-live="polite">{{ decodedText || 'Your decoded text will appear here.' }}</pre>
      <p v-if="skippedTokens.length > 0" class="mt-2 text-sm text-amber-700 dark:text-amber-300" role="status">
        Skipped unrecognized Morse token{{ skippedTokens.length > 1 ? 's' : '' }}: {{ skippedTokens.join(', ') }}
      </p>
    </div>
  </section>
</template>
