<template>
  <div class="page list-page">
    <div class="list-intro">
      <div>
        <p class="eyebrow">BROWSE</p>
        <p class="lead">按类别或关键词查找，也可以直接看看有没有熟悉的物品。</p>
      </div>
      <div class="list-tools">
        <el-button tag="router-link" to="/image-search" plain>以图查找</el-button>
        <span class="item-count">{{ total }} ITEMS</span>
      </div>
    </div>

    <div class="search-shell">
      <el-input
        v-model="keyword"
        class="search-input"
        placeholder="搜索物品、地点或描述"
        clearable
        @keyup.enter="onSearch"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <div class="type-tabs">
        <button
          v-for="t in typeOptions"
          :key="t.value"
          class="type-tab"
          :class="{ active: filters.type === t.value }"
          @click="setType(t.value)"
        >{{ t.label }}</button>
      </div>
      <button class="search-btn" @click="onSearch">搜索</button>
    </div>

    <div class="filter-panel">
      <div class="zone-tabs">
        <button
          v-for="z in zoneOptions"
          :key="z.value"
          class="zone-tab"
          :class="{ active: filters.zone === z.value }"
          @click="setZone(z.value)"
        >{{ z.label }}</button>
      </div>

      <div class="chip-row">
        <button class="chip" :class="{ active: filters.category === null }" @click="setCategory(null)">
          <el-icon><Grid /></el-icon>全部
        </button>
        <button
          v-for="c in categories"
          :key="c.id"
          class="chip"
          :class="{ active: filters.category === c.id }"
          @click="setCategory(c.id)"
        >
          <el-icon><component :is="categoryIcon(c.name)" /></el-icon>{{ c.name }}
        </button>
        <el-select
          v-model="filters.location"
          class="location-select"
          placeholder="地点"
          clearable
          @change="onFilterChange"
        >
          <el-option
            v-for="l in locations"
            :key="l.id"
            :label="l.floor ? `${l.building} ${l.floor}` : l.building"
            :value="l.id"
          />
        </el-select>
      </div>
    </div>

    <div v-loading="loading" class="item-grid list-grid">
      <ItemCard v-for="item in list" :key="item.id" :item="item" />
    </div>
    <el-empty v-if="!loading && list.length === 0" description="没有符合条件的物品，换个关键词试试" />

    <div class="pager">
      <el-pagination
        layout="prev, pager, next"
        :total="total"
        :page-size="pageSize"
        v-model:current-page="page"
        background
        @current-change="fetchList"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import {
  Search, Grid, Document, Wallet, Iphone, Key, Suitcase,
  Star, Notebook, ShoppingBag, Present, Football
} from '@element-plus/icons-vue'
import { getItems, normalizePage } from '../api/items'
import { getCategories, getLocations } from '../api/options'
import { CATEGORIES, LOCATIONS } from '../constants/options'
import ItemCard from '../components/ItemCard.vue'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 9
const keyword = ref('')
const filters = reactive({ type: '', zone: '', category: null, location: null })

const categories = ref(CATEGORIES)
const locations = ref(LOCATIONS)

const typeOptions = [
  { label: '全部', value: '' },
  { label: '寻物', value: 'lost' },
  { label: '招领', value: 'found' }
]
const zoneOptions = [
  { label: '全部信息', value: '' },
  { label: '普通', value: 'general' },
  { label: '学生卡专区', value: 'student_card' }
]

const iconMap = {
  证件: Document, 证书: Document, 电子产品: Iphone, 手机: Iphone, 数码: Iphone,
  钱包: Wallet, 现金: Wallet, 钥匙: Key, 背包: Suitcase, 箱包: Suitcase,
  饰品: Star, 首饰: Star, 书籍: Notebook, 文具: Notebook, 衣物: ShoppingBag,
  宠物: Present, 交通工具: Football
}

const categoryIcon = (name) => iconMap[name] || Grid

const fetchList = async () => {
  loading.value = true
  try {
    const data = await getItems({
      keyword: keyword.value || undefined,
      type: filters.type || undefined,
      zone: filters.zone || undefined,
      categoryId: filters.category ?? undefined,
      locationId: filters.location ?? undefined,
      page: page.value,
      pageSize
    })
    const pageData = normalizePage(data)
    list.value = pageData.list
    total.value = pageData.total
  } finally {
    loading.value = false
  }
}

