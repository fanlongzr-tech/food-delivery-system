<template>
  <Teleport to="body">
    <div v-if="modelValue" class="overlay" @click.self="close">
      <aside class="drawer" role="dialog" aria-modal="true" :aria-label="title">
        <header class="sheet__head">
          <div>
            <p class="eyebrow eyebrow--plain">{{ eyebrow }}</p>
            <h3>{{ title }}</h3>
          </div>
          <button type="button" class="icon-btn" aria-label="Close" @click="close">
            <svg viewBox="0 0 20 20" width="16" height="16" aria-hidden="true">
              <path d="M4 4l12 12M16 4L4 16" stroke="currentColor" stroke-width="1.4" />
            </svg>
          </button>
        </header>
        <slot />
      </aside>
    </div>
  </Teleport>
</template>

<script setup>
import { onMounted, onUnmounted } from 'vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  title: { type: String, default: '' },
  eyebrow: { type: String, default: '' }
})
const emit = defineEmits(['update:modelValue'])

function close() {
  emit('update:modelValue', false)
}

function onKey(event) {
  if (event.key === 'Escape' && props.modelValue) close()
}

onMounted(() => document.addEventListener('keydown', onKey))
onUnmounted(() => document.removeEventListener('keydown', onKey))
</script>
