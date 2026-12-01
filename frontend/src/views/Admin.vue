<template>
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
      <el-table-column prop="id" label="ID" width="70" />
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
        <el-table-column prop="id" label="ID" width="100" />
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
        <el-table-column prop="id" label="ID" width="100" />
        <el-table-column prop="building" label="楼栋" />
        <el-table-column prop="floor" label="楼层" width="120">
          <template #default="{ row }">{{ row.floor || '-' }}</template>
        </el-table-column>
        <el-table-column prop="parentId" label="上级 ID" width="110">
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
    <el-table v-else v-loading="rankingsLoading" :data="rankings" empty-text="暂无数据">
      <el-table-column type="index" label="排名" width="80" />
      <el-table-column prop="locationName" label="地点" />
      <el-table-column prop="lostCount" label="失物数量" width="140" />
    </el-table>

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
          <el-input v-model="locationDialog.floor" maxlength="16" placeholder="例如 1F，可空" />
        </el-form-item>
        <el-form-item label="上级 ID">
          <el-input-number v-model="locationDialog.parentId" :min="1" controls-position="right" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="locationDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveLocation">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, reactive, watch, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getAdminUsers, getAdminCategories, getAdminLocations, getAdminStats,
  createCategory, updateCategory, deleteCategory,
  createLocation, updateLocation, deleteLocation, updateAdminUser, triggerCleanup
} from '../api/admin'
import { getLostLocationRanking } from '../api/stats'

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

const categoryDialog = reactive({ visible: false, id: null, name: '' })
const locationDialog = reactive({ visible: false, id: null, building: '', floor: '', parentId: null })

const STAT_LABELS = {
  totalUsers: '用户总数',
  totalItems: '物品总数',
  lostCount: '失物数',
  foundCount: '拾物数',
  pendingClaims: '待审核认领',
  totalMatches: '匹配总数',
  confirmedMatches: '已确认匹配',
  completedItems: '已完成交接'
}

const statEntries = computed(() => {
  if (!stats.value) return []
  if (Array.isArray(stats.value)) {
    return stats.value.map((s, i) => ({ key: `stat-${i}`, label: s.label || s.name || `指标${i + 1}`, value: s.value ?? s.count ?? '-' }))
  }
  return Object.entries(stats.value).map(([key, value]) => ({ key, label: STAT_LABELS[key] || key, value }))
})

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
    rankingsLoading.value = true
    try { rankings.value = await getLostLocationRanking() } finally { rankingsLoading.value = false }
  }
}

watch(tab, (name) => {
  if (!loaded.has(name)) {
    loaded.add(name)
    loaders[name]?.()
  }
})

const loaded = new Set()
onMounted(() => {
  loaders.stats()
  loaded.add('stats')
})

const onCleanup = async () => {
  try {
    await ElMessageBox.confirm('将软删除已过期、已完成/已取消超过 7 天的帖子，确定吗？', '清理确认', { type: 'warning' })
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
    await ElMessageBox.confirm(`删除分类「${row.name}」？`, '删除确认', { type: 'warning' })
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
  locationDialog.floor = row?.floor || ''
  locationDialog.parentId = row?.parentId || null
  locationDialog.visible = true
}

const saveLocation = async () => {
  if (!locationDialog.building.trim()) {
    ElMessage.warning('请输入楼栋')
    return
  }
  const payload = {
    building: locationDialog.building.trim(),
    floor: locationDialog.floor.trim() || null,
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
    await ElMessageBox.confirm(`删除地点「${row.building} ${row.floor || ''}」？`, '删除确认', { type: 'warning' })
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
</style>
