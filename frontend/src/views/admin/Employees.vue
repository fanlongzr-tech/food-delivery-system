<template>
  <div>
    <div class="section-title">
      <div>
        <div class="eyebrow">Team</div>
        <h2>Employees</h2>
      </div>
      <el-button type="primary" @click="openCreate">New employee</el-button>
    </div>

    <div class="admin-toolbar">
      <el-input
        v-model="keyword"
        placeholder="Search name / username / phone"
        clearable
        style="width: 260px"
        @keyup.enter="load"
      />
      <el-button @click="load">Search</el-button>
      <el-button text @click="resetFilters">Reset</el-button>
      <span class="spacer"></span>
      <el-button text :loading="loading" @click="load">Refresh</el-button>
    </div>

    <PageSkeleton v-if="loading" variant="table" :count="5" />

    <div v-else class="table-card">
      <el-table :data="employees" row-key="id" style="width: 100%">
        <template #empty>
          <EmptyState
            title="No employees found"
            description="Try another keyword or add a new employee."
          >
            <template #actions>
              <el-button type="primary" @click="openCreate">New employee</el-button>
            </template>
          </EmptyState>
        </template>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="Name" min-width="140" />
        <el-table-column prop="username" label="Username" width="130" />
        <el-table-column prop="phone" label="Phone" width="130" />
        <el-table-column label="Sex" width="80">
          <template #default="{ row }">{{ row.sex === 2 ? 'F' : 'M' }}</template>
        </el-table-column>
        <el-table-column label="Status" width="110">
          <template #default="{ row }">
            <el-switch :model-value="row.status === 1" @change="(value) => toggleStatus(row, value)" />
          </template>
        </el-table-column>
        <el-table-column label="Created" width="150">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="Actions" width="150" fixed="right">
          <template #default="{ row }">
            <el-button text size="small" @click="openEdit(row)">Edit</el-button>
            <el-button text type="danger" size="small" @click="remove(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog.visible" :title="dialog.editing ? 'Edit employee' : 'New employee'" width="min(560px, 94vw)">
      <el-form label-position="top">
        <div class="form-grid">
          <el-form-item label="Name">
            <el-input v-model="form.name" maxlength="32" />
          </el-form-item>
          <el-form-item label="Username">
            <el-input v-model="form.username" maxlength="32" />
          </el-form-item>
          <el-form-item :label="dialog.editing ? 'New password (optional)' : 'Password'">
            <el-input v-model="form.password" type="password" show-password maxlength="64" />
          </el-form-item>
          <el-form-item label="Phone">
            <el-input v-model="form.phone" maxlength="16" inputmode="numeric" />
          </el-form-item>
          <el-form-item label="Sex">
            <el-select v-model="form.sex" style="width: 100%">
              <el-option label="Male" :value="1" />
              <el-option label="Female" :value="2" />
            </el-select>
          </el-form-item>
          <el-form-item label="ID number">
            <el-input v-model="form.idNumber" maxlength="18" />
          </el-form-item>
          <el-form-item label="Active">
            <el-switch v-model="form.status" />
          </el-form-item>
        </div>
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
  createEmployee,
  deleteEmployee,
  getEmployees,
  updateEmployee
} from '@/api/admin'
import { formatTime } from '@/utils/format'

const employees = ref([])
const loading = ref(true)
const keyword = ref('')
const dialog = reactive({ visible: false, editing: false, saving: false })
const form = reactive({
  id: null, name: '', username: '', password: '', phone: '',
  sex: 1, idNumber: '', status: true
})

onMounted(load)

async function load() {
  loading.value = true
  try {
    employees.value = await getEmployees(keyword.value || undefined)
  } catch {
    employees.value = []
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  keyword.value = ''
  load()
}

function openCreate() {
  Object.assign(form, {
    id: null, name: '', username: '', password: '', phone: '',
    sex: 1, idNumber: '', status: true
  })
  dialog.editing = false
  dialog.visible = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id, name: row.name, username: row.username, password: '', phone: row.phone,
    sex: row.sex, idNumber: row.idNumber, status: row.status === 1
  })
  dialog.editing = true
  dialog.visible = true
}

async function save() {
  if (!form.name.trim() || !form.username.trim() || !form.phone.trim() || !form.idNumber.trim()) {
    ElMessage.warning('Name, username, phone and ID number are required')
    return
  }
  if (!dialog.editing && !form.password) {
    ElMessage.warning('Password is required for a new employee')
    return
  }
  dialog.saving = true
  try {
    const payload = {
      name: form.name.trim(),
      username: form.username.trim(),
      password: form.password || null,
      phone: form.phone.trim(),
      sex: form.sex,
      idNumber: form.idNumber.trim(),
      status: form.status ? 1 : 0
    }
    if (dialog.editing) {
      await updateEmployee(form.id, payload)
    } else {
      await createEmployee(payload)
    }
    dialog.visible = false
    ElMessage.success('Employee saved')
    await load()
  } catch {
    // Interceptor shows the message.
  } finally {
    dialog.saving = false
  }
}

async function toggleStatus(row, enabled) {
  try {
    await updateEmployee(row.id, {
      name: row.name,
      username: row.username,
      password: null,
      phone: row.phone,
      sex: row.sex,
      idNumber: row.idNumber,
      status: enabled ? 1 : 0
    })
    ElMessage.success(enabled ? 'Employee enabled' : 'Employee disabled')
  } catch {
    // Interceptor shows the message.
  } finally {
    await load()
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`Delete employee "${row.name}"?`, 'Delete employee', {
      confirmButtonText: 'Delete', cancelButtonText: 'Keep', type: 'warning'
    })
    await deleteEmployee(row.id)
    ElMessage.success('Employee deleted')
    await load()
  } catch {
    // Cancelled or failed.
  }
}
</script>
