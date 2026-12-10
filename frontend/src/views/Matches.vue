<template>
  <div class="page matches-page">
    <div class="head view-intro">
      <div><h1>图像匹配推荐</h1><p>相似度用于筛选线索，物品归属仍需核实。</p></div>
      <div class="head-actions">
        <el-button v-if="item?.imageUrl" text :loading="loading" @click="fetchAll">刷新推荐</el-button>
        <el-button text @click="backToList">返回列表</el-button>
      </div>
    </div>

    <el-card v-if="item" shadow="never" class="source-card">
      <div class="source">
        <el-image v-if="item.imageUrl" :src="item.imageUrl" fit="cover" class="match-photo" :alt="item.title" />
        <div>
          <div class="source-meta"><span class="muted">比对物品</span><StatusTag dict="itemType" :value="item.type" /></div>
          <strong class="source-title">{{ item.title }}</strong>
          <p v-if="item.description" class="muted source-description">{{ item.description }}</p>
        </div>
      </div>
    </el-card>

    <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon />
    <div v-loading="loading" class="match-list">
      <el-card v-for="m in matches" :key="m.id" shadow="never" class="match-card">
        <div class="match-row">
          <el-image :src="m.imageUrl" fit="cover" class="match-photo" :alt="m.otherTitle" />
          <div class="score-block">
            <div class="score">{{ Number(m.score).toFixed(1) }}%</div>
            <div class="score-label">图像相似度</div>
          </div>
          <div class="match-main">
            <div class="match-title-row">
              <span class="match-title">{{ m.otherTitle || `物品 #${m.otherId}` }}</span>
              <StatusTag dict="matchStatus" :value="m.status" />
            </div>
            <p class="muted match-desc">{{ m.otherDescription || '' }}</p>
          </div>
          <div class="match-actions">
            <el-button text type="primary" size="small" @click="goDetail(m)">查看物品</el-button>
            <template v-if="canOperate && m.status === 'pending'">
              <el-button type="success" size="small" @click="onAction(m, 'confirm')">确认匹配</el-button>
              <el-button type="danger" size="small" plain @click="onAction(m, 'reject')">拒绝</el-button>
            </template>
          </div>
        </div>
        <el-progress :percentage="Math.min(100, Math.round(m.score))" :stroke-width="8" class="score-bar" :color="scoreColor(m.score)" />
      </el-card>
    </div>

    <el-empty v-if="!loading && !error && matches.length === 0" :description="emptyText" />
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getItem } from '../api/items'
import { getMatches, confirmMatch, rejectMatch } from '../api/matches'
import { useAuthStore } from '../stores/auth'
import StatusTag from '../components/StatusTag.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const item = ref(null)
const matches = ref([])
const loading = ref(false)
const error = ref('')

const canOperate = computed(
  () => auth.isAdmin || (auth.isLoggedIn && item.value?.type === 'lost' && Number(item.value.userId) === Number(auth.user?.id))
)

const backToList = () => router.push('/items')

const emptyText = computed(() => {
  if (!item.value?.imageUrl) return '该物品暂无照片'
  if (item.value.aiStatus === 'pending') return '视觉模型正在比较照片，稍后刷新可查看推荐'
  if (item.value.aiStatus === 'failed') return '照片暂时无法处理，发布者可尝试更换照片'
  return '暂无相似的物品线索'
})

const scoreColor = (score) => (score >= 80 ? '#67c23a' : score >= 60 ? '#e6a23c' : '#909399')

const goDetail = (m) => {
  router.push(`/items/${m.otherId}`)
}

const fetchAll = async () => {
  const itemId = route.params.id
  loading.value = true
  error.value = ''
  try {
    const [itemData, matchList] = await Promise.all([getItem(itemId), getMatches(itemId)])
    if (route.params.id !== itemId) return
    item.value = itemData
    matches.value = matchList
  } catch (e) {
    if (route.params.id === itemId) error.value = e.message || '加载推荐失败，请重试'
  } finally {
    if (route.params.id === itemId) loading.value = false
  }
}

const onAction = (m, action) => {
  const isConfirm = action === 'confirm'
  ElMessageBox.confirm(
    isConfirm ? '确认后双方物品将标记为「已匹配」，并通知对方，确定吗？' : '拒绝后该匹配不再推荐，确定吗？',
    isConfirm ? '确认匹配' : '拒绝匹配',
    { confirmButtonText: isConfirm ? '确认' : '拒绝', cancelButtonText: '取消', type: isConfirm ? 'success' : 'warning' }
  )
    .then(async () => {
      try {
        await (isConfirm ? confirmMatch(m.id) : rejectMatch(m.id))
        ElMessage.success(isConfirm ? '已确认匹配' : '已拒绝')
        fetchAll()
      } catch (e) {
        ElMessage.error(e.message || '操作失败')
      }
    })
    .catch(() => {})
}

watch(() => route.params.id, fetchAll, { immediate: true })
</script>

<style scoped>
.matches-page { max-width: 1110px; }
.source-meta { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; font-size: 12px; }
.source-description { margin: 5px 0 0; line-height: 1.65; overflow-wrap: anywhere; }
.head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
}

.source-card {
  margin-bottom: 16px;
  border-radius: 10px;
}

.source {
  display: flex;
  align-items: center;
  gap: 10px;
}

.source-title {
  font-weight: 600;
}

.match-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.match-card {
  border-radius: 10px;
}

.match-row {
  display: flex;
  gap: 20px;
  align-items: flex-start;
  flex-wrap: wrap;
}

.score-block {
  width: 92px;
  text-align: center;
  flex-shrink: 0;
}

.score {
  font-size: 28px;
  font-weight: 700;
  color: #182c44;
}

.score-label {
  font-size: 12px;
  color: #8a94a3;
}

.match-main {
  flex: 1;
  min-width: 150px;
}

.match-title-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.match-title {
  font-weight: 600;
  font-size: 15px;
}

.match-desc {
  margin: 6px 0;
  font-size: 13px;
}

.match-photo {
  width: 80px;
  height: 80px;
  flex-shrink: 0;
  border-radius: 10px;
}

.match-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.score-bar {
  margin-top: 12px;
}
</style>
