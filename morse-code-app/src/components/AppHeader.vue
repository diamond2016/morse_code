<script setup lang="ts">
import logoImg from '@/assets/logo.png'
</script>

<template>
  <header class="app-header bg-white dark:bg-gray-900 border-b border-gray-200 dark:border-gray-800 px-6 py-4 flex items-center justify-between shadow-xs">
    <div class="flex items-center gap-3">
      <img :src="logoImg" class="w-10 h-10 object-contain rounded-lg shadow-xs" alt="Morse Code App Logo" />
      <div>
        <h1 class="text-xl font-bold tracking-tight text-gray-900 dark:text-gray-100">Morse Code Encoder & Decoder</h1>
        <p class="text-xs text-gray-500 dark:text-gray-400">Professional Morse translation suite with audio support</p>
      </div>
    </div>
  </header>
</template>
