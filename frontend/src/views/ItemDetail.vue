<template>
  <div class="page detail-page">
    <div class="detail-head">
      <router-link class="text-action" to="/items">← 返回寻物招领</router-link>
    </div>

    <div v-loading="loading">
      <div v-if="item" class="detail-grid">
        <div class="visual">
          <el-image v-if="item.imageUrl" :src="item.imageUrl" :alt="item.title" fit="cover" class="cover-img">
            <template #error>
              <div class="cover-empty"><el-icon><Picture /></el-icon></div>
            </template>
          </el-image>
          <div v-else class="cover-empty"><el-icon><Picture /></el-icon></div>
        </div>

        <div class="info">
          <div class="tag-row">
            <span class="chip-type">{{ typeLabel }}</span>
            <span class="chip-status">{{ statusLabel }}</span>
            <span v-if="item.zone === 'student_card'" class="chip-type">学生卡专区</span>
          </div>

          <h1 class="detail-title">{{ item.title }}</h1>
          <p class="detail-desc">{{ item.description || '暂无描述' }}</p>

          <div class="meta-list">
            <div class="meta-row">
              <span>物品类别</span>
              <strong>{{ item.categoryName || categoryName(item.categoryId) || '未分类' }}</strong>
            </div>
            <div class="meta-row">
              <span>地点</span>
              <strong>{{ item.locationName || locationName(item.locationId) || '未知地点' }}</strong>
            </div>
            <div class="meta-row">
              <span>发生时间</span>
              <strong>{{ formatTime(item.eventTime) }}</strong>
            </div>
            <div class="meta-row">
              <span>发布者</span>
              <strong>{{ item.publisherName || '匿名' }}</strong>
            </div>
            <div v-if="auth.isLoggedIn && item.publisherContact" class="meta-row">
              <span>联系方式</span>
              <strong>{{ item.publisherContact }}</strong>
            </div>
            <div class="meta-row">
              <span>发布时间</span>
              <strong>{{ formatTime(item.createdAt) }}</strong>
            </div>
          </div>

          <p v-if="item.aiStatus === 'pending'" class="image-status">视觉模型正在比较照片，推荐稍后更新。</p>
          <p v-else-if="item.aiStatus === 'failed'" class="image-status">照片暂时无法处理。发布者可尝试换一张照片。</p>

          <div class="action-card">
            <div class="btn-row">
              <el-button v-if="!auth.isLoggedIn" class="btn-solid" @click="goLogin">登录后提供线索</el-button>
              <el-button
                v-if="canClaim"
                class="btn-solid"
                :disabled="claimed"
                @click="claimDialogVisible = true"
              >
                {{ claimed ? '已申请' : '我要认领' }}
              </el-button>
              <el-button
                v-if="!isOwner && auth.isLoggedIn"
                class="btn-outline"
                @click="$router.push(`/messages?itemId=${item.id}&userId=${item.userId}`)"
              >
                联系发布者
              </el-button>
              <el-button v-if="isOwner" class="btn-outline" @click="$router.push(`/items/${item.id}/edit`)">
                编辑
              </el-button>
              <el-button v-if="isOwner" class="btn-soft" :loading="bumping" @click="onBump">擦亮</el-button>
              <el-button v-if="item.imageUrl && ['pending', 'matched'].includes(item.status)" class="btn-ghost" @click="$router.push(`/matches/${item.id}`)">图像匹配推荐</el-button>
              <el-button v-if="isOwner" text type="danger" class="delete-link" @click="onDelete">删除</el-button>
            </div>
            <p v-if="item.bumpCount" class="note">已擦亮 {{ item.bumpCount }} 次</p>
          </div>
        </div>
      </div>

      <el-empty v-else-if="!loading" description="物品不存在或已删除" />
    </div>

    <el-dialog v-model="claimDialogVisible" title="提交认领申请" width="480px">
      <p class="muted">请描述能证明物品归属的证据（特征、票据、证件信息等），发布者审核通过后即可交接。</p>
      <el-input v-model="claimEvidence" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="例如：伞柄有蓝色挂绳，是周四下午丢的" />
      <template #footer>
        <el-button @click="claimDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="claimSubmitting" @click="onClaim">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Picture } from '@element-plus/icons-vue'
import { getItem, deleteItem, bumpItem } from '../api/items'
import { createClaim } from '../api/claims'
import { useAuthStore } from '../stores/auth'
import { categoryName, locationName } from '../constants/options'
import { formatTime } from '../utils/format'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const loading = ref(false)
const item = ref(null)
const claimDialogVisible = ref(false)
const claimEvidence = ref('')
const claimSubmitting = ref(false)
const claimed = ref(false)
const bumping = ref(false)

