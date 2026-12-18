<script setup lang="ts">
import { computed, onBeforeUnmount, ref } from 'vue'

import encodeImg from '@/assets/encode.png'
import { encodeText, fetchEncodeSound, type MorseDictionary } from '@/services/morseApi'
import { validateEncodeText } from '@/utils/morseValidation'
import type { StatusMessage } from '@/types'

interface Props {
  dictionary: MorseDictionary | null
  dictionaryLoading: boolean
}

const props = defineProps<Props>()
const emit = defineEmits<{
  status: [message: StatusMessage]
}>()

const input = ref('')
const morseOutput = ref('')
const isEncoding = ref(false)
const isAudioLoading = ref(false)
const playSound = ref(false)
const audioUrl = ref<string | null>(null)
const audioPlayer = ref<HTMLAudioElement | null>(null)
const isPlaying = ref(false)

const validation = computed(() => {
  if (!props.dictionary || input.value.trim() === '') {
    return { isValid: true, invalidCharacters: [] }
  }
  return validateEncodeText(input.value, props.dictionary)
})

const validationMessage = computed(() => {
  if (validation.value.isValid) {
    return ''
  }
  const characters = validation.value.invalidCharacters.map((character) => `“${character}”`).join(', ')
  return `Unsupported character${validation.value.invalidCharacters.length > 1 ? 's' : ''}: ${characters}`
})

function sendStatus(message: string, severity: StatusMessage['severity']): void {
  emit('status', { message, severity })
}

function releaseAudio(): void {
  if (audioUrl.value) {
    audioPlayer.value?.pause()
    URL.revokeObjectURL(audioUrl.value)
    audioUrl.value = null
  }
  isPlaying.value = false
}

function errorMessage(error: unknown): string {
  return error instanceof Error ? error.message : 'Please try again.'
}

function handleAudioPlay(): void {
  isPlaying.value = true
  sendStatus('Playing Morse audio.', 'info')
}

function handleAudioPause(): void {
  isPlaying.value = false
}

function handleAudioEnded(): void {
  isPlaying.value = false
  sendStatus('Morse audio playback finished.', 'info')
}

function handleAudioError(): void {
  isPlaying.value = false
  if (audioUrl.value) {
    sendStatus('Morse audio playback failed. The encoded Morse code remains available.', 'error')
  }
}

async function handleEncode(): Promise<void> {
  if (isEncoding.value) {
    return
  }

  if (input.value.trim() === '') {
    sendStatus('Enter text before encoding.', 'error')
    return
  }

  if (!props.dictionary) {
    sendStatus('Encoding is unavailable because the Morse dictionary did not load.', 'error')
    return
  }

  const currentValidation = validateEncodeText(input.value, props.dictionary)
  if (!currentValidation.isValid) {
    const invalidCharacters = currentValidation.invalidCharacters.map((character) => `“${character}”`).join(', ')
    sendStatus(`Unsupported character${currentValidation.invalidCharacters.length > 1 ? 's' : ''}: ${invalidCharacters}`, 'error')
    return
  }

  isEncoding.value = true
  morseOutput.value = ''
  releaseAudio()
  try {
    const response = await encodeText(input.value)
    morseOutput.value = response.morse

    if (!playSound.value) {
      sendStatus('Text encoded successfully.', 'success')
      return
    }

    isAudioLoading.value = true
    try {
      const audioBlob = await fetchEncodeSound(input.value)
      audioUrl.value = URL.createObjectURL(audioBlob)
      sendStatus('Text encoded. Morse audio is ready for playback.', 'success')
    } catch (error: unknown) {
      sendStatus(`${errorMessage(error)} Morse output is available, but audio generation failed.`, 'error')
    } finally {
      isAudioLoading.value = false
    }
  } catch (error: unknown) {
    sendStatus(`${errorMessage(error)} Encoding failed.`, 'error')
  } finally {
    isEncoding.value = false
  }
}

onBeforeUnmount(releaseAudio)
</script>

