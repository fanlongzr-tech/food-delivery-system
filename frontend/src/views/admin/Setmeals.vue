<template>
  <div>
    <div class="console-head">
      <div>
        <h1>Combos</h1>
        <p class="console-head__sub">A combo is a price for two dishes. Build it from the menu below.</p>
      </div>
      <div class="console-head__actions">
        <button type="button" class="btn btn--primary btn--small" @click="openCreate">New combo</button>
      </div>
    </div>

    <div class="toolbar">
      <input
        v-model="keyword"
        class="input"
        placeholder="Search by name prefix"
        aria-label="Search combos"
        @keyup.enter="load"
      />
      <select v-model="categoryId" class="select" aria-label="Filter by category" @change="load">
        <option :value="null">All categories</option>
        <option v-for="category in categories" :key="category.id" :value="category.id">
          {{ category.name }}
        </option>
      </select>
      <button type="button" class="btn btn--quiet btn--small" @click="load">Search</button>
      <button type="button" class="btn btn--text" @click="resetFilters">Reset</button>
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
            <th style="width: 64px">ID</th>
            <th>Combo</th>
            <th style="width: 170px">Category</th>
            <th class="num" style="width: 100px">Price</th>
            <th class="num" style="width: 90px">Stock</th>
            <th style="width: 110px">On sale</th>
            <th style="width: 130px; text-align: right">Actions</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in setmeals" :key="row.id">
            <td class="mono muted">{{ row.id }}</td>
            <td>
              <div class="cell-name">
                <strong>{{ row.name }}</strong>
                <span>{{ row.description }}</span>
              </div>
            </td>
            <td class="muted">{{ categoryName(row.categoryId) }}</td>
            <td class="num money">{{ money(row.price) }}</td>
            <td class="num" :class="{ low: row.stock <= 5 }">{{ row.stock }}</td>
            <td>
              <AppSwitch
                :model-value="row.status === 1"
                :label="`${row.name} on sale`"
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
          <tr v-if="!setmeals.length">
            <td colspan="7">
              <p class="console-empty">No combos yet. Build one from two dishes on the menu.</p>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <AppModal v-model="dialog.visible" :title="dialog.editing ? 'Edit combo' : 'New combo'" wide>
      <form class="form-stack" @submit.prevent="save">
        <div class="form-grid">
          <label class="field">
            <span class="field-label">Name</span>
            <input v-model="form.name" class="input" maxlength="64" />
          </label>
          <label class="field">
            <span class="field-label">Category</span>
            <select v-model.number="form.categoryId" class="select">
              <option v-for="category in categories" :key="category.id" :value="category.id">
                {{ category.name }}
              </option>
            </select>
          </label>
          <label class="field">
            <span class="field-label">Price (¥)</span>
            <input v-model.number="form.price" class="input" type="number" min="0" step="0.5" />
          </label>
          <label class="field">
            <span class="field-label">Stock</span>
            <input v-model.number="form.stock" class="input" type="number" min="0" max="999999" />
          </label>
        </div>

        <div class="field">
          <span class="field-label">On sale</span>
          <AppSwitch v-model="form.status" />
        </div>

        <label class="field">
          <span class="field-label">Description</span>
          <textarea v-model="form.description" class="textarea" maxlength="255" rows="2"></textarea>
        </label>

        <div class="compose">
          <div class="compose__head">
            <span class="field-label">Composition</span>
            <button type="button" class="btn btn--text" @click="addDishRow">+ Add a dish</button>
          </div>

          <div v-for="(item, index) in form.dishes" :key="index" class="compose__row">
            <select v-model.number="item.dishId" class="select" aria-label="Dish">
              <option :value="null" disabled>Choose a dish</option>
              <option v-for="dish in dishes" :key="dish.id" :value="dish.id">
                {{ dish.name }} · {{ money(dish.price) }}
              </option>
            </select>
            <input
              v-model.number="item.copies"
              class="input compose__copies"
              type="number"
              min="1"
              max="99"
              aria-label="Copies"
            />
            <button type="button" class="btn btn--text" @click="form.dishes.splice(index, 1)">
              Remove
            </button>
          </div>

          <p v-if="!form.dishes.length" class="form-note">
            A combo needs at least one dish. Add one above.
          </p>
        </div>
      </form>

      <template #footer>
        <button type="button" class="btn btn--quiet" @click="dialog.visible = false">Cancel</button>
        <button type="button" class="btn btn--primary" :disabled="dialog.saving" @click="save">
          {{ dialog.saving ? 'Saving…' : 'Save combo' }}
        </button>
      </template>
    </AppModal>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import AppModal from '@/components/AppModal.vue'
