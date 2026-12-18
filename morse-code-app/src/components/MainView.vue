<script setup lang="ts">
import Encode from '@/components/Encode.vue'
import Decode from '@/components/Decode.vue'
import InfoView from '@/components/InfoView.vue'
</script>

<template>
  <main class="main-view flex-1 flex flex-col p-6 gap-6 bg-gray-50 dark:bg-gray-950 max-w-7xl mx-auto w-full">
    <!-- Top section: Encode and Decode side by side on desktop, stacked on mobile -->
    <div class="grid grid-cols-1 md:grid-cols-2 gap-6 flex-1">
      <div class="flex flex-col">
        <Encode class="flex-1" />
      </div>

      <div class="flex flex-col">
        <Decode class="flex-1" />
      </div>
    </div>

    <!-- Bottom area: InfoView -->
    <div class="w-full">
      <InfoView />
    </div>
  </main>
</template>
