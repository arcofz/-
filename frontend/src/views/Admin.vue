<template>
  <el-config-provider :locale="zhCn">
  <div class="page">
    <h1>后台管理</h1>
    <el-tabs v-model="tab">
      <el-tab-pane label="统计" name="stats" />
      <el-tab-pane label="用户" name="users" />
      <el-tab-pane label="分类" name="categories" />
      <el-tab-pane label="地点" name="locations" />
      <el-tab-pane label="地点排行" name="rankings" />
    </el-tabs>

    <!-- 统计 -->
    <div v-if="tab === 'stats'" v-loading="statsLoading">
      <div class="toolbar">
        <el-button type="danger" plain @click="onCleanup">立即清理过期帖子</el-button>
      </div>
      <el-row :gutter="16" class="stats-row">
        <el-col v-for="(entry, index) in statEntries" :key="entry.key" :xs="12" :sm="8" :md="6">
          <el-card shadow="hover" class="stat-card" :class="`tone-${index % 4}`">
            <div class="stat-label">{{ entry.label }}</div>
            <div class="stat-value">{{ entry.value }}</div>
          </el-card>
        </el-col>
      </el-row>
    </div>

    <!-- 用户 -->
    <el-table v-else-if="tab === 'users'" v-loading="usersLoading" :data="users" empty-text="暂无用户">
      <el-table-column prop="id" label="编号" width="70" />
      <el-table-column prop="studentNo" label="学号" width="130" />
      <el-table-column prop="name" label="姓名" width="110" />
      <el-table-column label="角色" width="130">
        <template #default="{ row }">
          <el-select v-model="row.role" size="small" @change="onUpdateUser(row)">
            <el-option label="学生" value="student" />
            <el-option label="管理员" value="admin" />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column prop="studentCardNo" label="学生卡号" width="140">
        <template #default="{ row }">{{ row.studentCardNo || '-' }}</template>
      </el-table-column>
      <el-table-column label="学生认证" width="110">
        <template #default="{ row }">
          <el-switch v-model="row.studentVerified" @change="onUpdateUser(row)" />
        </template>
      </el-table-column>
      <el-table-column prop="contact" label="联系方式" min-width="140" />
    </el-table>

    <!-- 分类 -->
    <div v-else-if="tab === 'categories'">
      <div class="toolbar">
        <el-button type="primary" @click="openCategory()">新增分类</el-button>
      </div>
      <el-table v-loading="categoriesLoading" :data="categories" empty-text="暂无分类">
        <el-table-column prop="id" label="编号" width="100" />
        <el-table-column prop="name" label="分类名" />
        <el-table-column label="操作" width="160">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click="openCategory(row)">编辑</el-button>
            <el-button size="small" text type="danger" @click="onDeleteCategory(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 地点 -->
    <div v-else-if="tab === 'locations'">
      <div class="toolbar">
        <el-button type="primary" @click="openLocation()">新增地点</el-button>
      </div>
      <el-table v-loading="locationsLoading" :data="locations" empty-text="暂无地点">
        <el-table-column prop="id" label="编号" width="100" />
        <el-table-column prop="building" label="楼栋" />
        <el-table-column prop="floor" label="楼层" width="120">
          <template #default="{ row }">{{ formatFloor(row.floor) || '—' }}</template>
        </el-table-column>
        <el-table-column prop="parentId" label="上级地点编号" width="130">
          <template #default="{ row }">{{ row.parentId || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click="openLocation(row)">编辑</el-button>
            <el-button size="small" text type="danger" @click="onDeleteLocation(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 地点排行 -->
    <section v-else aria-label="地点排行">
      <div class="toolbar ranking-toolbar">
        <el-radio-group v-model="rankBy" aria-label="按数量排序">
          <el-radio-button value="totalCount">全部帖子</el-radio-button>
          <el-radio-button value="lostCount">仅寻物帖</el-radio-button>
          <el-radio-button value="foundCount">仅招领帖</el-radio-button>
        </el-radio-group>
        <p>统计有地点且尚未删除的帖子，包含已完成记录。</p>
      </div>
      <el-table v-loading="rankingsLoading" :data="rankedLocations" row-key="locationId" empty-text="暂无符合条件的地点">
        <el-table-column prop="rank" label="排名" width="76" />
        <el-table-column label="地点" min-width="130">
          <template #default="{ row }">{{ [row.building, formatFloor(row.floor)].filter(Boolean).join(' ') }}</template>
        </el-table-column>
        <el-table-column prop="totalCount" label="帖子总数" width="108" />
        <el-table-column prop="lostCount" label="寻物帖" width="94" />
        <el-table-column prop="foundCount" label="招领帖" width="94" />
      </el-table>
    </section>

    <!-- 分类弹窗 -->
    <el-dialog v-model="categoryDialog.visible" :title="categoryDialog.id ? '编辑分类' : '新增分类'" width="420px">
      <el-form label-width="70px">
        <el-form-item label="分类名">
          <el-input v-model="categoryDialog.name" maxlength="64" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="categoryDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveCategory">保存</el-button>
      </template>
    </el-dialog>

    <!-- 地点弹窗 -->
    <el-dialog v-model="locationDialog.visible" :title="locationDialog.id ? '编辑地点' : '新增地点'" width="460px">
      <el-form label-width="80px">
        <el-form-item label="楼栋">
          <el-input v-model="locationDialog.building" maxlength="64" />
        </el-form-item>
        <el-form-item label="楼层">
          <el-input v-model="locationDialog.floor" maxlength="16" placeholder="例如一层，可不填" />
        </el-form-item>
        <el-form-item label="上级地点编号" label-width="114px">
          <el-input-number v-model="locationDialog.parentId" :min="1" controls-position="right" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="locationDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveLocation">保存</el-button>
      </template>
    </el-dialog>
  </div>
  </el-config-provider>