<template>
  <section class="encode-section bg-white dark:bg-gray-900 border border-gray-200 dark:border-gray-800 rounded-xl p-6 shadow-sm flex flex-col justify-between h-full">
    <div>
      <div class="flex items-center gap-3 mb-4 pb-3 border-b border-gray-100 dark:border-gray-800">
        <img :src="encodeImg" class="w-8 h-8 object-contain rounded" alt="Encode Icon" />
        <h2 class="text-lg font-bold text-gray-900 dark:text-gray-100">Encode</h2>
      </div>
      
      <form class="mb-4" @submit.prevent="handleEncode">
        <label for="encode-input" class="block text-xs font-semibold uppercase tracking-wider text-gray-500 dark:text-gray-400 mb-1.5">Text Input</label>
        <textarea
          id="encode-input"
          v-model="input"
          aria-label="Text input to encode"
          :aria-invalid="!validation.isValid"
          aria-describedby="encode-validation"
          placeholder="Enter text to encode..."
          class="w-full p-3 border border-gray-300 dark:border-gray-700 rounded-lg resize-none min-h-[110px] focus:ring-2 focus:ring-blue-500 focus:outline-hidden bg-gray-50 dark:bg-gray-950 text-gray-900 dark:text-gray-100 font-mono text-sm"
          rows="3"
          :disabled="isEncoding"
        />
        <p id="encode-validation" class="mt-2 text-sm text-red-600 dark:text-red-400" aria-live="polite">
          {{ validationMessage }}
        </p>
        <p v-if="dictionaryLoading" class="mt-2 text-sm text-gray-500" role="status">Loading Morse dictionary…</p>
        <p v-else-if="!dictionary" class="mt-2 text-sm text-red-600" role="status">
          Encoding is unavailable until the dictionary is loaded.
        </p>

        <div class="flex flex-wrap items-center justify-between gap-4 mt-4">
          <button
            type="submit"
            :disabled="isEncoding || dictionaryLoading || !dictionary"
            class="btn-encode px-5 py-2.5 bg-blue-600 hover:bg-blue-700 disabled:opacity-50 disabled:cursor-not-allowed text-white font-medium rounded-lg shadow-xs transition-colors flex items-center gap-2 cursor-pointer"
          >
            <span>{{ isAudioLoading ? 'Generating audio…' : isEncoding ? 'Encoding…' : 'Encode' }}</span>
          </button>

          <label for="encode-play-sound" class="flex items-center gap-2 text-sm font-medium text-gray-700 dark:text-gray-300 cursor-pointer select-none">
            <input
              id="encode-play-sound"
              v-model="playSound"
              type="checkbox"
              :disabled="isEncoding"
              class="w-4 h-4 text-blue-600 border-gray-300 rounded focus:ring-blue-500"
            />
            Play sound
          </label>
        </div>
      </form>
    </div>

    <div class="mt-4 pt-4 border-t border-gray-100 dark:border-gray-800 bg-gray-50 dark:bg-gray-950 p-4 rounded-lg">
      <h3 class="text-xs font-semibold uppercase tracking-wider text-gray-500 dark:text-gray-400 mb-2">Morse Code Output</h3>
      <pre class="whitespace-pre-wrap font-mono text-sm text-gray-800 dark:text-gray-200 min-h-[50px]" aria-label="Encoded Morse code result" aria-live="polite">{{ morseOutput || 'Your Morse code will appear here.' }}</pre>
      <div v-if="audioUrl" class="mt-4 rounded-lg border border-blue-100 dark:border-blue-900 bg-blue-50 dark:bg-blue-950 p-4">
        <label for="morse-audio-player" class="block text-xs font-semibold uppercase tracking-wider text-gray-600 dark:text-gray-300 mb-2">
          Morse Audio Playback
        </label>
        <audio
          id="morse-audio-player"
          ref="audioPlayer"
          :src="audioUrl"
          controls
          preload="none"
          aria-label="Morse code audio player"
          class="w-full"
          @play="handleAudioPlay"
          @pause="handleAudioPause"
          @ended="handleAudioEnded"
          @error="handleAudioError"
        />
        <p class="mt-2 text-sm text-gray-600 dark:text-gray-300" role="status" aria-live="polite">
          {{ isPlaying ? 'Playing Morse audio.' : 'Audio ready. Use the player controls to listen.' }}
        </p>
      </div>
    </div>
  </section>
</template>
