<template>
  <Teleport to="body">
    <div class="toast-stack" aria-live="polite" aria-atomic="false">
      <div v-for="item in toasts" :key="item.id" class="toast" :class="`toast--${item.tone}`">
        <span>{{ item.message }}</span>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { toasts } from '@/utils/toast'
</script>
