<template>
  <div class="page claims-page">
    <header class="view-intro"><h1>我的认领</h1><p>查看申请进度，审核收到的认领并登记交接。</p></header>
    <el-tabs v-model="tab">
      <el-tab-pane label="我发起的认领" name="mine" />
      <el-tab-pane :label="`待我审核 (${reviewCount})`" name="review" />
    </el-tabs>

    <div v-loading="loading" class="claim-list">
      <article v-for="row in visibleList" :key="row.id" class="claim-card">
        <div class="claim-top">
          <div>
            <div class="claim-tags"><StatusTag dict="itemType" :value="row.itemType" /><StatusTag dict="claimStatus" :value="row.status" /></div>
            <h2>{{ row.itemTitle }}</h2>
            <p class="claim-meta">{{ tab === 'mine' ? `发布者 ${row.ownerName}` : `申请人 ${row.claimantName}` }} · {{ formatTime(row.createdAt) }}</p>
          </div>
          <div class="claim-actions">
          <template v-if="tab === 'review' && row.status === 'pending'">
              <el-button type="primary" @click="openApprove(row)">通过</el-button>
              <el-button plain @click="onReject(row)">驳回</el-button>
          </template>
          <template v-else-if="tab === 'review' && row.status === 'approved' && !row.handoverId">
            <el-button type="primary" @click="openHandover(row)">登记交接</el-button>
          </template>
          <template v-else>
            <el-button
              v-if="row.handoverId"
              type="primary"
              plain
              @click="$router.push(`/handovers/${row.handoverId}`)"
            >
              交接详情
            </el-button>
          </template>
          </div>
        </div>
        <div class="claim-evidence"><strong>认领证据</strong><p>{{ row.evidence || '—' }}</p></div>
      </article>
      <el-empty v-if="!loading && !visibleList.length" description="暂无认领记录" />
    </div>

    <!-- 审核通过：确认 + 可选的交接信息 -->
    <el-dialog v-model="approveVisible" title="通过认领申请" width="480px">
      <p class="muted">通过后系统会通知申请人。若已约定交接，可同时登记交接信息，物品将标记为「已完成」。</p>
      <el-form label-width="90px">
        <el-form-item label="交接时间">
          <el-date-picker v-model="approveForm.handTime" type="datetime" placeholder="选填，先通过后再登记" style="width: 100%" value-format="YYYY-MM-DDTHH:mm:ss+08:00" />
        </el-form-item>
        <el-form-item label="交接地点">
          <el-input v-model="approveForm.place" placeholder="选填，例如：图书馆一楼服务台" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="approveVisible = false">取消</el-button>
        <el-button type="primary" :loading="acting" @click="onApprove">确认通过</el-button>
      </template>
    </el-dialog>

    <!-- 单独登记交接 -->
    <el-dialog v-model="handoverVisible" title="登记交接" width="480px">
      <el-form label-width="90px">
        <el-form-item label="交接时间" required>
          <el-date-picker v-model="handoverForm.handTime" type="datetime" placeholder="实际交接时间" style="width: 100%" value-format="YYYY-MM-DDTHH:mm:ss+08:00" />
        </el-form-item>
        <el-form-item label="交接地点" required>
          <el-input v-model="handoverForm.place" placeholder="例如：图书馆一楼服务台" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handoverVisible = false">取消</el-button>
        <el-button type="primary" :loading="acting" @click="onHandover">登记</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMyClaims, approveClaim, rejectClaim } from '../api/claims'
import { createHandover } from '../api/handovers'
import { useAuthStore } from '../stores/auth'
import { formatTime } from '../utils/format'
import StatusTag from '../components/StatusTag.vue'

const auth = useAuthStore()

const tab = ref('mine')
const loading = ref(false)
const allClaims = ref([])
const acting = ref(false)

const approveVisible = ref(false)
const handoverVisible = ref(false)
const currentRow = ref(null)
const approveForm = reactive({ handTime: '', place: '' })
const handoverForm = reactive({ handTime: '', place: '' })

