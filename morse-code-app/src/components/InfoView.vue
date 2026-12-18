<script setup lang="ts">
// InfoView: small area bottom, used to display to the user info or error messages
</script>

<template>
  <div class="info-view bg-white dark:bg-gray-900 border border-gray-200 dark:border-gray-800 rounded-xl px-4 py-3 text-sm text-gray-700 dark:text-gray-300 flex items-center justify-between shadow-xs">
    <div class="flex items-center gap-3">
      <span class="inline-block w-2.5 h-2.5 rounded-full bg-emerald-500 shadow-[0_0_8px_rgba(16,185,129,0.5)]"></span>
      <span class="font-semibold text-gray-900 dark:text-gray-100">Status:</span>
      <span class="text-gray-600 dark:text-gray-400">Ready for encoding and decoding</span>
    </div>
    <div class="text-xs font-mono text-gray-400 dark:text-gray-500">
      v1.0.0
    </div>
  </div>
</template>
