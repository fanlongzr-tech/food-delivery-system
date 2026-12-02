<template>
  <div class="page page-narrow">
    <div class="section-title">
      <div>
        <div class="eyebrow">Delivery</div>
        <h2>Address book</h2>
      </div>
      <el-button type="primary" @click="openCreate">Add address</el-button>
    </div>

    <PageSkeleton v-if="loading" variant="list" :count="3" />

    <template v-else>
      <div v-if="addresses.length" class="stack">
        <article
          v-for="address in addresses"
          :key="address.id"
          class="panel"
          style="display: flex; gap: 12px; align-items: flex-start"
        >
          <div style="flex: 1; min-width: 0">
            <div class="row" style="flex-wrap: wrap">
              <strong>{{ address.consignee }}</strong>
              <span class="muted" style="font-size: 13px">{{ address.phone }}</span>
              <el-tag v-if="address.isDefault === 1" size="small" round>Default</el-tag>
              <el-tag v-if="address.label" size="small" type="info" round>{{ address.label }}</el-tag>
            </div>
            <div class="muted" style="font-size: 13px; margin-top: 5px; line-height: 1.5">
              {{ addressLine(address) }}
            </div>
          </div>
          <div class="row" style="gap: 4px; flex-wrap: wrap; justify-content: flex-end">
            <el-button
              v-if="address.isDefault !== 1"
              text
              size="small"
              @click="makeDefault(address)"
            >
              Set default
            </el-button>
            <el-button text size="small" @click="openEdit(address)">Edit</el-button>
            <el-button text type="danger" size="small" @click="remove(address)">Delete</el-button>
          </div>
        </article>
      </div>

      <EmptyState
        v-else
        class="surface"
        title="No delivery addresses"
        description="Add one so checkout can pre-select a default delivery destination."
      >
        <template #actions>
          <el-button type="primary" @click="openCreate">Add address</el-button>
        </template>
      </EmptyState>
    </template>

    <el-dialog
      v-model="dialog.visible"
      :title="dialog.editingId ? 'Edit address' : 'Add address'"
      width="min(560px, 94vw)"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="form-grid">
          <el-form-item label="Recipient" prop="consignee">
            <el-input v-model="form.consignee" maxlength="50" />
          </el-form-item>
          <el-form-item label="Phone" prop="phone">
            <el-input v-model="form.phone" maxlength="16" inputmode="numeric" />
          </el-form-item>
          <el-form-item label="Salutation">
            <el-select v-model="form.sex" style="width: 100%">
              <el-option label="Mr" :value="1" />
              <el-option label="Ms" :value="2" />
            </el-select>
          </el-form-item>
          <el-form-item label="Label">
            <el-input v-model="form.label" maxlength="32" placeholder="Home, Office, Dorm" />
          </el-form-item>
        </div>

        <div class="form-grid three">
          <el-form-item label="Province">
            <el-input v-model="form.provinceName" maxlength="32" />
          </el-form-item>
          <el-form-item label="City">
            <el-input v-model="form.cityName" maxlength="32" />
          </el-form-item>
          <el-form-item label="District">
            <el-input v-model="form.districtName" maxlength="32" />
          </el-form-item>
        </div>

        <el-form-item label="Street / building / unit" prop="detail">
          <el-input v-model="form.detail" maxlength="200" type="textarea" :rows="2" />
        </el-form-item>

        <el-form-item label="Default address">
          <el-switch v-model="form.isDefault" />
          <span class="muted" style="margin-left: 10px; font-size: 12px">
            Only one address can be the default
          </span>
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
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import EmptyState from '@/components/EmptyState.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import {
  createAddress,
  deleteAddress,
  getAddresses,
  setDefaultAddress,
  updateAddress
} from '@/api/user'

const addresses = ref([])
const loading = ref(true)
const formRef = ref(null)
const dialog = reactive({ visible: false, editingId: null, saving: false })

const emptyForm = () => ({
  consignee: '',
  phone: '',
  sex: 1,
  provinceName: '',
  cityName: '',
  districtName: '',
  detail: '',
  label: '',
  isDefault: false
})

const form = reactive(emptyForm())

const rules = {
  consignee: [{ required: true, message: 'Recipient is required', trigger: 'blur' }],
  phone: [{ required: true, message: 'Phone is required', trigger: 'blur' }],
  detail: [{ required: true, message: 'Street address is required', trigger: 'blur' }]
}

onMounted(load)

async function load() {
  loading.value = true
  try {
    addresses.value = await getAddresses()
  } catch {
    addresses.value = []
  } finally {
    loading.value = false
  }
}

function addressLine(address) {
  return [address.provinceName, address.cityName, address.districtName, address.detail]
    .filter(Boolean)
    .join(' ')
}

function openCreate() {
  Object.assign(form, emptyForm())
  dialog.editingId = null
  dialog.visible = true
  nextTick(() => formRef.value?.clearValidate())
}

function openEdit(address) {
  Object.assign(form, {
    consignee: address.consignee,
    phone: address.phone,
    sex: address.sex || 1,
    provinceName: address.provinceName || '',
    cityName: address.cityName || '',
    districtName: address.districtName || '',
    detail: address.detail,
    label: address.label || '',
    isDefault: address.isDefault === 1
  })
  dialog.editingId = address.id
  dialog.visible = true
  nextTick(() => formRef.value?.clearValidate())
}

async function save() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  dialog.saving = true
  try {
    const payload = {
      ...form,
      provinceCode: null,
      cityCode: null,
      districtCode: null,
      isDefault: form.isDefault ? 1 : 0
    }
    addresses.value = dialog.editingId
      ? await updateAddress(dialog.editingId, payload)
      : await createAddress(payload)
    dialog.visible = false
    ElMessage.success('Address saved')
  } catch {
    // Interceptor shows the message.
  } finally {
    dialog.saving = false
  }
}

async function makeDefault(address) {
  try {
    addresses.value = await setDefaultAddress(address.id)
    ElMessage.success('Default address updated')
  } catch {
    // Interceptor shows the message.
  }
}

async function remove(address) {
  try {
    await ElMessageBox.confirm('Delete this delivery address?', 'Delete address', {
      confirmButtonText: 'Delete',
      cancelButtonText: 'Keep',
      type: 'warning'
    })
    addresses.value = await deleteAddress(address.id)
    ElMessage.success('Address deleted')
  } catch {
    // Cancelled or failed; the interceptor shows request errors.
  }
}
</script>

<style scoped>
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 12px;
}

.form-grid.three {
  grid-template-columns: 1fr 1fr 1fr;
}

@media (max-width: 640px) {
  .form-grid,
  .form-grid.three {
    grid-template-columns: 1fr;
  }
}
</style>
