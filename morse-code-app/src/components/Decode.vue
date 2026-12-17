<script setup lang="ts">

</script>

<template>
  <section class="decode-section border border-gray-300 p-4 min-w-[300px]">
    <h2 class="text-lg font-semibold mb-4 border-b border-gray-200 pb-2">Decode</h2>
    <div class="mb-4">
      <textarea
        placeholder="Enter Morse code (.- .. -.-.)"
        class="w-full p-2 border border-gray-300 rounded resize-none min-h[60px]"
      ></textarea>
    </div>
    <div class="flex gap-2">
      <button
        class="btn-decode px-4 py-2 bg-green-500 text-white rounded"
      >
        Decode
      </button>
    </div>
    <div class="mt-4 p-3 border-t border-gray-200">
      <h3 class="font-medium mb-2">Decoded Text:</h3>
      <pre class="whitespace-pre font-mono text-sm text-gray-600"> decodedText </pre>
    </div>
  </section>
</template>

