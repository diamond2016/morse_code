<script setup lang="ts">
import AppHeader from '@/components/AppHeader.vue'
import MainView from '@/components/MainView.vue'
</script>

<template>
  <div class="morse-code-app min-h-screen flex flex-col">
    <AppHeader />
    <MainView class="flex-1" />
  </div>
</template>

<style scoped>
@reference "./styles.css";

.morse-code-app {
  @apply font-sans antialiased;
}
</style>
