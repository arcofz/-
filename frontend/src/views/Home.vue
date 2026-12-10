<template>
  <div class="page home-page">
    <section class="home-hero" aria-labelledby="home-title">
      <div class="hero-content">
        <h1 id="home-title">校园失物<br><span>招领平台</span></h1>
        <p>浏览校园失物招领信息，也可以和找物助手聊聊你丢了什么。</p>
        <div class="hero-actions">
          <router-link to="/assistant" class="hero-primary"><el-icon><ChatDotRound /></el-icon>找物助手<el-icon class="action-arrow"><ArrowRight /></el-icon></router-link>
          <router-link to="/items" class="hero-secondary">浏览线索</router-link>
        </div>
      </div>
      <div class="hero-photo"><img :src="heroPhoto" alt="校园图书馆窗边桌上的折叠雨伞" fetchpriority="high" /></div>
    </section>

    <section class="recent-section" aria-labelledby="recent-title">
      <div class="section-head">
        <h2 id="recent-title">最新线索</h2>
        <router-link to="/items" class="text-action">查看全部 <el-icon><ArrowRight /></el-icon></router-link>
      </div>
      <div v-loading="loading" class="item-grid">
        <ItemCard v-for="item in recentItems" :key="item.id" :item="item" />
      </div>
      <el-empty v-if="!loading && !recentItems.length" :description="error || '暂无发布记录'" />
    </section>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ArrowRight, ChatDotRound } from '@element-plus/icons-vue'
import { getItems, normalizePage } from '../api/items'
import ItemCard from '../components/ItemCard.vue'
import heroPhoto from '../assets/campus-hero.jpg'

const loading = ref(true)
const recentItems = ref([])
const error = ref('')

onMounted(async () => {
  try {
    const { list } = normalizePage(await getItems({ page: 1, pageSize: 6 }))
    recentItems.value = list
  } catch {
    error.value = '线索加载失败，请稍后刷新。'
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.home-page { padding-top: 31px; }
.home-hero {
  display: grid;
  grid-template-columns: 43% minmax(0, 1fr);
  min-height: 424px;
  border-radius: 22px;
  overflow: hidden;
  background: #173c31;
  color: #fffdf5;
}
.hero-content { padding: 54px clamp(28px, 4.2vw, 65px) 50px; align-self: center; }
.hero-content h1 {
  color: #fffdf5;
  font-size: clamp(42px, 5vw, 69px);
  line-height: 1.13;
  letter-spacing: -.036em;
  margin: 0;
  font-weight: 800;
}
.hero-content h1 span { color: #d3e4a9; }
.hero-content p { margin: 24px 0 29px; font-size: 15px; line-height: 1.8; color: #e2eadf; }
.hero-actions { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
.hero-primary, .hero-secondary {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  min-height: 48px;
  padding: 0 17px;
  border-radius: 9px;
  font-size: 14px;
  font-weight: 700;
  transition: background .18s ease;
}
.hero-primary { color: #183c30; background: #dbeab7; }
.hero-primary:hover { background: #ebf3d3; }
.hero-secondary { color: #fffdf5; border: 1px solid #719086; }
.hero-secondary:hover { background: #315749; }
.action-arrow { font-size: 12px; }
.hero-photo { min-height: 100%; position: relative; background: #426658; }
.hero-photo img { display: block; width: 100%; height: 100%; inset: 0; position: absolute; object-fit: cover; object-position: 57% 55%; }
.recent-section .section-head { margin: 39px 0 19px; }
.recent-section h2 { font-size: 30px; }
@media (max-width: 960px) {
  .home-hero { grid-template-columns: 49% minmax(0, 1fr); min-height: 382px; }
  .hero-content { padding-block: 38px; }
}
@media (max-width: 640px) {
  .home-page { padding-top: 18px; }
  .home-hero { grid-template-columns: 1fr; min-height: auto; }
  .hero-content { padding: 31px 23px 28px; }
  .hero-content h1 { font-size: 42px; }
  .hero-content p { margin: 16px 0 20px; }
  .hero-photo { min-height: 210px; }
  .recent-section .section-head { margin-top: 28px; }
  .recent-section h2 { font-size: 24px; }
}
</style>