import AppSwitch from '@/components/AppSwitch.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import {
  createSetmeal,
  deleteSetmeal,
  getCategories,
  getDishes,
  getSetmealAdmin,
  getSetmeals,
  updateSetmeal,
  updateSetmealStatus
} from '@/api/admin'
import { confirmDialog } from '@/utils/dialog'
import { money } from '@/utils/format'
import { toast } from '@/utils/toast'

const setmeals = ref([])
const categories = ref([])
const dishes = ref([])
const loading = ref(true)
const keyword = ref('')
const categoryId = ref(null)
const dialog = reactive({ visible: false, editing: false, saving: false })
const form = reactive({
  id: null,
  name: '',
  categoryId: null,
  price: 0,
  stock: 100,
  image: '',
  description: '',
  status: true,
  dishes: []
})

const categoryMap = computed(() => new Map(categories.value.map((item) => [item.id, item.name])))

onMounted(async () => {
  await Promise.all([loadCategories(), loadDishes()])
  await load()
})

async function loadCategories() {
  try {
    categories.value = await getCategories(2)
  } catch {
    categories.value = []
  }
}

async function loadDishes() {
  try {
    dishes.value = await getDishes({})
  } catch {
    dishes.value = []
  }
}

async function load() {
  loading.value = true
  try {
    setmeals.value = await getSetmeals({
      keyword: keyword.value || undefined,
      categoryId: categoryId.value || undefined
    })
  } catch {
    setmeals.value = []
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  keyword.value = ''
  categoryId.value = null
  load()
}

function categoryName(id) {
  return categoryMap.value.get(id) || `#${id}`
}

function addDishRow() {
  form.dishes.push({ dishId: null, copies: 1 })
}

function openCreate() {
  Object.assign(form, {
    id: null,
    name: '',
    categoryId: categories.value[0]?.id || null,
    price: 0,
    stock: 100,
    image: '',
    description: '',
    status: true,
    dishes: [{ dishId: null, copies: 1 }]
  })
  dialog.editing = false
  dialog.visible = true
}

async function openEdit(row) {
  try {
    const detail = await getSetmealAdmin(row.id)
    Object.assign(form, {
      id: detail.id,
      name: detail.name,
      categoryId: row.categoryId,
      price: Number(detail.price),
      stock: detail.stock,
      image: detail.image || '',
      description: detail.description || '',
      status: row.status === 1,
      dishes: detail.dishes.map((item) => ({ dishId: item.dishId, copies: item.copies }))
    })
    dialog.editing = true
    dialog.visible = true
  } catch {
    /* reported by the request layer */
  }
}

async function save() {
  if (!form.name.trim() || !form.categoryId) {
    toast.warning('A combo needs a name and a category')
    return
  }
  const chosen = form.dishes.filter((item) => item.dishId)
  if (!chosen.length) {
    toast.warning('Add at least one dish to the combo')
    return
  }
  dialog.saving = true
  try {
    const payload = {
      name: form.name.trim(),
      categoryId: form.categoryId,
      price: form.price,
      stock: form.stock,
      image: form.image,
      description: form.description,
      status: form.status ? 1 : 0,
      dishes: chosen
    }
    if (dialog.editing) await updateSetmeal(form.id, payload)
    else await createSetmeal(payload)
    dialog.visible = false
    toast.success('Combo saved')
    await load()
  } catch {
    /* reported by the request layer */
  } finally {
    dialog.saving = false
  }
}

async function toggleStatus(row, enabled) {
  try {
    await updateSetmealStatus(row.id, enabled ? 1 : 0)
    row.status = enabled ? 1 : 0
    toast.success(enabled ? 'Combo is on sale' : 'Combo is off sale')
  } catch {
    await load()
  }
}

async function remove(row) {
  const confirmed = await confirmDialog({
    title: `Delete “${row.name}”?`,
    message: 'Combos referenced by orders cannot be deleted.',
    confirmText: 'Delete',
    cancelText: 'Keep',
    danger: true
  })
  if (!confirmed) return
  try {
    await deleteSetmeal(row.id)
    toast.success('Combo deleted')
    await load()
  } catch {
    /* reported by the request layer */
  }
}
</script>

<style scoped>
.compose {
  border-top: 1px solid var(--line);
  padding-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.compose__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
}

.compose__row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 88px auto;
  gap: 8px;
  align-items: center;
}

.compose__copies {
  text-align: center;
}

.low {
  color: var(--lacquer);
}
</style>
