<template>
  <div>
    <div class="section-title">
      <div>
        <div class="eyebrow">Menu structure</div>
        <h2>Categories</h2>
      </div>
      <el-button type="primary" @click="openCreate">New category</el-button>
    </div>

    <div class="admin-toolbar">
      <el-select v-model="typeFilter" style="width: 190px" @change="load">
        <el-option label="All categories" value="all" />
        <el-option label="Dish categories" value="1" />
        <el-option label="Setmeal categories" value="2" />
      </el-select>
      <span class="spacer"></span>
      <el-button text :loading="loading" @click="load">Refresh</el-button>
    </div>

    <PageSkeleton v-if="loading" variant="table" :count="5" />

    <div v-else class="table-card">
      <el-table :data="categories" row-key="id" style="width: 100%">
        <template #empty>
          <EmptyState
            title="No categories yet"
            description="Create a category before adding dishes or combos."
          >
            <template #actions>
              <el-button type="primary" @click="openCreate">New category</el-button>
            </template>
          </EmptyState>
        </template>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="Type" width="130">
          <template #default="{ row }">
            <el-tag size="small" :type="row.type === 1 ? 'primary' : 'success'">
              {{ row.type === 1 ? 'Dish' : 'Setmeal' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="Name" min-width="180" />
        <el-table-column prop="sort" label="Sort" width="90" />
        <el-table-column label="Status" width="110">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status === 1"
              @change="(value) => toggleStatus(row, value)"
            />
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

    <el-dialog v-model="dialog.visible" :title="dialog.editing ? 'Edit category' : 'New category'" width="min(460px, 92vw)">
      <el-form label-position="top">
        <el-form-item label="Type">
          <el-select v-model="form.type" style="width: 100%">
            <el-option label="Dish category" :value="1" />
            <el-option label="Setmeal category" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="Name">
          <el-input v-model="form.name" maxlength="32" />
        </el-form-item>
        <el-form-item label="Sort order">
          <el-input-number v-model="form.sort" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="Enabled">
          <el-switch v-model="form.status" />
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
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import EmptyState from '@/components/EmptyState.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import {
  createCategory,
  deleteCategory,
  getCategories,
  updateCategory
} from '@/api/admin'

const categories = ref([])
const loading = ref(true)
const typeFilter = ref('all')
const dialog = reactive({ visible: false, editing: false, saving: false })
const form = reactive({ id: null, type: 1, name: '', sort: 0, status: true })

onMounted(load)

async function load() {
  loading.value = true
  try {
    categories.value = await getCategories(typeFilter.value === 'all' ? undefined : Number(typeFilter.value))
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
    ElMessage.warning('Name is required')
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
    if (dialog.editing) {
      await updateCategory(form.id, payload)
    } else {
      await createCategory(payload)
    }
    dialog.visible = false
    ElMessage.success('Category saved')
    await load()
  } catch {
    // Interceptor shows the message.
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
    ElMessage.success(value ? 'Category enabled' : 'Category disabled')
  } catch {
    // Interceptor shows the message.
  } finally {
    await load()
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`Delete category "${row.name}"?`, 'Delete category', {
      confirmButtonText: 'Delete',
      cancelButtonText: 'Keep',
      type: 'warning'
    })
    await deleteCategory(row.id)
    ElMessage.success('Category deleted')
    await load()
  } catch {
    // Cancelled or failed.
  }
}
</script>
