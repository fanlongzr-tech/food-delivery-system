<template>
  <div>
    <div class="console-head">
      <div>
        <h1>Dishes</h1>
        <p class="console-head__sub">Every plate, its price, its stock and whether it is on tonight.</p>
      </div>
      <div class="console-head__actions">
        <button type="button" class="btn btn--primary btn--small" @click="openCreate">New dish</button>
      </div>
    </div>

    <div class="toolbar">
      <input
        v-model="keyword"
        class="input"
        placeholder="Search by name prefix"
        aria-label="Search dishes"
        @input="runSearch"
        @keyup.enter="searchNow"
      />
      <select v-model="categoryId" class="select" aria-label="Filter by category" @change="load">
        <option :value="null">All categories</option>
        <option v-for="category in categories" :key="category.id" :value="category.id">
          {{ category.name }}
        </option>
      </select>
      <button type="button" class="btn btn--quiet btn--small" @click="searchNow">Search</button>
      <button type="button" class="btn btn--text" @click="resetFilters">Reset</button>
      <span class="spacer"></span>
      <button type="button" class="btn btn--quiet btn--small" :disabled="loading" @click="load">
        Refresh
      </button>
    </div>

    <PageSkeleton v-if="loading" variant="table" :count="6" />

    <div v-else class="table-wrap">
      <table class="data">
        <thead>
          <tr>
            <th style="width: 64px">ID</th>
            <th>Dish</th>
            <th style="width: 170px">Category</th>
            <th class="num" style="width: 100px">Price</th>
            <th class="num" style="width: 90px">Stock</th>
            <th class="num" style="width: 80px">Sort</th>
            <th style="width: 110px">On sale</th>
            <th style="width: 130px; text-align: right">Actions</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in dishes" :key="row.id">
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
            <td class="num muted">{{ row.sort }}</td>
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
          <tr v-if="!dishes.length">
            <td colspan="8">
              <p class="console-empty">No dishes match. Reset the filters or create a new dish.</p>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <AppModal v-model="dialog.visible" :title="dialog.editing ? 'Edit dish' : 'New dish'" wide>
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
          <label class="field">
            <span class="field-label">Sort order</span>
            <input v-model.number="form.sort" class="input" type="number" min="0" max="9999" />
          </label>
          <div class="field">
            <span class="field-label">On sale</span>
            <AppSwitch v-model="form.status" />
          </div>
        </div>

        <label class="field">
          <span class="field-label">Image filename / URL</span>
          <input v-model="form.image" class="input" maxlength="255" placeholder="Optional" />
        </label>

        <label class="field">
          <span class="field-label">Description</span>
          <textarea v-model="form.description" class="textarea" maxlength="255" rows="2"></textarea>
        </label>
      </form>

      <template #footer>
        <button type="button" class="btn btn--quiet" @click="dialog.visible = false">Cancel</button>
        <button type="button" class="btn btn--primary" :disabled="dialog.saving" @click="save">
          {{ dialog.saving ? 'Saving…' : 'Save dish' }}
        </button>
      </template>
    </AppModal>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import AppModal from '@/components/AppModal.vue'
import AppSwitch from '@/components/AppSwitch.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import {
  createDish,
  deleteDish,
  getCategories,
  getDishes,
  getDishSetmeals,
  updateDish,
  updateDishStatus
} from '@/api/admin'
import { useDebounce } from '@/composables/useDebounce'
import { confirmDialog } from '@/utils/dialog'
import { money } from '@/utils/format'
import { toast } from '@/utils/toast'

const dishes = ref([])
const categories = ref([])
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
  sort: 0,
  image: '',
  description: '',
  status: true
})

const categoryMap = computed(() => new Map(categories.value.map((item) => [item.id, item.name])))
const runSearch = useDebounce(load, 320)

watch(categoryId, () => load())

onMounted(async () => {
  await Promise.all([loadCategories(), load()])
})

function searchNow() {
  runSearch.cancel()
  load()
}

async function loadCategories() {
  try {
    categories.value = await getCategories(1)
  } catch {
    categories.value = []
  }
}

async function load() {
  loading.value = true
  try {
    dishes.value = await getDishes({
      keyword: keyword.value || undefined,
      categoryId: categoryId.value || undefined
    })
  } catch {
    dishes.value = []
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  runSearch.cancel()
  const hadCategory = categoryId.value !== null
  keyword.value = ''
  categoryId.value = null
  if (!hadCategory) load()
}

function categoryName(id) {
  return categoryMap.value.get(id) || `#${id}`
}

function openCreate() {
  Object.assign(form, {
    id: null,
    name: '',
    categoryId: categories.value[0]?.id || null,
    price: 0,
    stock: 100,
    sort: 0,
    image: '',
    description: '',
    status: true
  })
  dialog.editing = false
  dialog.visible = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id,
    name: row.name,
    categoryId: row.categoryId,
    price: Number(row.price),
    stock: row.stock,
    sort: row.sort,
    image: row.image || '',
    description: row.description || '',
    status: row.status === 1
  })
  dialog.editing = true
  dialog.visible = true
}

async function save() {
  if (!form.name.trim() || !form.categoryId) {
    toast.warning('A dish needs a name and a category')
    return
  }
  dialog.saving = true
  try {
    const payload = {
      name: form.name.trim(),
      categoryId: form.categoryId,
      price: form.price,
      stock: form.stock,
      sort: form.sort,
      image: form.image,
      description: form.description,
      status: form.status ? 1 : 0
    }
    if (dialog.editing) await updateDish(form.id, payload)
    else await createDish(payload)
    dialog.visible = false
    toast.success('Dish saved')
    await load()
  } catch {
    /* reported by the request layer */
  } finally {
    dialog.saving = false
  }
}

async function toggleStatus(row, enabled) {
  const next = enabled ? 1 : 0
  if (next === row.status) return
  if (next === 0) {
    try {
      const references = await getDishSetmeals(row.id)
      if (references.length > 0) {
        const confirmed = await confirmDialog({
          title: 'This dish is inside a combo',
          message: `${references.map((item) => item.name).join(', ')} still uses it. Take it off sale anyway?`,
          confirmText: 'Take off sale',
          cancelText: 'Keep on sale',
          danger: true
        })
        if (!confirmed) return
      }
    } catch {
      return
    }
  }
  const previous = row.status
  row.status = next
  try {
    await updateDishStatus(row.id, next)
    toast.success(next === 1 ? 'Dish is on sale' : 'Dish is off sale')
  } catch {
    row.status = previous
  }
}

async function remove(row) {
  const confirmed = await confirmDialog({
    title: `Delete “${row.name}”?`,
    message: 'Dishes referenced by orders or combos cannot be deleted.',
    confirmText: 'Delete',
    cancelText: 'Keep',
    danger: true
  })
  if (!confirmed) return
  try {
    await deleteDish(row.id)
    toast.success('Dish deleted')
    await load()
  } catch {
    /* reported by the request layer */
  }
}
</script>

<style scoped>
.low {
  color: var(--lacquer);
}
</style>
