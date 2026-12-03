<template>
  <div>
    <div class="console-head">
      <div>
        <h1>Categories</h1>
        <p class="console-head__sub">The order of the menu, and whether a section is on the floor.</p>
      </div>
      <div class="console-head__actions">
        <button type="button" class="btn btn--primary btn--small" @click="openCreate">
          New category
        </button>
      </div>
    </div>

    <div class="toolbar">
      <select v-model="typeFilter" class="select" aria-label="Filter by type" @change="load">
        <option value="all">All categories</option>
        <option value="1">Dish categories</option>
        <option value="2">Combo categories</option>
      </select>
      <span class="spacer"></span>
      <button type="button" class="btn btn--quiet btn--small" :disabled="loading" @click="load">
        Refresh
      </button>
    </div>

    <PageSkeleton v-if="loading" variant="table" :count="5" />

    <div v-else class="table-wrap">
      <table class="data">
        <thead>
          <tr>
            <th style="width: 70px">ID</th>
            <th style="width: 130px">Type</th>
            <th>Name</th>
            <th class="num" style="width: 90px">Sort</th>
            <th style="width: 120px">On the menu</th>
            <th style="width: 150px; text-align: right">Actions</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in categories" :key="row.id">
            <td class="mono muted">{{ row.id }}</td>
            <td>
              <span class="tag" :class="row.type === 2 ? 'tag--amber' : ''">
                {{ row.type === 1 ? 'Dish' : 'Combo' }}
              </span>
            </td>
            <td><strong>{{ row.name }}</strong></td>
            <td class="num">{{ row.sort }}</td>
            <td>
              <AppSwitch
                :model-value="row.status === 1"
                :label="`${row.name} visible`"
                @update:model-value="(value) => toggleStatus(row, value)"
              />
            </td>
            <td>
              <div class="row-actions">
                <button type="button" @click="openEdit(row)">Edit</button>
                <button type="button" class="is-danger" @click="remove(row)">Delete</button>
              </div>
            </td>
          </tr>
          <tr v-if="!categories.length">
            <td colspan="6">
              <p class="console-empty">No categories yet. Create one before adding dishes.</p>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <AppModal v-model="dialog.visible" :title="dialog.editing ? 'Edit category' : 'New category'" narrow>
      <form class="form-stack" @submit.prevent="save">
        <label class="field">
          <span class="field-label">Type</span>
          <select v-model.number="form.type" class="select">
            <option :value="1">Dish category</option>
            <option :value="2">Combo category</option>
          </select>
        </label>
        <label class="field">
          <span class="field-label">Name</span>
          <input v-model="form.name" class="input" maxlength="32" placeholder="Sichuan classics" />
        </label>
        <label class="field">
          <span class="field-label">Sort order</span>
          <input v-model.number="form.sort" class="input" type="number" min="0" max="9999" />
        </label>
        <label class="checkline">
          <AppSwitch v-model="form.status" />
          Visible on the menu
        </label>
      </form>
      <template #footer>
        <button type="button" class="btn btn--quiet" @click="dialog.visible = false">Cancel</button>
        <button type="button" class="btn btn--primary" :disabled="dialog.saving" @click="save">
          {{ dialog.saving ? 'Saving…' : 'Save category' }}
        </button>
      </template>
    </AppModal>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import AppModal from '@/components/AppModal.vue'
import AppSwitch from '@/components/AppSwitch.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import { createCategory, deleteCategory, getCategories, updateCategory } from '@/api/admin'
import { confirmDialog } from '@/utils/dialog'
import { toast } from '@/utils/toast'

const categories = ref([])
const loading = ref(true)
const typeFilter = ref('all')
const dialog = reactive({ visible: false, editing: false, saving: false })
const form = reactive({ id: null, type: 1, name: '', sort: 0, status: true })

onMounted(load)

async function load() {
  loading.value = true
  try {
    categories.value = await getCategories(
      typeFilter.value === 'all' ? undefined : Number(typeFilter.value)
    )
  } catch {
    categories.value = []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  Object.assign(form, { id: null, type: 1, name: '', sort: 0, status: true })
  dialog.editing = false
  dialog.visible = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id,
    type: row.type,
    name: row.name,
    sort: row.sort,
    status: row.status === 1
  })
  dialog.editing = true
  dialog.visible = true
}

async function save() {
  if (!form.name.trim()) {
    toast.warning('Give the category a name')
    return
  }
  dialog.saving = true
  try {
    const payload = {
      type: form.type,
      name: form.name.trim(),
      sort: form.sort,
      status: form.status ? 1 : 0
    }
    if (dialog.editing) await updateCategory(form.id, payload)
    else await createCategory(payload)
    dialog.visible = false
    toast.success('Category saved')
    await load()
  } catch {
    /* reported by the request layer */
  } finally {
    dialog.saving = false
  }
}

async function toggleStatus(row, value) {
  try {
    await updateCategory(row.id, {
      type: row.type,
      name: row.name,
      sort: row.sort,
      status: value ? 1 : 0
    })
    row.status = value ? 1 : 0
    toast.success(value ? 'Category is visible' : 'Category hidden')
  } catch {
    await load()
  }
}

async function remove(row) {
  const confirmed = await confirmDialog({
    title: `Delete “${row.name}”?`,
    message: 'Dishes in this category have to be moved or removed first.',
    confirmText: 'Delete',
    cancelText: 'Keep',
    danger: true
  })
  if (!confirmed) return
  try {
    await deleteCategory(row.id)
    toast.success('Category deleted')
    await load()
  } catch {
    /* reported by the request layer */
  }
}
</script>
