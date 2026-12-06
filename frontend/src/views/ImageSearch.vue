<template>
  <div class="page">
    <div class="search-head">
      <h1>以图查找</h1>
      <router-link class="muted" to="/items">返回失物列表</router-link>
    </div>
    <el-card shadow="never" class="query-card">
      <el-form label-position="top" @submit.prevent="search">
        <div class="fields">
          <el-form-item label="线索类型">
            <el-radio-group v-model="type" :disabled="loading">
              <el-radio-button value="lost">我丢了物品</el-radio-button>
              <el-radio-button value="found">我捡到物品</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="物品分类（可选）">
            <el-select v-model="categoryId" placeholder="全部分类" clearable :disabled="loading">
              <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
            </el-select>
          </el-form-item>
        </div>
        <label for="query-photo" class="photo-label">物品照片</label>
        <div class="photo-field">
          <img v-if="preview" :src="preview" alt="查询照片预览" class="thumbnail" />
          <div>
            <input
              id="query-photo" type="file" accept=".jpg,.jpeg,.png,.gif,.webp"
              aria-describedby="photo-help" :disabled="loading" @change="selectPhoto"
            />
            <p id="photo-help" class="muted photo-help">JPG、PNG、GIF 或 WebP，最大 2 MB。查询时会将照片发送给 SiliconFlow 进行比较。</p>
          </div>
        </div>
        <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon class="query-error" />
        <el-button type="primary" native-type="submit" :loading="loading" :disabled="!photo">
          查找相似物品
        </el-button>
      </el-form>
    </el-card>

    <section v-if="results !== null" aria-label="查询结果" v-loading="loading">
      <el-empty v-if="results.length === 0" description="暂无相似的物品线索" />
      <div v-else class="results">
        <el-card v-for="result in results" :key="result.otherId" shadow="never" class="result-card">
          <router-link :to="`/items/${result.otherId}`" class="result-link">
            <el-image :src="result.imageUrl" fit="cover" class="thumbnail"
              :alt="result.otherTitle" />
            <div class="result-info">
              <div class="result-title">
                <strong>{{ result.otherTitle }}</strong>
                <StatusTag dict="itemType" :value="result.otherType" />
              </div>
              <p class="muted">{{ [result.categoryName, result.locationName].filter(Boolean).join(' · ') }}</p>
              <p v-if="result.otherDescription" class="description">{{ result.otherDescription }}</p>
            </div>
            <strong class="similarity">{{ Number(result.score).toFixed(1) }}%</strong>
          </router-link>
        </el-card>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, ref, watch } from 'vue'
import { searchByImage } from '../api/matches'
import { getCategories } from '../api/options'
import StatusTag from '../components/StatusTag.vue'

const type = ref('lost')
const categoryId = ref(null)
const categories = ref([])
const photo = ref(null)
const preview = ref('')
const error = ref('')
const loading = ref(false)
const results = ref(null)

const clearPreview = () => {
  if (preview.value) URL.revokeObjectURL(preview.value)
  preview.value = ''
}

const selectPhoto = (event) => {
  clearPreview()
  const file = event.target.files[0]
  photo.value = null
  results.value = null
  error.value = ''
  if (!file) return
  if (!file.size || file.size > 2 * 1024 * 1024) {
    error.value = '请选择 2 MB 以内的图片'
    event.target.value = ''
    return
  }
  photo.value = file
  preview.value = URL.createObjectURL(file)
}

const search = async () => {
  if (!photo.value || loading.value) return
  error.value = ''
  loading.value = true
  try {
    results.value = await searchByImage(photo.value, type.value, categoryId.value)
  } catch (e) {
    results.value = null
    error.value = e.message || '查询失败，请重试'
  } finally {
    loading.value = false
  }
}

watch([type, categoryId], () => {
  results.value = null
  error.value = ''
})

onMounted(async () => {
  try {
    categories.value = await getCategories()
  } catch {
    // 分类为可选条件，接口异常时仍可按图片查找。
  }
})
onUnmounted(clearPreview)
</script>

<style scoped>
.search-head,
.fields,
.photo-field,
.result-link,
.result-title {
  display: flex;
  align-items: center;
  gap: 14px;
}

.search-head {
  justify-content: space-between;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.search-head h1 {
  margin: 0;
}

.query-card,
.result-card {
  border-color: var(--line);
  border-radius: 16px;
}

.query-card {
  margin-bottom: 20px;
}

.fields {
  align-items: flex-start;
  flex-wrap: wrap;
}

.fields .el-select {
  width: 200px;
}

.photo-label {
  display: block;
  margin-bottom: 8px;
  color: var(--ink-soft);
}

.photo-field {
  align-items: flex-start;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.photo-help,
.result-info p {
  margin: 6px 0 0;
}

.thumbnail {
  width: 84px;
  height: 84px;
  object-fit: cover;
  border-radius: 10px;
  flex-shrink: 0;
}

.query-error {
  margin-bottom: 12px;
}

.results {
  display: grid;
  gap: 12px;
}

.result-link {
  color: inherit;
  text-decoration: none;
}

.result-title {
  flex-wrap: wrap;
  gap: 6px;
}

.result-info {
  flex: 1;
  min-width: 0;
}

.description {
  overflow-wrap: anywhere;
}

.similarity {
  color: var(--ink);
  flex-shrink: 0;
}

@media (max-width: 520px) {
  .result-link {
    align-items: flex-start;
    gap: 10px;
  }

  .thumbnail {
    width: 60px;
    height: 60px;
  }
}
</style>
