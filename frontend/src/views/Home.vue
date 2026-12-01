<template>
  <div class="page home-page">
    <div class="home-masthead">
      <BrandLogo size="lg" tagline />
    </div>

    <div class="section-head">
      <div>
        <p class="eyebrow">LATEST</p>
        <h2>最近发布</h2>
      </div>
      <router-link to="/items" class="text-link">查看全部 →</router-link>
    </div>

    <div v-loading="loading" class="item-grid">
      <ItemCard v-for="item in recentItems" :key="item.id" :item="item" />
    </div>
    <el-empty v-if="!loading && recentItems.length === 0" description="还没有发布记录，来发布第一条吧" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getItems, normalizePage } from '../api/items'
import ItemCard from '../components/ItemCard.vue'
import BrandLogo from '../components/BrandLogo.vue'

const loading = ref(false)
const recentItems = ref([])

onMounted(async () => {
  loading.value = true
  try {
    const { list } = normalizePage(await getItems({ page: 1, pageSize: 6 }))
    recentItems.value = list
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.home-page {
  padding-top: 34px;
}

.home-masthead {
  padding: 10px 0 38px;
  border-bottom: 1px solid var(--line);
  margin-bottom: 34px;
}

.section-head {
  margin: 0 0 22px;
}

.section-head h2 {
  font-size: 34px;
  margin: 0;
}

.text-link {
  color: var(--accent);
  font-size: 13px;
  font-weight: 600;
}
</style>
