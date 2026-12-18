<script setup lang="ts">
import { onMounted, ref } from 'vue'

import Encode from '@/components/Encode.vue'
import Decode from '@/components/Decode.vue'
import InfoView from '@/components/InfoView.vue'
import { fetchDictionary, type MorseDictionary } from '@/services/morseApi'
import type { StatusMessage } from '@/types'

const dictionary = ref<MorseDictionary | null>(null)
const dictionaryLoading = ref(true)
const status = ref<StatusMessage>({
  message: 'Loading Morse dictionary…',
  severity: 'info',
})

function updateStatus(message: StatusMessage): void {
  status.value = message
}

async function loadDictionary(): Promise<void> {
  try {
    dictionary.value = await fetchDictionary()
    updateStatus({
      message: 'Ready for encoding and decoding.',
      severity: 'success',
    })
  } catch (error: unknown) {
    const reason = error instanceof Error ? error.message : 'An unexpected error occurred.'
    updateStatus({
      message: `Could not load the Morse dictionary: ${reason} Refresh the page to retry.`,
      severity: 'error',
    })
  } finally {
    dictionaryLoading.value = false
  }
}

onMounted(() => {
  void loadDictionary()
})
</script>

<template>
  <main class="main-view flex-1 flex flex-col p-6 gap-6 bg-gray-50 dark:bg-gray-950 max-w-7xl mx-auto w-full">
    <!-- Top section: Encode and Decode side by side on desktop, stacked on mobile -->
    <div class="grid grid-cols-1 md:grid-cols-2 gap-6 flex-1">
      <div class="flex flex-col">
        <Encode
          class="flex-1"
          :dictionary="dictionary"
          :dictionary-loading="dictionaryLoading"
          @status="updateStatus"
        />
      </div>

      <div class="flex flex-col">
        <Decode class="flex-1" @status="updateStatus" />
      </div>
    </div>

    <!-- Bottom area: InfoView -->
    <div class="w-full">
      <InfoView :message="status.message" :severity="status.severity" />
    </div>
  </main>
</template>
