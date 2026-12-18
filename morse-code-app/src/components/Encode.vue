<script setup lang="ts">
import encodeImg from '@/assets/encode.png'
</script>

<template>
  <section class="encode-section bg-white dark:bg-gray-900 border border-gray-200 dark:border-gray-800 rounded-xl p-6 shadow-sm flex flex-col justify-between h-full">
    <div>
      <div class="flex items-center gap-3 mb-4 pb-3 border-b border-gray-100 dark:border-gray-800">
        <img :src="encodeImg" class="w-8 h-8 object-contain rounded" alt="Encode Icon" />
        <h2 class="text-lg font-bold text-gray-900 dark:text-gray-100">Encode</h2>
      </div>
      
      <div class="mb-4">
        <label class="block text-xs font-semibold uppercase tracking-wider text-gray-500 dark:text-gray-400 mb-1.5">Text Input</label>
        <textarea
          placeholder="Enter text to encode..."
          class="w-full p-3 border border-gray-300 dark:border-gray-700 rounded-lg resize-none min-h-[110px] focus:ring-2 focus:ring-blue-500 focus:outline-hidden bg-gray-50 dark:bg-gray-950 text-gray-900 dark:text-gray-100 font-mono text-sm"
          rows="3"
        ></textarea>
      </div>

      <div class="flex flex-wrap items-center justify-between gap-4 mb-4">
        <button
          type="button"
          class="btn-encode px-5 py-2.5 bg-blue-600 hover:bg-blue-700 text-white font-medium rounded-lg shadow-xs transition-colors flex items-center gap-2 cursor-pointer"
        >
          <span>Encode</span>
        </button>
        
        <label class="flex items-center gap-2 text-sm font-medium text-gray-700 dark:text-gray-300 cursor-pointer select-none">
          <input type="checkbox" class="w-4 h-4 text-blue-600 border-gray-300 rounded focus:ring-blue-500" />
          Play sound
        </label>
      </div>
    </div>

    <div class="mt-4 pt-4 border-t border-gray-100 dark:border-gray-800 bg-gray-50 dark:bg-gray-950 p-4 rounded-lg">
      <h3 class="text-xs font-semibold uppercase tracking-wider text-gray-500 dark:text-gray-400 mb-2">Morse Code Output</h3>
      <pre class="whitespace-pre-wrap font-mono text-sm text-gray-800 dark:text-gray-200 min-h-[50px]">- .- --. .. -.</pre>
    </div>
  </section>
</template>
