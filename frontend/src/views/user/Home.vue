<template>
  <div>
    <section class="hero">
      <div class="hero__inner">
        <div class="hero__copy" data-enter>
          <p class="eyebrow">Sham Shui Po · Hong Kong</p>
          <h1>Sichuan fire,<br /><em>Hong Kong<br />hours.</em></h1>
          <p class="hero__lede">
            Kung pao from a hot wok, mapo tofu from a clay pot, and lemon tea brewed the way this
            city drinks it. A short menu, cooked when the ticket prints.
          </p>
          <div class="hero__actions">
            <a href="#menu" class="btn btn--primary">Start an order</a>
            <router-link to="/orders" class="btn btn--quiet">Track an order</router-link>
          </div>
          <dl class="hero__facts">
            <div>
              <dt>On the menu</dt>
              <dd>{{ plural(dishCount, 'dish') }} · {{ plural(setmealCount, 'combo') }}</dd>
            </div>
            <div>
              <dt>Kitchen</dt>
              <dd data-assumed="hours">11:00 – 21:30</dd>
            </div>
            <div>
              <dt>Delivery</dt>
              <dd>About 30 min</dd>
            </div>
          </dl>
        </div>
        <figure class="hero__photo">
          <img
            src="/photos/hero-window.jpg"
            alt="Roast ducks and char siu hanging in a siu mei window in Sham Shui Po"
            fetchpriority="high"
          />
        </figure>
      </div>
    </section>

    <section id="menu" class="section menu-section">
      <div class="wrap">
        <header class="section-head">
          <p class="eyebrow">The menu</p>
          <h2>{{ plural(dishCount, 'dish') }}, one fire.</h2>
          <p class="section-note">
            Everything is priced and stock-checked by the server when you place the order. Combos
            are built from the same dishes, so the kitchen never runs a separate line.
          </p>
        </header>

        <div class="menu-layout">
          <nav v-if="categories.length" class="menu-rail" aria-label="Menu sections">
            <button
              v-for="category in categories"
              :key="category.id"
              type="button"
              :class="{ 'is-active': activeCategory === category.id }"
              @click="scrollTo(category.id)"
            >
              <span>{{ category.name }}</span>
              <span class="rail-count">{{ itemCount(category) }}</span>
            </button>
          </nav>

          <div class="menu-body">
            <PageSkeleton v-if="loading" :count="4" />

            <template v-else>
              <section
                v-for="category in categories"
                :id="`cat-${category.id}`"
                :key="category.id"
                class="menu-cat"
              >
                <div class="menu-cat__head">
                  <h3>{{ category.name }}</h3>
                  <span>{{ itemCount(category) }} {{ itemCount(category) === 1 ? 'item' : 'items' }}</span>
                </div>

                <template v-if="category.type === 1">
                  <div v-for="dish in category.dishes" :key="dish.id" class="dish-row">
                    <FoodThumb :name="dish.name" :src="dishPhoto(dish.name)" />
                    <button type="button" class="dish-row__body" @click="openDish(dish)">
                      <span class="dish-row__name">
                        {{ dish.name }}
                        <span v-if="dish.stock <= 0" class="sold-out-note">Sold out</span>
                      </span>
                      <span class="dish-row__desc">{{ dish.description }}</span>
                    </button>
                    <span class="dish-row__price">{{ money(dish.price) }}</span>
                    <button
                      type="button"
                      class="dish-add"
                      :disabled="dish.stock <= 0"
                      :aria-label="`Add ${dish.name} to the docket`"
                      @click="openDish(dish)"
                    >
                      <svg viewBox="0 0 16 16" fill="none" aria-hidden="true">
                        <path d="M8 3v10M3 8h10" stroke="currentColor" stroke-width="1.5" />
                      </svg>
                    </button>
                  </div>
                </template>

                <template v-else>
                  <div v-for="setmeal in category.setmeals" :key="setmeal.id" class="dish-row">
                    <FoodThumb :name="setmeal.name" mark="套" />
                    <button type="button" class="dish-row__body" @click="openSetmeal(setmeal)">
                      <span class="dish-row__name">
                        {{ setmeal.name }}
                        <span class="tag tag--amber">Combo</span>
                      </span>
                      <span class="dish-row__desc">{{ setmeal.description }}</span>
                    </button>
                    <span class="dish-row__price">{{ money(setmeal.price) }}</span>
                    <button
                      type="button"
                      class="dish-add"
                      :disabled="setmeal.stock <= 0"
                      :aria-label="`Add ${setmeal.name} to the docket`"
                      @click="openSetmeal(setmeal)"
                    >
                      <svg viewBox="0 0 16 16" fill="none" aria-hidden="true">
                        <path d="M8 3v10M3 8h10" stroke="currentColor" stroke-width="1.5" />
                      </svg>
                    </button>
                  </div>
                </template>
              </section>

              <EmptyState
                v-if="!categories.length"
                title="The menu is being written"
                description="The kitchen has not published any categories yet. If you just installed the project, run the database initialisation step and reload."
              >
                <template #actions>
                  <button type="button" class="btn btn--quiet" @click="loadMenu">Reload menu</button>
                </template>
              </EmptyState>
            </template>
          </div>

          <aside class="menu-cart" aria-label="Your docket">
            <CartPanel />
          </aside>
        </div>
      </div>
    </section>

    <section class="chapter">
      <div class="wrap">
        <div class="chapter__strip">
          <figure>
            <img
              src="/photos/chapter-goose.jpg"
              alt="Roast geese hanging behind the glass of a Hong Kong roast shop"
              loading="lazy"
            />
          </figure>
          <figure>
            <img
              src="/photos/chapter-cut.jpg"
              alt="Char siu and crisp pork belly sliced on a white plate"
              loading="lazy"
            />
          </figure>
          <figure>
            <img
              src="/photos/chapter-street.jpg"
              alt="A dai pai dong sitting under trees in a Hong Kong street"
              loading="lazy"
            />
          </figure>
        </div>
        <div class="chapter__copy">
          <div>
            <p class="eyebrow">The kitchen</p>
            <h2>One fire, two woks, no holding drawer.</h2>
            <p>
              Every plate is portioned when the ticket lands. The roast is carved at the window and
              the wok is seasoned between orders — nothing waits under a lamp for a rider.
            </p>
          </div>
          <div class="type-moment">
            <strong>九龍</strong>
            <span>Sham Shui Po · Kowloon</span>
          </div>
        </div>
      </div>
    </section>

    <AppModal v-model="dishDialog.visible" :title="dishDialog.dish?.name || 'Choose options'">
      <div v-if="dishDialog.dish" class="sheet-photo">
        <img
          v-if="dishPhoto(dishDialog.dish.name)"
          :src="dishPhoto(dishDialog.dish.name)"
          :alt="dishDialog.dish.name"
        />
        <span v-else aria-hidden="true">{{ dishDialog.dish.name.slice(0, 1) }}</span>
      </div>

      <p v-if="dishDialog.dish?.description" class="muted small sheet-desc">
        {{ dishDialog.dish.description }}
      </p>

      <div v-if="dishDialog.flavorsLoading" class="skeleton skeleton-line" style="width: 60%"></div>

      <div v-for="flavor in dishDialog.flavors" :key="flavor.id" class="flavor-group">
        <span class="field-label">{{ flavor.name }}</span>
        <div class="flavor-options">
          <button
            v-for="option in parseFlavorOptions(flavor.value)"
            :key="option"
            type="button"
            class="flavor-option"
            :aria-pressed="dishDialog.selections[flavor.name] === option"
            @click="dishDialog.selections[flavor.name] = option"
          >
            {{ option }}
          </button>
        </div>
      </div>

      <div class="sheet-qty">
        <QtyStepper
          v-model="dishDialog.quantity"
          :min="1"
          :max="Math.max(1, dishDialog.dish?.stock || 1)"
          :label="dishDialog.dish?.name"
        />
        <span class="sheet-qty__total">{{ money(dishDialogTotal) }}</span>
      </div>

      <template #footer>
        <button type="button" class="btn btn--quiet" @click="dishDialog.visible = false">
          Cancel
        </button>
        <button
          type="button"
          class="btn btn--primary"
          :disabled="dishDialog.adding || dishDialog.flavorsLoading"
          @click="confirmDish"
        >
          {{ dishDialog.adding ? 'Adding…' : 'Add to docket' }}
        </button>
      </template>
    </AppModal>

    <AppModal v-model="setmealDialog.visible" :title="setmealDialog.detail?.name || 'Combo'">
      <div v-if="setmealDialog.loading" class="skeleton skeleton-line" style="width: 70%"></div>

      <template v-else-if="setmealDialog.detail">
        <p class="muted small">{{ setmealDialog.detail.description }}</p>

        <div class="combo-list">
          <div v-for="item in setmealDialog.detail.dishes" :key="item.dishId" class="combo-line">
            <FoodThumb :name="item.name" :src="dishPhoto(item.name)" />
            <div class="combo-line__text">
              <strong>{{ item.name }}</strong>
              <span class="muted small">× {{ item.copies }}</span>
            </div>
            <span class="money">{{ money(item.price) }}</span>
          </div>
        </div>

        <div class="sheet-qty">
          <QtyStepper
            v-model="setmealDialog.quantity"
            :min="1"
            :max="Math.max(1, setmealDialog.detail.stock || 1)"
            :label="setmealDialog.detail.name"
          />
          <span class="sheet-qty__total">{{ money(setmealDialogTotal) }}</span>
        </div>
      </template>

      <template #footer>
        <button type="button" class="btn btn--quiet" @click="setmealDialog.visible = false">
          Cancel
        </button>
        <button
          type="button"
          class="btn btn--primary"
          :disabled="setmealDialog.adding || !setmealDialog.detail"
          @click="confirmSetmeal"
        >
          {{ setmealDialog.adding ? 'Adding…' : 'Add to docket' }}
        </button>
      </template>
    </AppModal>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import AppModal from '@/components/AppModal.vue'
