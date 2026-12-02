<template>
  <div>
    <div class="section-title">
      <div>
        <div class="eyebrow">Menu</div>
        <h2>Dishes</h2>
      </div>
      <el-button type="primary" @click="openCreate">New dish</el-button>
    </div>

    <div class="admin-toolbar">
      <el-input
        v-model="keyword"
        placeholder="Search by name prefix (Q3)"
        clearable
        style="width: 240px"
        @input="runSearch"
        @keyup.enter="searchNow"
      />
      <el-select v-model="categoryId" placeholder="All categories" clearable style="width: 190px">
        <el-option
          v-for="category in categories"
          :key="category.id"
          :label="category.name"
          :value="category.id"
        />
      </el-select>
      <el-button @click="searchNow">Search</el-button>
      <el-button text @click="resetFilters">Reset</el-button>
      <span class="spacer"></span>
      <el-button text :loading="loading" @click="load">Refresh</el-button>
    </div>

    <PageSkeleton v-if="loading" variant="table" :count="6" />

    <div v-else-if="isMobile" class="stack">
      <article v-for="dish in dishes" :key="dish.id" class="admin-item-card">
        <div class="admin-item-head">
          <strong>{{ dish.name }}</strong>
          <el-tag size="small" :type="dish.status === 1 ? 'success' : 'info'">
            {{ dish.status === 1 ? 'On sale' : 'Off sale' }}
          </el-tag>
        </div>
        <div class="admin-item-meta">
          <span>{{ categoryName(dish.categoryId) }}</span>
          <span>Stock {{ dish.stock }}</span>
          <span class="price">{{ money(dish.price) }}</span>
        </div>
        <div class="admin-item-actions">
          <el-switch
            :model-value="dish.status === 1"
            @change="(value) => toggleStatus(dish, value)"
          />
          <el-button text size="small" @click="openEdit(dish)">Edit</el-button>
          <el-button text type="danger" size="small" @click="remove(dish)">Delete</el-button>
        </div>
      </article>
      <EmptyState
        v-if="!dishes.length"
        class="surface"
        title="No dishes found"
        description="Adjust the search filters or create a new dish."
      >
        <template #actions>
          <el-button type="primary" @click="openCreate">New dish</el-button>
        </template>
      </EmptyState>
    </div>

    <div v-else class="table-card">
      <el-table :data="dishes" row-key="id" style="width: 100%">
        <template #empty>
          <EmptyState
            title="No dishes found"
            description="Adjust the search filters or create a new dish."
          >
            <template #actions>
              <el-button type="primary" @click="openCreate">New dish</el-button>
            </template>
          </EmptyState>
        </template>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="Dish" min-width="170" />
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
        <el-table-column prop="sort" label="Sort" width="80" />
        <el-table-column label="Actions" width="150" fixed="right">
          <template #default="{ row }">
            <el-button text size="small" @click="openEdit(row)">Edit</el-button>
            <el-button text type="danger" size="small" @click="remove(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog.visible" :title="dialog.editing ? 'Edit dish' : 'New dish'" width="min(600px, 94vw)">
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
          <el-form-item label="Sort order">
            <el-input-number v-model="form.sort" :min="0" :max="9999" style="width: 100%" />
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
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">Cancel</el-button>
        <el-button type="primary" :loading="dialog.saving" @click="save">Save</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import EmptyState from '@/components/EmptyState.vue'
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
import { useViewport } from '@/composables/useViewport'
import { money } from '@/utils/format'

const { isMobile } = useViewport()
const dishes = ref([])
const categories = ref([])
const loading = ref(true)
const keyword = ref('')
const categoryId = ref(null)
const dialog = reactive({ visible: false, editing: false, saving: false })
const form = reactive({
  id: null, name: '', categoryId: null, price: 0, stock: 100, sort: 0,
  image: '', description: '', status: true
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
    id: null, name: '', categoryId: categories.value[0]?.id || null, price: 0,
    stock: 100, sort: 0, image: '', description: '', status: true
  })
  dialog.editing = false
  dialog.visible = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id, name: row.name, categoryId: row.categoryId, price: Number(row.price),
    stock: row.stock, sort: row.sort, image: row.image || '',
    description: row.description || '', status: row.status === 1
  })
  dialog.editing = true
  dialog.visible = true
}

async function save() {
  if (!form.name.trim() || !form.categoryId) {
    ElMessage.warning('Name and category are required')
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
    if (dialog.editing) {
      await updateDish(form.id, payload)
    } else {
      await createDish(payload)
    }
    dialog.visible = false
    ElMessage.success('Dish saved')
    await load()
  } catch {
    // Interceptor shows the message.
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
        await ElMessageBox.confirm(
          `This dish is used by: ${references.map((item) => item.name).join(', ')}. Take it off sale anyway?`,
          'Q6 · setmeal references',
          { confirmButtonText: 'Take off sale', cancelButtonText: 'Keep on sale', type: 'warning' }
        )
      }
    } catch {
      return
    }
  }
  // Optimistic: flip the switch immediately, roll back if the server rejects.
  const previous = row.status
  row.status = next
  try {
    await updateDishStatus(row.id, next)
    ElMessage.success(next === 1 ? 'Dish is on sale' : 'Dish is off sale')
  } catch {
    row.status = previous
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(
      `Delete "${row.name}"? Dishes referenced by orders or setmeals cannot be deleted.`,
      'Delete dish',
      { confirmButtonText: 'Delete', cancelButtonText: 'Keep', type: 'warning' }
    )
    await deleteDish(row.id)
    ElMessage.success('Dish deleted')
    await load()
  } catch {
    // Cancelled or failed.
  }
}
</script>
