<template>
  <span class="status-pill" :class="`status-${meta.type}`">{{ meta.label }}</span>
</template>

<script setup>
import { computed } from 'vue'
import { statusMeta } from '@/utils/format'

const props = defineProps({
  status: { type: Number, required: true }
})

const meta = computed(() => statusMeta(props.status))
</script>
