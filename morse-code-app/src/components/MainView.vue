<script setup lang="ts">
import Encode from '@/components/Encode.vue'
import Decode from '@/components/Decode.vue'
</script>

<template>
  <!-- flex-col  mobile, md:flex-row tablet/desktop -->
  <main class="main-view min-h-[80vh] flex flex-col md:flex-row gap-4 p-4">

    <!-- Area Left (Encode) -->
    <div class="flex-1 flex flex-col">
      <Encode class="flex-1" />
    </div>

    <!-- Area Right(Decode) -->
    <div class="flex-1 flex flex-col">
      <Decode class="flex-1" />
    </div>

  </main>
</template>


