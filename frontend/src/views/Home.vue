<template>
  <div class="page home-page">
    <section class="hero">
      <div class="hero-copy">
        <p class="eyebrow">CAMPUS LOST &amp; FOUND</p>
        <h1>让每一件遗失，<br /><span class="accent">都有回声。</span></h1>
        <p class="lead">
          校园失物智能匹配与认领平台。发布、匹配、通知、认领审核、交接归档，
          让失主和拾物者更快找到彼此。
        </p>
        <div class="hero-actions">
          <router-link to="/publish" class="hero-btn primary">发布失物 / 拾物</router-link>
          <router-link to="/items" class="hero-btn ghost">浏览全部信息</router-link>
        </div>
      </div>
      <div class="hero-aside" aria-hidden="true">
        <div class="orbit orbit-1"></div>
        <div class="orbit orbit-2"></div>
        <div class="hero-card">
          <span class="hero-card-label">LOST &amp; FOUND</span>
          <strong>一次发布<br />多一次找回</strong>
          <span class="hero-card-note">智能匹配 · 证据审核 · 交接留痕</span>
        </div>
      </div>
    </section>

    <section class="flow">
      <div v-for="(step, i) in steps" :key="step" class="flow-step">
        <span class="flow-index">0{{ i + 1 }}</span>
        <span class="flow-label">{{ step }}</span>
      </div>
    </section>

    <section class="latest">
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
    </section>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getItems, normalizePage } from '../api/items'
import ItemCard from '../components/ItemCard.vue'

const loading = ref(false)
const recentItems = ref([])
const steps = ['发布', '匹配', '通知', '认领审核', '交接归档']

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
  padding-top: 24px;
}

.hero {
  display: grid;
  grid-template-columns: 1.25fr 0.75fr;
  gap: 48px;
  align-items: center;
  min-height: 460px;
  padding: 24px 0 44px;
}

.hero h1 {
  font-size: clamp(46px, 5.2vw, 72px);
  line-height: 1.12;
  letter-spacing: 0.02em;
  margin: 0 0 24px;
  color: var(--ink);
}

.hero h1 .accent {
  color: var(--accent);
}

.hero .lead {
  max-width: 520px;
  font-size: 15px;
}

.hero-actions {
  display: flex;
  gap: 14px;
  margin-top: 30px;
  flex-wrap: wrap;
}

.hero-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 48px;
  padding: 0 28px;
  border-radius: 999px;
  font-size: 14px;
  font-weight: 600;
  transition: all 0.2s ease;
}

.hero-btn.primary {
  background: var(--accent);
  color: #fff;
}

.hero-btn.primary:hover {
  background: var(--accent-dark);
  transform: translateY(-2px);
}

.hero-btn.ghost {
  border: 1px solid var(--line-strong);
  color: var(--ink);
  background: transparent;
}

.hero-btn.ghost:hover {
  border-color: var(--accent);
  color: var(--accent);
}

.hero-aside {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 340px;
}

.orbit {
  position: absolute;
  border-radius: 50%;
  border: 1px solid rgba(14, 107, 88, 0.18);
}

.orbit-1 {
  width: 340px;
  height: 340px;
}

.orbit-2 {
  width: 250px;
  height: 250px;
  border-color: rgba(197, 162, 104, 0.28);
}

.hero-card {
  position: relative;
  z-index: 1;
  width: 235px;
  padding: 28px 26px;
  border-radius: 26px;
  background: rgba(255, 253, 248, 0.92);
  border: 1px solid var(--line);
  box-shadow: 0 24px 60px rgba(30, 50, 40, 0.08);
  transform: rotate(-4deg);
}

.hero-card-label {
  display: block;
  color: var(--gold);
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.22em;
  margin-bottom: 18px;
}

.hero-card strong {
  display: block;
  font-family: "Songti SC", "STSong", "SimSun", serif;
  font-size: 26px;
  line-height: 1.35;
  color: var(--ink);
}

.hero-card-note {
  display: block;
  margin-top: 18px;
  color: var(--muted);
  font-size: 11px;
  line-height: 1.6;
}

.flow {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 0;
  border-top: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
  padding: 22px 0;
  margin-bottom: 8px;
}

.flow-step {
  display: flex;
  align-items: baseline;
  gap: 10px;
  padding: 0 18px;
  border-right: 1px solid var(--line);
}

.flow-step:last-child {
  border-right: none;
}

.flow-index {
  color: var(--gold);
  font-size: 11px;
  letter-spacing: 0.08em;
}

.flow-label {
  color: var(--ink-soft);
  font-size: 13px;
}

.latest {
  margin-top: 24px;
}

.section-head {
  margin: 46px 0 22px;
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

@media (max-width: 980px) {
  .hero {
    grid-template-columns: 1fr;
    gap: 20px;
    min-height: 0;
    padding-top: 10px;
  }
  .hero-aside {
    display: none;
  }
  .flow {
    grid-template-columns: 1fr;
  }
  .flow-step {
    border-right: none;
    border-bottom: 1px solid var(--line);
    padding: 9px 0;
  }
  .flow-step:last-child {
    border-bottom: none;
  }
}
</style>