const onFilterChange = () => {
  page.value = 1
  fetchList()
}

const setType = (value) => {
  filters.type = value
  onFilterChange()
}

const setZone = (value) => {
  filters.zone = value
  onFilterChange()
}

const setCategory = (value) => {
  filters.category = value
  onFilterChange()
}

const onSearch = () => {
  page.value = 1
  fetchList()
}

const loadOptions = async () => {
  try {
    const [cats, locs] = await Promise.all([getCategories(), getLocations()])
    categories.value = cats
    locations.value = locs
  } catch (e) {
    // 接口失败保留常量兜底
  }
}

onMounted(() => {
  fetchList()
  loadOptions()
})
</script>

<style scoped>
.list-tools {
  display: flex;
  align-items: center;
  gap: 12px;
}

.list-page {
  padding-top: 30px;
}

.list-intro {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 26px;
}

.list-intro .lead {
  margin: 0;
  font-size: 14px;
}

.item-count {
  color: var(--muted);
  font-size: 11px;
  letter-spacing: 0.16em;
  white-space: nowrap;
}

.search-shell {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 14px 12px 22px;
  border-radius: 999px;
  background: var(--surface);
  border: 1px solid var(--line);
  box-shadow: 0 10px 30px rgba(30, 50, 40, 0.04);
}

.search-input {
  flex: 1;
}

.search-input :deep(.el-input__wrapper) {
  box-shadow: none !important;
  background: transparent !important;
  padding-left: 4px;
}

.search-input :deep(.el-input__inner) {
  font-size: 15px;
}

.type-tabs {
  display: flex;
  gap: 2px;
}

.type-tab,
.zone-tab {
  border: none;
  background: transparent;
  color: var(--ink-soft);
  font-size: 13px;
  padding: 8px 15px;
  border-radius: 999px;
  cursor: pointer;
  font-family: inherit;
  transition: all 0.18s ease;
}

.type-tab.active {
  background: var(--accent);
  color: #fff;
  font-weight: 600;
}

.search-btn {
  height: 42px;
  padding: 0 26px;
  border: none;
  border-radius: 999px;
  background: var(--accent);
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  font-family: inherit;
}

.search-btn:hover {
  background: var(--accent-dark);
}

.filter-panel {
  margin: 18px 0 28px;
  padding: 16px 20px;
  border-radius: 24px;
  background: rgba(255, 253, 248, 0.68);
  border: 1px solid var(--line);
}

.zone-tabs {
  display: flex;
  gap: 18px;
  border-bottom: 1px solid var(--line);
  padding-bottom: 4px;
  margin-bottom: 14px;
}

.zone-tab {
  padding: 6px 2px;
  border-radius: 0;
  color: var(--muted);
  font-size: 12.5px;
}

.zone-tab.active {
  color: var(--ink);
  font-weight: 600;
  border-bottom: 2px solid var(--accent);
}

.chip-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.chip {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 36px;
  padding: 0 14px;
  border: 1px solid transparent;
  border-radius: 999px;
  background: transparent;
  color: var(--ink-soft);
  font-size: 12.5px;
  cursor: pointer;
  font-family: inherit;
  transition: all 0.18s ease;
}

.chip:hover {
  background: var(--surface-soft);
}

.chip.active {
  background: var(--accent-soft);
  color: var(--accent-dark);
  font-weight: 600;
}

.chip .el-icon {
  font-size: 15px;
}

.location-select {
  width: 150px;
  margin-left: auto;
}

.location-select :deep(.el-select__wrapper) {
  border-radius: 999px !important;
  min-height: 36px;
  background: var(--surface) !important;
}

.list-grid {
  min-height: 220px;
}

.pager {
  margin-top: 34px;
  display: flex;
  justify-content: center;
}

@media (max-width: 900px) {
  .search-shell {
    flex-wrap: wrap;
    border-radius: 22px;
  }
  .search-input {
    flex-basis: 100%;
  }
  .type-tabs {
    flex: 1;
  }
  .location-select {
    margin-left: 0;
  }
}
</style>
