<template>
  <Teleport to="body">
    <div v-if="state.open" class="overlay overlay--modal" @click.self="closeDialog(false)" @keydown.esc="closeDialog(false)">
      <div
        class="sheet sheet--narrow"
        role="dialog"
        aria-modal="true"
        :aria-label="state.title"
      >
        <header class="sheet__head">
          <h3>{{ state.title }}</h3>
          <button type="button" class="icon-btn" aria-label="Close" @click="closeDialog(false)">
            <svg viewBox="0 0 20 20" width="16" height="16" aria-hidden="true">
              <path d="M4 4l12 12M16 4L4 16" stroke="currentColor" stroke-width="1.4" />
            </svg>
          </button>
        </header>

        <p v-if="state.message" class="dialog-message">{{ state.message }}</p>

        <label v-if="state.kind === 'prompt'" class="field">
          <span class="field-label">Reason</span>
          <input
            ref="inputEl"
            v-model="state.value"
            class="input"
            :class="{ 'input--error': state.error }"
            :placeholder="state.placeholder"
            maxlength="100"
            @keyup.enter="closeDialog(true)"
          />
          <span v-if="state.error" class="field-error">{{ state.error }}</span>
        </label>

        <footer class="sheet__foot">
          <button type="button" class="btn btn--quiet" @click="closeDialog(false)">
            {{ state.cancelText }}
          </button>
          <button
            type="button"
            class="btn"
            :class="state.danger ? 'btn--primary' : 'btn--ink'"
            @click="closeDialog(true)"
          >
            {{ state.confirmText }}
          </button>
        </footer>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { nextTick, ref, watch } from 'vue'
import { closeDialog, dialogState as state } from '@/utils/dialog'

const inputEl = ref(null)

watch(
  () => state.open,
  async (open) => {
    if (open && state.kind === 'prompt') {
      await nextTick()
      inputEl.value?.focus()
      inputEl.value?.select()
    }
  }
)
</script>

<style scoped>
.dialog-message {
  color: var(--ink-2);
  font-size: 14.5px;
  line-height: 1.6;
  margin-bottom: 18px;
}
</style>
