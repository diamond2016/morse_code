<script setup lang="ts">
import { ref } from 'vue'
import logoImg from '@/assets/logo.png'

const logoImgRef = ref(logoImg)
</script>

<template>
  <header class="app-header border-b border-gray-200">
    <div class="flex items-center gap-4">
      <img :src="logoImgRef" class="app-logo" alt="Morse Code App" width="40" height="40" />
      <h1 class="text-xl font-bold">Morse Code Encoder - Decoder</h1>
    </div>
  </header>
</template>