</template>

<script setup>
import { ref, computed, reactive, watch, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import {
  getAdminUsers, getAdminCategories, getAdminLocations, getAdminStats, getAdminLocationRanking,
  createCategory, updateCategory, deleteCategory,
  createLocation, updateLocation, deleteLocation, updateAdminUser, triggerCleanup
} from '../api/admin'

const tab = ref('stats')
const stats = ref(null)
const statsLoading = ref(false)
const users = ref([])
const usersLoading = ref(false)
const categories = ref([])
const categoriesLoading = ref(false)
const locations = ref([])
const locationsLoading = ref(false)
const rankings = ref([])
const rankingsLoading = ref(false)
const rankBy = ref('totalCount')

const categoryDialog = reactive({ visible: false, id: null, name: '' })
const locationDialog = reactive({ visible: false, id: null, building: '', floor: '', parentId: null })

const STAT_LABELS = {
  userCount: '用户总数',
  itemCount: '帖子总数',
  lostCount: '寻物帖数',
  foundCount: '招领帖数',
  pendingItemCount: '待处理帖子',
  completedItemCount: '已完成帖子',
  matchCount: '匹配总数',
  claimCount: '认领申请数',
  pendingClaimCount: '待审核认领',
  totalUsers: '用户总数',
  totalItems: '帖子总数',
  pendingClaims: '待审核认领',
  totalMatches: '匹配总数',
  confirmedMatches: '已确认匹配',
  completedItems: '已完成交接'
}

const CONFIRM_OPTIONS = { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' }

const statEntries = computed(() => {
  if (!stats.value) return []
  if (Array.isArray(stats.value)) {
    return stats.value.map((s, i) => {
      const name = s.label || s.name
      return { key: `stat-${i}`, label: STAT_LABELS[name] || (/\p{Script=Han}/u.test(name || '') ? name : `指标 ${i + 1}`), value: s.value ?? s.count ?? '—' }
    })
  }
  return Object.entries(stats.value).map(([key, value], i) => ({ key, label: STAT_LABELS[key] || `指标 ${i + 1}`, value }))
})

const rankedLocations = computed(() => {
  const key = rankBy.value
  const rows = rankings.value.filter(row => row[key] > 0)
    .sort((a, b) => b[key] - a[key] || a.locationId - b.locationId)
  let rank = 0
  return rows.map((row, index) => {
    if (index === 0 || row[key] !== rows[index - 1][key]) rank = index + 1
    return { ...row, rank }
  })
})

function formatFloor(floor) {
  return (floor || '').trim().replace(/^(\d+)\s*F$/i, '$1 层').replace(/^B\s*(\d+)$/i, '地下 $1 层')
}

const loaders = {
  stats: async () => {
    statsLoading.value = true
    try { stats.value = await getAdminStats() } finally { statsLoading.value = false }
  },
  users: async () => {
    usersLoading.value = true
    try { users.value = await getAdminUsers() } finally { usersLoading.value = false }
  },
  categories: async () => {
    categoriesLoading.value = true
    try { categories.value = await getAdminCategories() } finally { categoriesLoading.value = false }
  },
  locations: async () => {
    locationsLoading.value = true
    try { locations.value = await getAdminLocations() } finally { locationsLoading.value = false }
  },
  rankings: async () => {
    if (rankingsLoading.value) return
    rankingsLoading.value = true
    try {
      rankings.value = await getAdminLocationRanking()
    } catch {
      ElMessage.error('地点排行加载失败，请稍后重试。')
    } finally {
      rankingsLoading.value = false
    }
  }
}

watch(tab, (name) => {
  if (name === 'rankings' || name === 'stats') {
    loaders[name]()
    return
  }
  if (!loaded.has(name)) {
    loaded.add(name)
    loaders[name]?.()
  }
})

const loaded = new Set()
onMounted(() => {
  loaders.stats()
})

const onCleanup = async () => {
  try {
    await ElMessageBox.confirm('将软删除已过期、已完成/已取消超过 7 天的帖子，确定吗？', '清理确认', CONFIRM_OPTIONS)
    const data = await triggerCleanup()
    ElMessage.success(`已清理 ${data?.deleted || 0} 条`)
    loaders.stats()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error(e.message || '清理失败')
  }
}

const onUpdateUser = async (row) => {
  try {
    await updateAdminUser(row.id, { role: row.role, studentVerified: row.studentVerified })
    ElMessage.success('用户已更新')
  } catch (e) {
    ElMessage.error(e.message || '更新失败')
    loaders.users()
  }
}

const openCategory = (row = null) => {
  categoryDialog.id = row?.id || null
  categoryDialog.name = row?.name || ''
  categoryDialog.visible = true
}

const saveCategory = async () => {
  if (!categoryDialog.name.trim()) {
    ElMessage.warning('请输入分类名')
    return
  }
  try {
    if (categoryDialog.id) {
      await updateCategory(categoryDialog.id, { name: categoryDialog.name.trim() })
    } else {
      await createCategory({ name: categoryDialog.name.trim() })
    }
    ElMessage.success('已保存')
    categoryDialog.visible = false
    loaders.categories()
  } catch (e) {
    ElMessage.error(e.message || '保存失败')
  }
}

const onDeleteCategory = async (row) => {
  try {
    await ElMessageBox.confirm(`删除分类「${row.name}」？`, '删除确认', CONFIRM_OPTIONS)
    await deleteCategory(row.id)
    ElMessage.success('已删除')
    loaders.categories()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error(e.message || '删除失败')
  }
}

const openLocation = (row = null) => {
  locationDialog.id = row?.id || null
  locationDialog.building = row?.building || ''
  locationDialog.floor = formatFloor(row?.floor)
  locationDialog.parentId = row?.parentId || null
  locationDialog.visible = true
}

const saveLocation = async () => {
  if (!locationDialog.building.trim()) {
    ElMessage.warning('请输入楼栋')
    return
  }
  const enteredFloor = locationDialog.floor.trim()
  const originalFloor = locations.value.find(row => row.id === locationDialog.id)?.floor
  const payload = {
    building: locationDialog.building.trim(),
    floor: (enteredFloor === formatFloor(originalFloor) ? originalFloor : enteredFloor) || null,
    parentId: locationDialog.parentId || null
  }
  try {
    if (locationDialog.id) {
      await updateLocation(locationDialog.id, payload)
    } else {
      await createLocation(payload)
    }
    ElMessage.success('已保存')
    locationDialog.visible = false
    loaders.locations()
  } catch (e) {
    ElMessage.error(e.message || '保存失败')
  }
}

const onDeleteLocation = async (row) => {
  try {
    await ElMessageBox.confirm(`删除地点「${[row.building, formatFloor(row.floor)].filter(Boolean).join(' ')}」？`, '删除确认', CONFIRM_OPTIONS)
    await deleteLocation(row.id)
    ElMessage.success('已删除')
    loaders.locations()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error(e.message || '删除失败')
  }
}
</script>

<style scoped>
.stats-row { margin-bottom: 20px; }
.stat-card { margin-bottom: 16px; text-align: center; border-radius: 10px; }
.stat-label { font-size: 13px; color: #8a94a3; }
.stat-value { font-size: 30px; font-weight: 700; color: #182c44; margin-top: 6px; }
.tone-0 .stat-value { color: #3b82f6; }
.tone-1 .stat-value { color: #10b981; }
.tone-2 .stat-value { color: #f59e0b; }
.tone-3 .stat-value { color: #8b5cf6; }
.toolbar { margin-bottom: 12px; }
.ranking-toolbar { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 7px 16px; }
.ranking-toolbar p { margin: 0; color: var(--muted); font-size: 13px; }
</style>
