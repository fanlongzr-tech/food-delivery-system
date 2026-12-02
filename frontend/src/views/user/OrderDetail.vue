<template>
  <div class="page page-narrow">
    <el-skeleton v-if="loading" :rows="8" animated />

    <template v-else-if="order">
      <div class="detail-head">
        <div>
          <el-button text @click="router.push('/orders')">← Back to orders</el-button>
          <h2 style="margin-top: 6px">{{ order.number }}</h2>
          <div class="muted" style="font-size: 13px">{{ formatTime(order.orderTime) }}</div>
        </div>
        <div class="row">
          <StatusTag :status="order.status" />
          <el-button text @click="load">Refresh</el-button>
        </div>
      </div>

      <div class="status-strip">
        <div
          v-for="(step, index) in steps"
          :key="step"
          class="status-step"
          :class="{ done: isStepDone(index) }"
        />
      </div>
      <div class="row" style="justify-content: space-between; font-size: 11px; color: var(--muted); margin-bottom: 18px">
        <span v-for="step in steps" :key="step">{{ step }}</span>
      </div>

      <div
        v-if="order.status === 6"
        class="surface"
        style="padding: 14px; margin-bottom: 14px; border-color: #f3c1c1; background: #fff5f5"
      >
        <strong>Cancelled.</strong>
        <span class="muted">
          {{ order.cancelReason || order.rejectionReason || 'This order was cancelled.' }}
        </span>
      </div>

      <div class="detail-grid">
        <div class="panel">
          <div class="panel-title">Items</div>
          <div v-for="item in order.items" :key="item.id" class="item-line">
            <FoodThumb :name="item.name" :seed="item.dishId || item.setmealId || item.id" />
            <div style="flex: 1; min-width: 0">
              <div style="font-weight: 700">{{ item.name }}</div>
              <div class="muted" style="font-size: 12px">
                {{ item.dishFlavor || 'No options' }} · {{ money(item.amount) }} × {{ item.number }}
              </div>
            </div>
            <span class="price">{{ money(item.subtotal) }}</span>
          </div>

          <div class="summary-row" style="margin-top: 10px">
            <span>Items</span>
            <span>{{ money(itemsTotal) }}</span>
          </div>
          <div class="summary-row">
            <span>Packaging</span>
            <span>{{ money(order.packAmount) }}</span>
          </div>
          <div class="summary-total">
            <span>Total</span>
            <span class="price">{{ money(order.amount) }}</span>
          </div>

          <div class="detail-actions">
            <el-button v-if="order.status === 1" type="primary" :loading="acting" @click="pay">
              Pay now
            </el-button>
            <el-button
              v-if="order.status === 1 || order.status === 2"
              :loading="acting"
              @click="cancel"
            >
              Cancel order
            </el-button>
            <el-button v-if="order.status === 2" text @click="router.push('/orders')">
              Waiting for the merchant to accept
            </el-button>
          </div>
        </div>

        <div>
          <div class="panel">
            <div class="panel-title">Delivery</div>
            <div class="info-list">
              <div class="info-row">
                <span>Recipient</span>
                <strong>{{ order.consignee }}</strong>
              </div>
              <div class="info-row">
                <span>Phone</span>
                <span>{{ order.phone }}</span>
              </div>
              <div class="info-row" style="display: block">
                <span>Address</span>
                <div style="margin-top: 4px">{{ order.address }}</div>
              </div>
              <div class="info-row">
                <span>Tableware</span>
                <span>{{ order.tablewareNumber }}</span>
              </div>
              <div v-if="order.remark" class="info-row" style="display: block">
                <span>Remark</span>
                <div style="margin-top: 4px">{{ order.remark }}</div>
              </div>
            </div>
          </div>

          <div class="panel">
            <div class="panel-title">Payment</div>
            <div class="info-list">
              <div class="info-row">
                <span>Status</span>
                <span>{{ payLabel }}</span>
              </div>
              <div class="info-row">
                <span>Paid at</span>
                <span>{{ formatTime(order.checkoutTime) }}</span>
              </div>
              <div class="info-row">
                <span>Order number</span>
                <span style="font-family: monospace; font-size: 12px">{{ order.number }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </template>

    <div v-else class="surface empty-state">
      <h3>Order not found</h3>
      <p>It may belong to another account or no longer exist.</p>
      <el-button type="primary" style="margin-top: 16px" @click="router.push('/orders')">
        Back to orders
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import FoodThumb from '@/components/FoodThumb.vue'
import StatusTag from '@/components/StatusTag.vue'
import { cancelOrder, getOrder, payOrder } from '@/api/user'
import { formatTime, money } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const order = ref(null)
const loading = ref(true)
const acting = ref(false)

const steps = ['Placed', 'Paid', 'Accepted', 'Delivering', 'Completed']

const itemsTotal = computed(() =>
  (order.value?.items || []).reduce((sum, item) => sum + Number(item.subtotal || 0), 0)
)

const payLabel = computed(() => {
  if (!order.value) return ''
  if (order.value.payStatus === 1) return 'Paid'
  if (order.value.payStatus === 2) return 'Refunded'
  return 'Unpaid'
})

onMounted(load)

async function load() {
  loading.value = true
  try {
    order.value = await getOrder(route.params.id)
  } catch {
    order.value = null
  } finally {
    loading.value = false
  }
}

function isStepDone(index) {
  if (!order.value || order.value.status === 6) return false
  return order.value.status > index
}

async function pay() {
  acting.value = true
  try {
    await payOrder(order.value.id)
    ElMessage.success('Payment complete')
    await load()
  } catch {
    // Interceptor shows the message.
  } finally {
    acting.value = false
  }
}

async function cancel() {
  try {
    await ElMessageBox.confirm(
      'Cancelling before acceptance restores the stock immediately. Continue?',
      'Cancel order',
      { confirmButtonText: 'Cancel order', cancelButtonText: 'Keep it', type: 'warning' }
    )
  } catch {
    return
  }
  acting.value = true
  try {
    await cancelOrder(order.value.id, 'Cancelled by customer')
    ElMessage.success('Order cancelled')
    await load()
  } catch {
    // Interceptor shows the message.
  } finally {
    acting.value = false
  }
}
</script>