const isOwner = computed(() => auth.user && item.value && Number(item.value.userId) === Number(auth.user.id))
const canClaim = computed(() =>
  !isOwner.value && auth.isLoggedIn && item.value?.type === 'found' &&
  ['pending', 'matched'].includes(item.value.status)
)
const typeLabel = computed(() => (item.value?.type === 'lost' ? '寻物' : '招领'))
const statusLabel = computed(() => ({
  pending: '寻找中', matched: '已匹配', claimed: '认领中', completed: '已完成', cancelled: '已取消'
}[item.value?.status] || '寻找中'))

const fetchDetail = async () => {
  loading.value = true
  item.value = null
  claimed.value = false
  try {
    item.value = await getItem(route.params.id)
    claimed.value = !!item.value.myClaim
  } catch (e) {
    // 404 等错误由空状态兜底
  } finally {
    loading.value = false
  }
}

const goLogin = () => {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

const onBump = async () => {
  bumping.value = true
  try {
    item.value = await bumpItem(item.value.id)
    ElMessage.success('擦亮成功，有效期延长 30 天')
  } catch (e) {
    ElMessage.error(e.message || '擦亮失败')
  } finally {
    bumping.value = false
  }
}

const onDelete = () => {
  ElMessageBox.confirm('删除后无法恢复，确定删除这条信息吗？', '删除确认', {
    confirmButtonText: '删除',
    cancelButtonText: '取消',
    type: 'warning'
  })
    .then(async () => {
      await deleteItem(item.value.id)
      ElMessage.success('已删除')
      router.push('/items')
    })
    .catch(() => {})
}

const onClaim = async () => {
  if (!claimEvidence.value.trim()) {
    ElMessage.warning('请填写认领证据')
    return
  }
  claimSubmitting.value = true
  try {
    await createClaim({ itemId: item.value.id, evidence: claimEvidence.value.trim() })
    claimed.value = true
    ElMessage.success('认领申请已提交，等待发布者审核')
    claimDialogVisible.value = false
    claimEvidence.value = ''
  } catch (e) {
    if (e.code === 409) {
      claimed.value = true
      ElMessage.info(e.message || '你已经提交过认领申请')
    } else {
      ElMessage.error(e.message || '提交失败')
    }
  } finally {
    claimSubmitting.value = false
  }
}

onMounted(fetchDetail)
watch(() => route.params.id, fetchDetail)
</script>

<style scoped>
.detail-page {
  padding-top: 30px;
}

.detail-head { margin-bottom: 22px; }

.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(0, .9fr);
  gap: clamp(24px, 4vw, 50px);
  align-items: start;
}

.visual {
  position: relative;
  border-radius: var(--radius-lg);
  overflow: hidden;
  aspect-ratio: 4 / 3;
  background: var(--bg-deep);
  border: 1px solid var(--line);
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
  font-size: 56px;
}

.tag-row {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 14px;
}

.chip-type,
.chip-status {
  height: 26px;
  display: inline-flex;
  align-items: center;
  padding: 0 12px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
}

.chip-type {
  background: #f6ecda;
  color: #9a7237;
}

.chip-status {
  background: var(--accent-soft);
  color: var(--accent-dark);
}

.info .detail-title {
  font-size: clamp(32px, 3.4vw, 44px);
  line-height: 1.25;
  margin: 0 0 16px;
  color: var(--ink);
}

.detail-desc {
  color: var(--ink-soft);
  font-size: 14px;
  line-height: 1.9;
  margin: 0 0 22px;
  white-space: pre-wrap;
}

.meta-list {
  border-top: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
  padding: 4px 0;
  margin-bottom: 22px;
}

.meta-row {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  padding: 9px 2px;
  font-size: 13px;
}

.meta-row span {
  color: var(--muted);
}

.meta-row strong {
  color: var(--ink);
  font-weight: 500;
  text-align: right;
}

.image-status {
  color: var(--muted);
  font-size: 12px;
  margin: 0 0 18px;
}

.action-card {
  margin-top: 20px;
}

.btn-row {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.btn-row .el-button { margin-left: 0; }

.btn-solid,
.btn-outline,
.btn-soft,
.btn-ghost {
  height: 40px;
  padding: 0 15px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
}

.btn-solid {
  background: var(--accent) !important;
  border-color: var(--accent) !important;
  color: #fff !important;
}

.btn-outline {
  background: transparent !important;
  border: 1px solid var(--line-strong) !important;
  color: var(--ink) !important;
}

.btn-soft {
  background: var(--accent-soft) !important;
  border: none !important;
  color: var(--accent-dark) !important;
}

.btn-ghost {
  background: var(--accent-soft) !important;
  border-color: transparent !important;
  color: var(--accent-dark) !important;
}
.btn-row .el-button:not(:disabled):hover { filter: brightness(.95); }
.btn-solid:disabled { opacity: .65; }

.delete-link {
  margin-left: auto;
  font-size: 12px;
}

.note {
  margin: 12px 0 0;
  color: var(--muted);
  font-size: 10.5px;
}

@media (max-width: 760px) {
  .detail-grid {
    grid-template-columns: 1fr;
    gap: 28px;
  }
}
</style>
