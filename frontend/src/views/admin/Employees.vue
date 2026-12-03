<template>
  <div>
    <div class="console-head">
      <div>
        <h1>Employees</h1>
        <p class="console-head__sub">Who can open the console, and who is still on the roster.</p>
      </div>
      <div class="console-head__actions">
        <button type="button" class="btn btn--primary btn--small" @click="openCreate">
          New employee
        </button>
      </div>
    </div>

    <div class="toolbar">
      <input
        v-model="keyword"
        class="input"
        placeholder="Name, username or phone"
        aria-label="Search employees"
        @keyup.enter="load"
      />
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
            <th>Name</th>
            <th style="width: 150px">Username</th>
            <th style="width: 150px">Phone</th>
            <th style="width: 70px">Sex</th>
            <th style="width: 110px">Active</th>
            <th style="width: 150px">Created</th>
            <th style="width: 130px; text-align: right">Actions</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in employees" :key="row.id">
            <td class="mono muted">{{ row.id }}</td>
            <td><strong>{{ row.name }}</strong></td>
            <td class="mono">{{ row.username }}</td>
            <td class="mono">{{ row.phone }}</td>
            <td class="muted">{{ row.sex === 2 ? 'F' : 'M' }}</td>
            <td>
              <AppSwitch
                :model-value="row.status === 1"
                :label="`${row.name} active`"
                @update:model-value="(value) => toggleStatus(row, value)"
              />
            </td>
            <td class="micro muted">{{ formatTime(row.createTime) }}</td>
            <td>
              <div class="row-actions">
                <button type="button" @click="openEdit(row)">Edit</button>
                <button type="button" class="is-danger" @click="remove(row)">Delete</button>
              </div>
            </td>
          </tr>
          <tr v-if="!employees.length">
            <td colspan="8"><p class="console-empty">No employees match that search.</p></td>
          </tr>
        </tbody>
      </table>
    </div>

    <AppModal
      v-model="dialog.visible"
      :title="dialog.editing ? 'Edit employee' : 'New employee'"
      wide
    >
      <form class="form-stack" @submit.prevent="save">
        <div class="form-grid">
          <label class="field">
            <span class="field-label">Name</span>
            <input v-model="form.name" class="input" maxlength="32" />
          </label>
          <label class="field">
            <span class="field-label">Username</span>
            <input v-model="form.username" class="input" maxlength="32" autocomplete="off" />
          </label>
          <label class="field">
            <span class="field-label">
              {{ dialog.editing ? 'New password (optional)' : 'Password' }}
            </span>
            <input
              v-model="form.password"
              class="input"
              type="password"
              maxlength="64"
              autocomplete="new-password"
            />
            <span class="field-error" style="color: var(--muted)">At least 8 characters.</span>
          </label>
          <label class="field">
            <span class="field-label">Phone</span>
            <input v-model="form.phone" class="input" maxlength="16" inputmode="numeric" />
          </label>
          <label class="field">
            <span class="field-label">Sex</span>
            <select v-model.number="form.sex" class="select">
              <option :value="1">Male</option>
              <option :value="2">Female</option>
            </select>
          </label>
          <label class="field">
            <span class="field-label">ID number</span>
            <input v-model="form.idNumber" class="input" maxlength="18" />
          </label>
        </div>
        <div class="checkline">
          <AppSwitch v-model="form.status" />
          Account is active
        </div>
      </form>

      <template #footer>
        <button type="button" class="btn btn--quiet" @click="dialog.visible = false">Cancel</button>
        <button type="button" class="btn btn--primary" :disabled="dialog.saving" @click="save">
          {{ dialog.saving ? 'Saving…' : 'Save employee' }}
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
import { createEmployee, deleteEmployee, getEmployees, updateEmployee } from '@/api/admin'
import { confirmDialog } from '@/utils/dialog'
import { formatTime } from '@/utils/format'
import { toast } from '@/utils/toast'

const employees = ref([])
const loading = ref(true)
const keyword = ref('')
const dialog = reactive({ visible: false, editing: false, saving: false })
const form = reactive({
  id: null,
  name: '',
  username: '',
  password: '',
  phone: '',
  sex: 1,
  idNumber: '',
  status: true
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
    id: null,
    name: '',
    username: '',
    password: '',
    phone: '',
    sex: 1,
    idNumber: '',
    status: true
  })
  dialog.editing = false
  dialog.visible = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id,
    name: row.name,
    username: row.username,
    password: '',
    phone: row.phone,
    sex: row.sex,
    idNumber: row.idNumber,
    status: row.status === 1
  })
  dialog.editing = true
  dialog.visible = true
}

async function save() {
  if (!form.name.trim() || !form.username.trim() || !form.phone.trim() || !form.idNumber.trim()) {
    toast.warning('Name, username, phone and ID number are required')
    return
  }
  if (!dialog.editing && !form.password) {
    toast.warning('Set a password for the new employee')
    return
  }
  if (form.password && form.password.length < 8) {
    toast.warning('Use at least 8 characters for the password')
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
    if (dialog.editing) await updateEmployee(form.id, payload)
    else await createEmployee(payload)
    dialog.visible = false
    toast.success('Employee saved')
    await load()
  } catch {
    /* reported by the request layer */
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
    row.status = enabled ? 1 : 0
    toast.success(enabled ? 'Employee enabled' : 'Employee disabled')
  } catch {
    await load()
  }
}

async function remove(row) {
  const confirmed = await confirmDialog({
    title: `Delete ${row.name}?`,
    message: 'Their sign-in stops working immediately. Existing orders keep their history.',
    confirmText: 'Delete',
    cancelText: 'Keep',
    danger: true
  })
  if (!confirmed) return
  try {
    await deleteEmployee(row.id)
    toast.success('Employee deleted')
    await load()
  } catch {
    /* reported by the request layer */
  }
}
</script>
