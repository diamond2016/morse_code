<script setup lang="ts">
import decodeImg from '@/assets/decode.png'
</script>

<template>
  <section class="decode-section bg-white dark:bg-gray-900 border border-gray-200 dark:border-gray-800 rounded-xl p-6 shadow-sm flex flex-col justify-between h-full">
    <div>
      <div class="flex items-center gap-3 mb-4 pb-3 border-b border-gray-100 dark:border-gray-800">
        <img :src="decodeImg" class="w-8 h-8 object-contain rounded" alt="Decode Icon" />
        <h2 class="text-lg font-bold text-gray-900 dark:text-gray-100">Decode</h2>
      </div>

      <div class="mb-4">
        <label class="block text-xs font-semibold uppercase tracking-wider text-gray-500 dark:text-gray-400 mb-1.5">Morse Input</label>
        <textarea
          placeholder="Enter Morse code (.- .. -.-.)..."
          class="w-full p-3 border border-gray-300 dark:border-gray-700 rounded-lg resize-none min-h-[110px] focus:ring-2 focus:ring-green-500 focus:outline-hidden bg-gray-50 dark:bg-gray-950 text-gray-900 dark:text-gray-100 font-mono text-sm"
          rows="3"
        ></textarea>
      </div>

      <div class="flex items-center justify-between gap-4 mb-4">
        <button
          type="button"
          class="btn-decode px-5 py-2.5 bg-green-600 hover:bg-green-700 text-white font-medium rounded-lg shadow-xs transition-colors flex items-center gap-2 cursor-pointer"
        >
          <span>Decode</span>
        </button>
      </div>
    </div>

    <div class="mt-4 pt-4 border-t border-gray-100 dark:border-gray-800 bg-gray-50 dark:bg-gray-950 p-4 rounded-lg">
      <h3 class="text-xs font-semibold uppercase tracking-wider text-gray-500 dark:text-gray-400 mb-2">Decoded Text Output</h3>
      <pre class="whitespace-pre-wrap font-mono text-sm text-gray-800 dark:text-gray-200 min-h-[50px]">MORSE</pre>
    </div>
  </section>
</template>