import CartPanel from '@/components/CartPanel.vue'
import EmptyState from '@/components/EmptyState.vue'
import FoodThumb from '@/components/FoodThumb.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import QtyStepper from '@/components/QtyStepper.vue'
import { addCart, getFlavors, getMenu, getSetmeal } from '@/api/user'
import { useCartStore } from '@/stores/cart'
import { money, parseFlavorOptions, plural } from '@/utils/format'
import { dishPhoto } from '@/utils/photos'
import { toast } from '@/utils/toast'

const cart = useCartStore()
const menu = ref({ categories: [] })
const loading = ref(true)
const activeCategory = ref(null)
let ticking = false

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

// The rail follows the section whose heading last passed under the header.
// Measuring every section (rather than trusting intersection entries) keeps it
// correct when the page scrolls back above the menu, where nothing intersects.
function syncActiveCategory() {
  const list = categories.value
  if (!list.length) return
  const probe = 130
  let current = list[0].id
  for (const category of list) {
    const section = document.getElementById(`cat-${category.id}`)
    if (section && section.getBoundingClientRect().top <= probe) current = category.id
  }
  activeCategory.value = current
}

function onScroll() {
  if (ticking) return
  ticking = true
  requestAnimationFrame(() => {
    syncActiveCategory()
    ticking = false
  })
}

