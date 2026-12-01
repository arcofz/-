<template>
  <article class="item-card" @click="goDetail">
    <div class="cover">
      <el-image v-if="item.imageUrl" :src="item.imageUrl" fit="cover" class="cover-img" lazy>
        <template #error>
          <div class="cover-empty"><el-icon><Picture /></el-icon></div>
        </template>
      </el-image>
      <div v-else class="cover-empty"><el-icon><Picture /></el-icon></div>
      <div class="cover-tags">
        <span class="tag-type">{{ typeText }}</span>
        <span v-if="item.zone === 'student_card'" class="tag-zone">学生卡专区</span>
      </div>
      <span v-if="item.publisherBadge" class="badge-gold">{{ item.publisherBadge }}</span>
    </div>

    <div class="body">
      <div class="topline">
        <span>{{ item.categoryName || categoryName(item.categoryId) || '未分类' }}</span>
        <span class="time">{{ formatTime(item.eventTime) }}</span>
      </div>
      <h3 class="title" :title="item.title">{{ item.title }}</h3>
      <p class="desc">{{ item.description || '暂无描述' }}</p>
      <div class="foot">
        <span class="loc">
          <el-icon><Location /></el-icon>
          {{ item.locationName || locationName(item.locationId) || '未知地点' }}
        </span>
        <span class="metrics">助力 {{ item.bumpCount || 0 }} · 线索 0</span>
      </div>
      <div class="foot foot-end">
        <span class="status-pill" :class="statusClass">{{ statusText }}</span>
        <span v-if="item.aiStatus === 'done'" class="ai-mark">AI 已识别</span>
      </div>
    </div>
  </article>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { Picture, Location } from '@element-plus/icons-vue'
import { categoryName, locationName } from '../constants/options'
import { formatTime } from '../utils/format'

const props = defineProps({
  item: { type: Object, required: true }
})

const router = useRouter()
const goDetail = () => router.push(`/items/${props.item.id}`)

const typeText = computed(() => (props.item.type === 'lost' ? '寻物' : '招领'))
const statusText = computed(() => ({
  pending: '寻找中',
  matched: '已匹配',
  claimed: '认领中',
  completed: '已完成',
  cancelled: '已取消'
}[props.item.status] || '寻找中'))
const statusClass = computed(() => `s-${props.item.status || 'pending'}`)
</script>

<style scoped>
.item-card {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 24px;
  overflow: hidden;
  cursor: pointer;
  transition: transform 0.22s ease, box-shadow 0.22s ease, border-color 0.22s ease;
}

.item-card:hover {
  transform: translateY(-5px);
  border-color: var(--line-strong);
  box-shadow: 0 18px 40px rgba(30, 50, 40, 0.08);
}

.cover {
  position: relative;
  aspect-ratio: 4 / 3;
  background: linear-gradient(135deg, #e9e4d6, #dcd6c6);
  overflow: hidden;
}

.cover-img {
  width: 100%;
  height: 100%;
  display: block;
}

.cover-empty {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #b8b09f;
  font-size: 40px;
}

.cover-tags {
  position: absolute;
  top: 14px;
  left: 14px;
  display: flex;
  gap: 6px;
}

.tag-type,
.tag-zone {
  display: inline-flex;
  align-items: center;
  height: 25px;
  padding: 0 11px;
  border-radius: 999px;
  background: rgba(255, 253, 248, 0.92);
  color: var(--ink);
  font-size: 11px;
  font-weight: 600;
  backdrop-filter: blur(6px);
}

.tag-zone {
  background: rgba(14, 107, 88, 0.9);
  color: #fff;
}

.badge-gold {
  position: absolute;
  top: 14px;
  right: 14px;
  height: 25px;
  display: inline-flex;
  align-items: center;
  padding: 0 11px;
  border-radius: 999px;
  background: rgba(197, 162, 104, 0.94);
  color: #fff;
  font-size: 11px;
  font-weight: 600;
}

.body {
  padding: 17px 20px 18px;
}

.topline {
  display: flex;
  justify-content: space-between;
  color: var(--muted);
  font-size: 12px;
}

.time {
  color: #a3a89f;
  font-size: 11px;
}

.title {
  margin: 7px 0 6px;
  font-size: 19px;
  line-height: 1.4;
  font-family: "Microsoft YaHei", "PingFang SC", sans-serif;
  font-weight: 700;
  color: var(--ink);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.desc {
  margin: 0 0 12px;
  color: var(--muted);
  font-size: 12.5px;
  line-height: 1.65;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 41px;
}

.foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  color: var(--muted);
  font-size: 11.5px;
}

.foot-end {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed var(--line);
}

.loc {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.metrics {
  color: #9aa196;
  white-space: nowrap;
}

.status-pill {
  display: inline-flex;
  align-items: center;
  height: 23px;
  padding: 0 10px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 600;
  background: var(--accent-soft);
  color: var(--accent-dark);
}

.status-pill.s-matched,
.status-pill.s-claimed {
  background: #e8f0f5;
  color: #3b6478;
}

.status-pill.s-completed {
  background: #e8eee4;
  color: #55704b;
}

.status-pill.s-cancelled {
  background: #f1eee8;
  color: #918b80;
}

.ai-mark {
  color: var(--gold);
  font-size: 10.5px;
  letter-spacing: 0.04em;
}
</style>