// 我发起的：我是申请人；待我审核：我是物品发布者
const mineClaims = computed(() => allClaims.value.filter((c) => Number(c.claimantId) === Number(auth.user?.id)))
const reviewClaims = computed(() => allClaims.value.filter((c) => Number(c.ownerId) === Number(auth.user?.id)))
const reviewCount = computed(() => reviewClaims.value.filter((c) => c.status === 'pending').length)
const visibleList = computed(() => (tab.value === 'mine' ? mineClaims.value : reviewClaims.value))

const fetchClaims = async () => {
  loading.value = true
  try {
    allClaims.value = await getMyClaims()
  } finally {
    loading.value = false
  }
}

const openApprove = (row) => {
  currentRow.value = row
  approveForm.handTime = ''
  approveForm.place = ''
  approveVisible.value = true
}

const onApprove = async () => {
  const hasTime = !!approveForm.handTime
  const hasPlace = !!approveForm.place.trim()
  if (hasTime !== hasPlace) {
    ElMessage.warning('交接时间和地点需要同时填写，或都不填写')
    return
  }
  acting.value = true
  try {
    // api.md §3：handTime/place 随 approve 一次提交，后端单事务完成通过+交接，不再单独调 handovers
    await approveClaim(currentRow.value.id, {
      handTime: hasTime ? approveForm.handTime : undefined,
      place: hasPlace ? approveForm.place.trim() : undefined
    })
    ElMessage.success(hasTime && hasPlace ? '已通过并登记交接' : '已通过')
    approveVisible.value = false
    fetchClaims()
  } catch (e) {
    ElMessage.error(e.message || '操作失败')
  } finally {
    acting.value = false
  }
}

const onReject = (row) => {
  ElMessageBox.prompt('请填写驳回理由，申请人会收到通知', '驳回认领', {
    confirmButtonText: '驳回',
    cancelButtonText: '取消',
    type: 'warning',
    inputType: 'textarea',
    inputPlaceholder: '例如：证据不足以证明物品归属',
    inputValidator: (v) => (v && v.trim() ? true : '请填写驳回理由')
  })
    .then(async ({ value }) => {
      try {
        await rejectClaim(row.id, value.trim())
        ElMessage.success('已驳回')
        fetchClaims()
      } catch (e) {
        ElMessage.error(e.message || '操作失败')
      }
    })
    .catch(() => {})
}

const openHandover = (row) => {
  currentRow.value = row
  handoverForm.handTime = ''
  handoverForm.place = ''
  handoverVisible.value = true
}

const onHandover = async () => {
  if (!handoverForm.handTime || !handoverForm.place) {
    ElMessage.warning('请填写交接时间和地点')
    return
  }
  acting.value = true
  try {
    await createHandover({ claimId: currentRow.value.id, handTime: handoverForm.handTime, place: handoverForm.place })
    ElMessage.success('交接已登记，物品已归档')
    handoverVisible.value = false
    fetchClaims()
  } catch (e) {
    ElMessage.error(e.message || '登记失败')
  } finally {
    acting.value = false
  }
}

onMounted(fetchClaims)
</script>

<style scoped>
.claims-page { max-width: 1100px; }
.claim-list { display: grid; gap: 15px; min-height: 4px; }
.claim-card { background: var(--surface); border: 1px solid var(--line); border-radius: var(--radius-md); padding: clamp(16px, 3vw, 24px); }
.claim-top { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 13px; }
.claim-tags { display: flex; gap: 6px; margin-bottom: 8px; }
.claim-top h2 { font-size: 20px; margin: 0; overflow-wrap: anywhere; }
.claim-meta { color: var(--muted); font-size: 13px; margin: 6px 0 0; }
.claim-actions { display: flex; gap: 8px; flex-wrap: wrap; }
.claim-actions .el-button { margin-left: 0; }
.claim-evidence { margin-top: 16px; padding: 13px 15px; border-radius: 8px; background: var(--surface-soft); }
.claim-evidence strong { color: var(--ink-soft); font-size: 13px; }
.claim-evidence p { margin: 5px 0 0; color: var(--ink); line-height: 1.65; white-space: pre-wrap; overflow-wrap: anywhere; }
.muted {
  font-size: 13px;
}
</style>