watch(categories, async (list) => {
  await nextTick()
  activeCategory.value = list[0]?.id ?? null
  syncActiveCategory()
})

onMounted(() => {
  window.addEventListener('scroll', onScroll, { passive: true })
  loadMenu()
})

onUnmounted(() => window.removeEventListener('scroll', onScroll))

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
  return category.type === 1 ? category.dishes?.length || 0 : category.setmeals?.length || 0
}

function scrollTo(categoryId) {
  document.getElementById(`cat-${categoryId}`)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

async function openDish(dish) {
  if (dish.stock <= 0) {
    toast.warning('This dish is sold out tonight')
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
  if (dishDialog.flavorsLoading || dishDialog.adding) return
  if (dishDialog.flavors.some((flavor) => !dishDialog.selections[flavor.name])) {
    toast.warning('Choose every option before adding')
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
    toast.success('Added to the docket')
  } catch {
    /* reported by the request layer */
  } finally {
    dishDialog.adding = false
  }
}

async function openSetmeal(setmeal) {
  if (setmeal.stock <= 0) {
    toast.warning('This combo is sold out tonight')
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
  if (!setmealDialog.detail || setmealDialog.adding) return
  setmealDialog.adding = true
  try {
    const result = await addCart({
      setmealId: setmealDialog.detail.id,
      number: setmealDialog.quantity
    })
    cart.setCart(result)
    setmealDialog.visible = false
    toast.success('Combo added to the docket')
  } catch {
    /* reported by the request layer */
  } finally {
    setmealDialog.adding = false
  }
}
</script>

<style scoped>
.menu-section {
  border-top: 0;
}

.sheet-photo {
  position: relative;
  aspect-ratio: 16 / 9;
  overflow: hidden;
  background: var(--paper-deep);
  margin-bottom: 14px;
  display: grid;
  place-items: center;
  font-family: var(--font-display);
  font-size: 48px;
  color: var(--faint);
}

.sheet-photo img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.sheet-desc {
  margin-bottom: 16px;
  line-height: 1.55;
}

.flavor-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 16px;
}

.flavor-options {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.flavor-option {
  height: 36px;
  padding: 0 13px;
  border: 1px solid var(--line);
  border-radius: var(--r-xs);
  font-size: 12.5px;
  color: var(--ink-2);
  transition:
    background var(--fast) var(--ease),
    border-color var(--fast) var(--ease),
    color var(--fast) var(--ease);
}

.flavor-option:hover {
  border-color: var(--line-strong);
}

.flavor-option[aria-pressed='true'] {
  background: var(--ink);
  border-color: var(--ink);
  color: var(--paper);
}

.sheet-qty {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding-top: 16px;
  margin-top: 6px;
  border-top: 1px solid var(--line);
}

.sheet-qty__total {
  font-family: var(--font-display);
  font-size: 26px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.combo-list {
  display: flex;
  flex-direction: column;
  border-top: 1px solid var(--line);
  margin-top: 16px;
}

.combo-line {
  display: grid;
  grid-template-columns: 48px minmax(0, 1fr) auto;
  gap: 12px;
  align-items: center;
  padding: 10px 0;
  border-bottom: 1px solid var(--line);
}

.combo-line .dish-thumb {
  width: 48px;
  height: 48px;
}

.combo-line__text {
  display: flex;
  align-items: baseline;
  gap: 8px;
}
</style>
