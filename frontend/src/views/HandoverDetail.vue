<template>
  <div class="page handover-page">
    <router-link class="text-action back-link" to="/claims">← 返回我的认领</router-link>
    <header class="view-intro"><h1>交接详情</h1></header>
    <el-card v-if="handover" shadow="never" class="detail-card">
      <div class="handover-heading">
        <div><p class="muted">交接物品</p><h2>{{ handover.itemTitle || '物品交接' }}</h2></div>
        <StatusTag dict="itemStatus" value="completed" />
      </div>
      <div class="handover-place"><strong>{{ handover.place }}</strong><span>{{ formatTime(handover.handTime) }}</span></div>
      <el-descriptions :column="1" border>
        <el-descriptions-item label="物品">
          <span v-if="handover.itemTitle">{{ handover.itemTitle }}</span>
          <StatusTag v-if="handover.itemType" dict="itemType" :value="handover.itemType" class="inline-tag" />
        </el-descriptions-item>
        <el-descriptions-item label="发布者">{{ handover.ownerName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="发布者联系方式">{{ handover.ownerContact || '—' }}</el-descriptions-item>
        <el-descriptions-item label="认领人">{{ handover.claimantName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="认领人联系方式">{{ handover.claimantContact || '—' }}</el-descriptions-item>
        <el-descriptions-item label="登记时间">{{ formatTime(handover.createdAt) }}</el-descriptions-item>
      </el-descriptions>
    </el-card>
    <el-empty v-else-if="!loading" :description="errorMsg || '交接记录不存在'" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getHandover } from '../api/handovers'
import { formatTime } from '../utils/format'
import StatusTag from '../components/StatusTag.vue'

const route = useRoute()
const loading = ref(false)
const handover = ref(null)
const errorMsg = ref('')

onMounted(async () => {
  loading.value = true
  try {
    handover.value = await getHandover(route.params.id)
  } catch (e) {
    // api.md §6：非双方/管理员返回 403，给出明确提示
    errorMsg.value = e.code === 403 ? '只有交接双方或管理员可以查看该记录' : ''
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.handover-page { max-width: 970px; }
.back-link { margin-bottom: 18px; }
.detail-card {
  border-radius: var(--radius-lg);
}
.detail-card :deep(.el-card__body) { padding: clamp(18px, 4vw, 32px); }
.handover-heading { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; }
.handover-heading p { margin: 0 0 6px; font-size: 13px; }
.handover-heading h2 { margin: 0; font-size: clamp(20px, 4vw, 27px); }
.handover-place { margin: 18px 0; display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 7px 20px; border-radius: 9px; background: var(--accent-soft); color: var(--accent-dark); padding: 16px; }

.inline-tag {
  margin-left: 6px;
}

</style>
