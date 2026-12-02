<template>
  <div>
    <div class="section-title">
      <div>
        <div class="eyebrow">Menu</div>
        <h2>Setmeals</h2>
      </div>
      <el-button type="primary" @click="openCreate">New setmeal</el-button>
    </div>

    <div class="admin-toolbar">
      <el-input
        v-model="keyword"
        placeholder="Search by name prefix"
        clearable
        style="width: 240px"
        @keyup.enter="load"
      />
      <el-select v-model="categoryId" placeholder="All categories" clearable style="width: 190px">
        <el-option
          v-for="category in categories"
          :key="category.id"
          :label="category.name"
          :value="category.id"
        />
      </el-select>
      <el-button @click="load">Search</el-button>
      <el-button text @click="resetFilters">Reset</el-button>
      <span class="spacer"></span>
      <el-button text :loading="loading" @click="load">Refresh</el-button>
    </div>

    <PageSkeleton v-if="loading" variant="table" :count="6" />

    <div v-else class="table-card">
      <el-table :data="setmeals" row-key="id" style="width: 100%">
        <template #empty>
          <EmptyState
            title="No combos found"
            description="Adjust the filters or create a new combo."
          >
            <template #actions>
              <el-button type="primary" @click="openCreate">New combo</el-button>
            </template>
          </EmptyState>
        </template>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="Setmeal" min-width="180" />
        <el-table-column label="Category" width="160">
          <template #default="{ row }">{{ categoryName(row.categoryId) }}</template>
        </el-table-column>
        <el-table-column label="Price" width="100">
          <template #default="{ row }"><span class="price">{{ money(row.price) }}</span></template>
        </el-table-column>
        <el-table-column prop="stock" label="Stock" width="90" />
        <el-table-column label="Status" width="110">
          <template #default="{ row }">
            <el-switch :model-value="row.status === 1" @change="(value) => toggleStatus(row, value)" />
          </template>
        </el-table-column>
        <el-table-column label="Actions" width="150" fixed="right">
          <template #default="{ row }">
            <el-button text size="small" @click="openEdit(row)">Edit</el-button>
            <el-button text type="danger" size="small" @click="remove(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog.visible" :title="dialog.editing ? 'Edit setmeal' : 'New setmeal'" width="min(760px, 94vw)">
      <el-form label-position="top">
        <div class="form-grid">
          <el-form-item label="Name">
            <el-input v-model="form.name" maxlength="64" />
          </el-form-item>
          <el-form-item label="Category">
            <el-select v-model="form.categoryId" style="width: 100%">
              <el-option
                v-for="category in categories"
                :key="category.id"
                :label="category.name"
                :value="category.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="Price">
            <el-input-number v-model="form.price" :min="0" :precision="2" :step="1" style="width: 100%" />
          </el-form-item>
          <el-form-item label="Stock">
            <el-input-number v-model="form.stock" :min="0" :max="999999" style="width: 100%" />
          </el-form-item>
          <el-form-item label="On sale">
            <el-switch v-model="form.status" />
          </el-form-item>
        </div>
        <el-form-item label="Image filename / URL">
          <el-input v-model="form.image" maxlength="255" />
        </el-form-item>
        <el-form-item label="Description">
          <el-input v-model="form.description" type="textarea" :rows="2" maxlength="255" show-word-limit />
        </el-form-item>

        <div class="panel-title" style="margin-top: 8px">Composition</div>
        <div
          v-for="(item, index) in form.dishes"
          :key="index"
          class="row"
          style="margin-bottom: 8px"
        >
          <el-select v-model="item.dishId" filterable placeholder="Choose a dish" style="flex: 1">
            <el-option
              v-for="dish in dishes"
              :key="dish.id"
              :label="`${dish.name} · ${money(dish.price)}`"
              :value="dish.id"
            />
          </el-select>
          <el-input-number v-model="item.copies" :min="1" :max="99" />
          <el-button text type="danger" @click="form.dishes.splice(index, 1)">Remove</el-button>
        </div>
        <el-button text @click="addDishRow">+ Add dish</el-button>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">Cancel</el-button>
        <el-button type="primary" :loading="dialog.saving" @click="save">Save</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import EmptyState from '@/components/EmptyState.vue'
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
import { money } from '@/utils/format'

const setmeals = ref([])
const categories = ref([])
const dishes = ref([])
const loading = ref(true)
const keyword = ref('')
const categoryId = ref(null)
const dialog = reactive({ visible: false, editing: false, saving: false })
const form = reactive({
  id: null, name: '', categoryId: null, price: 0, stock: 100,
  image: '', description: '', status: true, dishes: []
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
    id: null, name: '', categoryId: categories.value[0]?.id || null, price: 0,
    stock: 100, image: '', description: '', status: true,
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
    // Interceptor shows the message.
  }
}

async function save() {
  if (!form.name.trim() || !form.categoryId) {
    ElMessage.warning('Name and category are required')
    return
  }
  const dishesPayload = form.dishes.filter((item) => item.dishId)
  if (dishesPayload.length === 0) {
    ElMessage.warning('Add at least one dish to the setmeal')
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
      dishes: dishesPayload
    }
    if (dialog.editing) {
      await updateSetmeal(form.id, payload)
    } else {
      await createSetmeal(payload)
    }
    dialog.visible = false
    ElMessage.success('Setmeal saved')
    await load()
  } catch {
    // Interceptor shows the message.
  } finally {
    dialog.saving = false
  }
}

async function toggleStatus(row, enabled) {
  try {
    await updateSetmealStatus(row.id, enabled ? 1 : 0)
    ElMessage.success(enabled ? 'Setmeal is on sale' : 'Setmeal is off sale')
  } catch {
    // Interceptor shows the message.
  } finally {
    await load()
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(
      `Delete "${row.name}"? Setmeals referenced by orders cannot be deleted.`,
      'Delete setmeal',
      { confirmButtonText: 'Delete', cancelButtonText: 'Keep', type: 'warning' }
    )
    await deleteSetmeal(row.id)
    ElMessage.success('Setmeal deleted')
    await load()
  } catch {
    // Cancelled or failed.
  }
}
</script>
