<script setup lang="ts">
import AppHeader from '@/components/AppHeader.vue'
import MainView from '@/components/MainView.vue'
</script>

<template>
  <div class="morse-code-app">
    <AppHeader />
    <MainView />
  </div>
</template>

<style scoped>
@reference "./styles.css";

.morse-code-app {
  @apply font-sans antialiased;
}
</style>
