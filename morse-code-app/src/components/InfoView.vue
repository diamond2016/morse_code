<script setup lang="ts">
import { computed } from 'vue'

import type { StatusSeverity } from '@/types'

interface Props {
  message: string
  severity: StatusSeverity
}

const props = defineProps<Props>()

const dotClass = computed(() => ({
  info: 'bg-blue-500',
  success: 'bg-emerald-500',
  warning: 'bg-amber-500',
  error: 'bg-red-500',
}[props.severity]))

const messageClass = computed(() => ({
  info: 'text-gray-600 dark:text-gray-400',
  success: 'text-emerald-700 dark:text-emerald-300',
  warning: 'text-amber-700 dark:text-amber-300',
  error: 'text-red-700 dark:text-red-300',
}[props.severity]))
</script>

<template>
  <div
    class="info-view bg-white dark:bg-gray-900 border border-gray-200 dark:border-gray-800 rounded-xl px-4 py-3 text-sm text-gray-700 dark:text-gray-300 flex flex-wrap items-center justify-between gap-3 shadow-xs"
    :role="severity === 'error' ? 'alert' : 'status'"
    :aria-live="severity === 'error' ? 'assertive' : 'polite'"
  >
    <div class="flex items-center gap-3">
      <span class="inline-block w-2.5 h-2.5 rounded-full" :class="dotClass" aria-hidden="true"></span>
      <span class="font-semibold text-gray-900 dark:text-gray-100">Status:</span>
      <span :class="messageClass">{{ message }}</span>
    </div>
    <div class="text-xs font-mono text-gray-400 dark:text-gray-500">
      v1.0.0
    </div>
  </div>
</template>
