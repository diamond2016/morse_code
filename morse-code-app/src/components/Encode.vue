<script setup lang="ts">

</script>

<template>
  <section class="encode-section border border-gray-300 p-4 min-w-[300px]">
    <h2 class="text-lg font-semibold mb-4 border-b border-gray-200 pb-2">Encode</h2>
    <div class="mb-4">
      <textarea
        placeholder="Enter text to encode..."
        class="w-full p-2 border border-gray-300 rounded resize-none min-h[60px]"
      ></textarea>
    </div>
    <div class="flex gap-2">
      <button
        class="btn-encode px-4 py-2 bg-blue-500 text-white rounded"
      >
        Encode
      </button>
      <label class="flex items-center gap-2">
        <input type="checkbox" class="rounded" />
        Play sound
      </label>
    </div>
    <div class="mt-4 p-3 border-t border-gray-200">
      <h3 class="font-medium mb-2">Morse Code:</h3>
      <pre class="whitespace-pre font-mono text-sm text-gray-600">encodedText</pre>
    </div>
  </section>
</template>
