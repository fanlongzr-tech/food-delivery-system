<template>
  <div class="page">
    <section class="shop-card">
      <div class="shop-logo">KB</div>
      <div class="shop-main">
        <div class="shop-title-row">
          <h1>Kowloon Bites</h1>
          <span class="shop-open">Open</span>
        </div>
        <div class="shop-meta">
          <span class="shop-rating">★ 4.8</span>
          <span>1.2k+ sold</span>
          <span>30 min</span>
          <span>Min. ¥20</span>
        </div>
        <div class="shop-promos">
          <span class="shop-promo">¥5 off ¥30</span>
          <span class="shop-promo">Free delivery over ¥50</span>
          <span class="shop-promo">New customer deal</span>
        </div>
      </div>
      <div class="shop-counts">
        <div>
          <strong>{{ dishCount }}</strong
          ><span>dishes</span>
        </div>
        <div>
          <strong>{{ setmealCount }}</strong
          ><span>combos</span>
        </div>
        <div>
          <strong>{{ categories.length }}</strong
          ><span>sections</span>
        </div>
      </div>
    </section>

    <div class="menu-layout">
      <aside v-if="categories.length" class="menu-sidebar" aria-label="Menu sections">
        <div class="menu-sidebar-title">Menu</div>
        <button
          v-for="category in categories"
          :key="category.id"
          type="button"
          class="menu-side-link"
          :class="{ active: activeCategory === category.id }"
          @click="scrollTo(category.id)"
        >
          <span class="menu-side-name">{{ category.name }}</span>
          <span class="menu-side-count">{{ itemCount(category) }}</span>
        </button>
      </aside>

      <div class="menu-body">
        <div v-if="categories.length" class="category-rail">
          <button
            v-for="category in categories"
            :key="category.id"
            type="button"
            class="category-chip"
            :class="{ active: activeCategory === category.id }"
            @click="scrollTo(category.id)"
          >
            <span class="chip-dot">{{ category.name.slice(0, 1) }}</span>
            <span>{{ category.name }}</span>
          </button>
        </div>

        <PageSkeleton v-if="loading" variant="cards" :count="6" />

        <template v-else>
          <section
            v-for="category in categories"
            :id="`cat-${category.id}`"
            :key="category.id"
            class="menu-section"
          >
            <div class="section-title">
              <h2>{{ category.name }}</h2>
              <span class="muted">{{ itemCount(category) }}</span>
            </div>

            <div v-if="category.type === 1" class="dish-grid">
              <article
                v-for="dish in category.dishes"
                :key="dish.id"
                class="dish-card"
                @click="openDish(dish)"
              >
                <FoodThumb :name="dish.name" :seed="dish.id" />
                <div class="dish-info">
                  <div class="dish-name">{{ dish.name }}</div>
                  <div class="dish-desc">{{ dish.description }}</div>
                  <div class="dish-meta">
                    <span class="price">{{ money(dish.price) }}</span>
                    <span v-if="dish.stock <= 0" class="sold-out">Sold out</span>
                    <span v-else-if="dish.stock <= 5" class="sold-out"
                      >Only {{ dish.stock }} left</span
                    >
                    <button
                      type="button"
                      class="add-btn"
                      :disabled="dish.stock <= 0"
                      :aria-label="`Add ${dish.name}`"
                      @click.stop="openDish(dish)"
                    >
                      +
                    </button>
                  </div>
                </div>
              </article>
            </div>

            <div v-else class="dish-grid">
              <article
                v-for="setmeal in category.setmeals"
                :key="setmeal.id"
                class="setmeal-card"
                @click="openSetmeal(setmeal)"
              >
                <FoodThumb :name="setmeal.name" :seed="setmeal.id + 100" />
                <div class="dish-info">
                  <div class="dish-name">{{ setmeal.name }}</div>
                  <div class="dish-desc">{{ setmeal.description }}</div>
                  <div class="dish-meta">
                    <span class="price">{{ money(setmeal.price) }}</span>
                    <span v-if="setmeal.stock <= 0" class="sold-out">Sold out</span>
                    <button
                      type="button"
                      class="add-btn"
                      :disabled="setmeal.stock <= 0"
                      :aria-label="`Add ${setmeal.name}`"
                      @click.stop="openSetmeal(setmeal)"
                    >
                      +
                    </button>
                  </div>
                </div>
              </article>
            </div>
          </section>

          <EmptyState
            v-if="!categories.length"
            class="surface"
            title="The menu is empty"
            description="Run the database initialization step (dbinit) and refresh this page."
          >
            <template #actions>
              <el-button type="primary" @click="loadMenu">Reload menu</el-button>
            </template>
          </EmptyState>
        </template>
      </div>

      <aside class="menu-cart" aria-label="Cart summary">
        <CartPanel />
      </aside>
    </div>

    <el-dialog
      v-model="dishDialog.visible"
      :title="dishDialog.dish?.name || 'Choose options'"
      width="min(480px, 92vw)"
    >
      <div v-if="dishDialog.dish" class="row" style="align-items: flex-start; margin-bottom: 16px">
        <FoodThumb :name="dishDialog.dish.name" :seed="dishDialog.dish.id" />
        <div>
          <p class="muted" style="font-size: 13px; line-height: 1.5">
            {{ dishDialog.dish.description }}
          </p>
          <div class="price" style="margin-top: 6px">{{ money(dishDialog.dish.price) }}</div>
        </div>
      </div>

      <div v-if="dishDialog.flavorsLoading" style="margin-bottom: 14px">
        <el-skeleton :rows="2" animated />
      </div>

      <div v-for="flavor in dishDialog.flavors" :key="flavor.id" class="flavor-group">
        <div class="flavor-label">{{ flavor.name }}</div>
        <div class="flavor-options">
          <button
            v-for="option in parseFlavorOptions(flavor.value)"
            :key="option"
            type="button"
            class="flavor-option"
            :class="{ selected: dishDialog.selections[flavor.name] === option }"
            @click="dishDialog.selections[flavor.name] = option"
          >
            {{ option }}
          </button>
        </div>
      </div>

      <div class="qty-row">
        <span style="font-weight: 700">Quantity</span>
        <el-input-number
          v-model="dishDialog.quantity"
          :min="1"
          :max="Math.max(1, dishDialog.dish?.stock || 1)"
        />
      </div>

      <template #footer>
        <el-button @click="dishDialog.visible = false">Cancel</el-button>
        <el-button
          type="primary"
          :loading="dishDialog.adding"
          :disabled="dishDialog.flavorsLoading"
          @click="confirmDish"
        >
          Add to cart · {{ money(dishDialogTotal) }}
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="setmealDialog.visible"
      :title="setmealDialog.detail?.name || 'Combo'"
      width="min(480px, 92vw)"
    >
      <div v-if="setmealDialog.loading">
        <el-skeleton :rows="4" animated />
      </div>
      <template v-else-if="setmealDialog.detail">
        <FoodThumb large :name="setmealDialog.detail.name" :seed="setmealDialog.detail.id + 100" />
        <p class="muted" style="font-size: 13px; line-height: 1.55; margin: 12px 0">
          {{ setmealDialog.detail.description }}
        </p>
        <div class="panel-title" style="margin-top: 14px">What's inside</div>
        <div v-for="item in setmealDialog.detail.dishes" :key="item.dishId" class="item-line">
          <FoodThumb :name="item.name" :seed="item.dishId" />
          <div style="flex: 1">
            <div style="font-weight: 700">{{ item.name }}</div>
            <div class="muted" style="font-size: 12px">× {{ item.copies }}</div>
          </div>
          <span class="muted">{{ money(item.price) }}</span>
        </div>

        <div class="qty-row" style="margin-top: 14px">
          <span style="font-weight: 700">Quantity</span>
          <el-input-number
            v-model="setmealDialog.quantity"
            :min="1"
            :max="Math.max(1, setmealDialog.detail.stock || 1)"
          />
        </div>
      </template>

      <template #footer>
        <el-button @click="setmealDialog.visible = false">Cancel</el-button>
        <el-button
          type="primary"
          :loading="setmealDialog.adding"
          :disabled="!setmealDialog.detail"
          @click="confirmSetmeal"
        >
          Add to cart · {{ money(setmealDialogTotal) }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import CartPanel from '@/components/CartPanel.vue'
import EmptyState from '@/components/EmptyState.vue'
import FoodThumb from '@/components/FoodThumb.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import { addCart, getFlavors, getMenu, getSetmeal } from '@/api/user'
import { useCartStore } from '@/stores/cart'
import { money, parseFlavorOptions } from '@/utils/format'

const cart = useCartStore()
const menu = ref({ categories: [] })
const loading = ref(true)
const activeCategory = ref(null)
let sectionObserver = null

const categories = computed(() => menu.value.categories || [])
const dishCount = computed(() =>
  categories.value.reduce((sum, category) => sum + (category.dishes?.length || 0), 0)
)
const setmealCount = computed(() =>
  categories.value.reduce((sum, category) => sum + (category.setmeals?.length || 0), 0)
)

const dishDialog = reactive({
  visible: false,
  dish: null,
  flavors: [],
  flavorsLoading: false,
  selections: {},
  quantity: 1,
  adding: false
})

const setmealDialog = reactive({
  visible: false,
  detail: null,
  quantity: 1,
  adding: false,
  loading: false
})

const dishDialogTotal = computed(() => {
  if (!dishDialog.dish) return 0
  return Number(dishDialog.dish.price) * dishDialog.quantity
})

const setmealDialogTotal = computed(() => {
  if (!setmealDialog.detail) return 0
  return Number(setmealDialog.detail.price) * setmealDialog.quantity
})

watch(categories, async (list) => {
  await nextTick()
  sectionObserver?.disconnect()
  activeCategory.value = list[0]?.id ?? null
  if (!list.length) return
  sectionObserver = new IntersectionObserver(
    (entries) => {
      const visible = entries
        .filter((entry) => entry.isIntersecting)
        .sort((a, b) => a.boundingClientRect.top - b.boundingClientRect.top)
      if (visible[0]) {
        activeCategory.value = Number(visible[0].target.id.replace('cat-', ''))
      }
    },
    { rootMargin: '-90px 0px -55% 0px', threshold: 0 }
  )
  for (const category of list) {
    const section = document.getElementById(`cat-${category.id}`)
    if (section) sectionObserver.observe(section)
  }
})

onMounted(loadMenu)

onUnmounted(() => {
  sectionObserver?.disconnect()
})

async function loadMenu() {
  loading.value = true
  try {
    menu.value = await getMenu()
  } catch {
    menu.value = { categories: [] }
  } finally {
    loading.value = false
  }
}

function itemCount(category) {
  const count = category.type === 1 ? category.dishes?.length || 0 : category.setmeals?.length || 0
  return `${count} item${count === 1 ? '' : 's'}`
}

function scrollTo(categoryId) {
  document
    .getElementById(`cat-${categoryId}`)
    ?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

async function openDish(dish) {
  if (dish.stock <= 0) {
    ElMessage.warning('This dish is sold out')
    return
  }
  dishDialog.dish = dish
  dishDialog.flavors = []
  dishDialog.selections = {}
  dishDialog.quantity = 1
  dishDialog.visible = true
  dishDialog.flavorsLoading = true
  try {
    const flavors = await getFlavors(dish.id)
    dishDialog.flavors = flavors
    for (const flavor of flavors) {
      const options = parseFlavorOptions(flavor.value)
      dishDialog.selections[flavor.name] = options[0] || ''
    }
  } catch {
    dishDialog.flavors = []
  } finally {
    dishDialog.flavorsLoading = false
  }
}

function flavorString() {
  const parts = dishDialog.flavors
    .map((flavor) => dishDialog.selections[flavor.name])
    .filter(Boolean)
  return parts.length ? parts.join(', ') : null
}

async function confirmDish() {
  if (dishDialog.flavorsLoading) return
  if (dishDialog.flavors.some((flavor) => !dishDialog.selections[flavor.name])) {
    ElMessage.warning('Choose every option before adding')
    return
  }
  dishDialog.adding = true
  try {
    const result = await addCart({
      dishId: dishDialog.dish.id,
      dishFlavor: flavorString(),
      number: dishDialog.quantity
    })
    cart.setCart(result)
    dishDialog.visible = false
    ElMessage.success('Added to cart')
  } catch {
    // Interceptor shows the message.
  } finally {
    dishDialog.adding = false
  }
}

async function openSetmeal(setmeal) {
  if (setmeal.stock <= 0) {
    ElMessage.warning('This combo is sold out')
    return
  }
  setmealDialog.detail = null
  setmealDialog.quantity = 1
  setmealDialog.visible = true
  setmealDialog.loading = true
  try {
    setmealDialog.detail = await getSetmeal(setmeal.id)
  } catch {
    setmealDialog.visible = false
  } finally {
    setmealDialog.loading = false
  }
}

async function confirmSetmeal() {
  if (!setmealDialog.detail) return
  setmealDialog.adding = true
  try {
    const result = await addCart({
      setmealId: setmealDialog.detail.id,
      number: setmealDialog.quantity
    })
    cart.setCart(result)
    setmealDialog.visible = false
    ElMessage.success('Combo added to cart')
  } catch {
    // Interceptor shows the message.
  } finally {
    setmealDialog.adding = false
  }
}
</script>
