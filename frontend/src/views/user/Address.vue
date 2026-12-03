<template>
  <div class="page">
    <div class="wrap page--narrow">
      <header class="page-head">
        <div>
          <p class="eyebrow">Delivery</p>
          <h1>Address book</h1>
        </div>
        <div class="page-head__aside">
          <button type="button" class="btn btn--primary btn--small" @click="openCreate">
            Add address
          </button>
        </div>
      </header>

      <PageSkeleton v-if="loading" :count="3" />

      <template v-else>
        <div v-if="addresses.length">
          <article v-for="address in addresses" :key="address.id" class="address-card">
            <div class="address-card__body">
              <div class="address-card__name">
                {{ address.consignee }}
                <span class="muted small">{{ address.phone }}</span>
                <span v-if="address.isDefault === 1" class="tag tag--red">Default</span>
                <span v-if="address.label" class="tag">{{ address.label }}</span>
              </div>
              <p class="address-card__line">{{ addressLine(address) }}</p>
            </div>
            <div class="address-card__actions">
              <button
                v-if="address.isDefault !== 1"
                type="button"
                class="btn btn--text"
                @click="makeDefault(address)"
              >
                Set default
              </button>
              <button type="button" class="btn btn--text" @click="openEdit(address)">Edit</button>
              <button type="button" class="btn btn--text danger-text" @click="remove(address)">
                Delete
              </button>
            </div>
          </article>
        </div>

        <EmptyState
          v-else
          title="No addresses yet"
          description="Checkout preselects the default address, so the next order is two clicks."
        >
          <template #actions>
            <button type="button" class="btn btn--primary" @click="openCreate">Add an address</button>
          </template>
        </EmptyState>
      </template>

      <AppModal
        v-model="dialog.visible"
        :title="dialog.editingId ? 'Edit address' : 'Add an address'"
        wide
      >
        <form class="form-stack" @submit.prevent="save">
          <div class="form-grid">
            <label class="field">
              <span class="field-label">Recipient</span>
              <input v-model="form.consignee" class="input" :class="{ 'input--error': errors.consignee }" maxlength="50" />
              <span v-if="errors.consignee" class="field-error">{{ errors.consignee }}</span>
            </label>

            <label class="field">
              <span class="field-label">Phone</span>
              <input
                v-model="form.phone"
                class="input"
                :class="{ 'input--error': errors.phone }"
                inputmode="numeric"
                maxlength="16"
              />
              <span v-if="errors.phone" class="field-error">{{ errors.phone }}</span>
            </label>

            <label class="field">
              <span class="field-label">Salutation</span>
              <select v-model.number="form.sex" class="select">
                <option :value="1">Mr</option>
                <option :value="2">Ms</option>
              </select>
            </label>

            <label class="field">
              <span class="field-label">Label</span>
              <input v-model="form.label" class="input" maxlength="32" placeholder="Home, office, dorm" />
            </label>
          </div>

          <div class="form-grid form-grid--three">
            <label class="field">
              <span class="field-label">Province</span>
              <input v-model="form.provinceName" class="input" maxlength="32" />
            </label>
            <label class="field">
              <span class="field-label">City</span>
              <input v-model="form.cityName" class="input" maxlength="32" />
            </label>
            <label class="field">
              <span class="field-label">District</span>
              <input v-model="form.districtName" class="input" maxlength="32" />
            </label>
          </div>

          <label class="field">
            <span class="field-label">Street / building / unit</span>
            <textarea
              v-model="form.detail"
              class="textarea"
              :class="{ 'textarea--error': errors.detail }"
              maxlength="200"
              rows="2"
            ></textarea>
            <span v-if="errors.detail" class="field-error">{{ errors.detail }}</span>
          </label>

          <label class="checkline">
            <input v-model="form.isDefault" type="checkbox" />
            Make this the default address
          </label>
        </form>

        <template #footer>
          <button type="button" class="btn btn--quiet" @click="dialog.visible = false">Cancel</button>
          <button type="button" class="btn btn--primary" :disabled="dialog.saving" @click="save">
            {{ dialog.saving ? 'Saving…' : 'Save address' }}
          </button>
        </template>
      </AppModal>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import AppModal from '@/components/AppModal.vue'
import EmptyState from '@/components/EmptyState.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import {
  createAddress,
  deleteAddress,
  getAddresses,
  setDefaultAddress,
  updateAddress
} from '@/api/user'
import { confirmDialog } from '@/utils/dialog'
import { toast } from '@/utils/toast'

const addresses = ref([])
const loading = ref(true)
const dialog = reactive({ visible: false, editingId: null, saving: false })
const errors = reactive({ consignee: '', phone: '', detail: '' })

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

function clearErrors() {
  errors.consignee = ''
  errors.phone = ''
  errors.detail = ''
}

function openCreate() {
  Object.assign(form, emptyForm())
  dialog.editingId = null
  dialog.visible = true
  clearErrors()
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
  clearErrors()
}

function validate() {
  clearErrors()
  if (!form.consignee.trim()) errors.consignee = 'Who receives the order?'
  if (!form.phone.trim()) errors.phone = 'A phone number is required.'
  if (!form.detail.trim()) errors.detail = 'Street, building and unit are required.'
  return !errors.consignee && !errors.phone && !errors.detail
}

async function save() {
  if (!validate() || dialog.saving) return
  dialog.saving = true
  try {
    const payload = {
      ...form,
      consignee: form.consignee.trim(),
      phone: form.phone.trim(),
      detail: form.detail.trim(),
      provinceCode: null,
      cityCode: null,
      districtCode: null,
      isDefault: form.isDefault ? 1 : 0
    }
    addresses.value = dialog.editingId
      ? await updateAddress(dialog.editingId, payload)
      : await createAddress(payload)
    dialog.visible = false
    toast.success('Address saved')
  } catch {
    /* reported by the request layer */
  } finally {
    dialog.saving = false
  }
}

async function makeDefault(address) {
  try {
    addresses.value = await setDefaultAddress(address.id)
    toast.success('Default address updated')
  } catch {
    /* reported by the request layer */
  }
}

async function remove(address) {
  const confirmed = await confirmDialog({
    title: 'Delete this address?',
    message: `${address.consignee} · ${addressLine(address)}`,
    confirmText: 'Delete',
    cancelText: 'Keep',
    danger: true
  })
  if (!confirmed) return
  try {
    addresses.value = await deleteAddress(address.id)
    toast.success('Address deleted')
  } catch {
    /* reported by the request layer */
  }
}
</script>

<style scoped>
.danger-text:hover {
  color: var(--lacquer);
}
</style>
