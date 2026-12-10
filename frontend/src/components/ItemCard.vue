<template>
  <router-link :to="`/items/${item.id}`" class="item-card">
    <div class="item-cover">
      <el-image v-if="item.imageUrl" :src="item.imageUrl" :alt="item.title" fit="cover" class="cover-img" loading="lazy">
        <template #error><div class="cover-empty"><el-icon><Picture /></el-icon></div></template>
      </el-image>
      <div v-else class="cover-empty"><el-icon><Picture /></el-icon></div>
      <div class="cover-tags">
        <span class="card-tag" :class="{ lost: item.type === 'lost' }">{{ item.type === 'lost' ? '寻物' : '招领' }}</span>
        <span v-if="item.zone === 'student_card'" class="card-tag">学生卡专区</span>
      </div>
    </div>
    <div class="card-content">
      <div class="card-category">{{ item.categoryName || categoryName(item.categoryId) || '未分类' }}</div>
      <h3 :title="item.title">{{ item.title }}</h3>
      <div class="card-location"><el-icon><Location /></el-icon>{{ item.locationName || locationName(item.locationId) || '未知地点' }}</div>
      <div class="card-footer">
        <StatusTag dict="itemStatus" :value="item.status" />
        <span class="card-time">{{ formatTime(item.eventTime) }}</span>
      </div>
    </div>
  </router-link>
</template>

<script setup>
import { Location, Picture } from '@element-plus/icons-vue'
import { categoryName, locationName } from '../constants/options'
import { formatTime } from '../utils/format'
import StatusTag from './StatusTag.vue'

defineProps({ item: { type: Object, required: true } })
</script>

<style scoped>
.item-card { display: flex; flex-direction: column; }
.item-cover { position: relative; aspect-ratio: 16 / 9; overflow: hidden; background: var(--bg-deep); }
.cover-img, .cover-empty { display: grid; width: 100%; height: 100%; }
.cover-empty { place-items: center; font-size: 36px; color: #6c8275; }
.cover-tags { position: absolute; top: 12px; left: 12px; display: flex; gap: 6px; }
.card-tag { padding: 5px 10px; background: #f8fcf2; border-radius: 6px; color: #214d3c; font-size: 12px; font-weight: 700; }
.card-tag.lost { background: #f6ebd4; color: #6c4c27; }
.card-content { padding: 17px 18px 15px; flex: 1; display: flex; flex-direction: column; }
.card-category { color: var(--muted); font-size: 12px; }
.card-content h3 { font-size: 19px; margin: 5px 0 8px; line-height: 1.45; overflow-wrap: anywhere; }
.card-location { display: flex; align-items: center; gap: 5px; color: var(--muted); font-size: 13px; }
.card-footer { display: flex; align-items: center; justify-content: space-between; gap: 8px; padding-top: 11px; margin-top: 13px; border-top: 1px solid var(--line); }
.card-time { color: var(--muted); font-size: 12px; }
</style>
