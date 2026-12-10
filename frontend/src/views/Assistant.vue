<template>
  <div class="page assistant-page">
    <header class="assistant-heading">
      <h1>找物助手</h1>
      <button v-if="messages.length" type="button" class="text-action restart" :disabled="busy" @click="newChat">
        <el-icon><Plus /></el-icon>新对话
      </button>
    </header>

    <section class="assistant-panel" aria-label="找物助手对话">
      <div ref="log" class="chat-log" role="log" aria-live="polite" aria-label="对话记录">
        <div v-if="!messages.length" class="welcome">
          <BrandMark class="welcome-avatar" />
          <h2>你好{{ auth.user?.name ? `，${auth.user.name}` : '' }}！</h2>
          <p>{{ greeting }}</p>
          <div class="suggestions">
            <button v-for="suggestion in suggestions" :key="suggestion.text" type="button" @click="sendMessage(suggestion.text)">
              <el-icon><component :is="suggestion.icon" /></el-icon>{{ suggestion.text }}<el-icon class="suggestion-arrow"><ArrowRight /></el-icon>
            </button>
          </div>
        </div>

        <template v-else>
          <div class="chat-row assistant-row">
            <BrandMark class="chat-avatar" />
            <div class="bubble">{{ greeting }}</div>
          </div>
          <div v-for="entry in messages" :key="entry.id" class="chat-row" :class="`${entry.role}-row`">
            <BrandMark v-if="entry.role === 'assistant'" class="chat-avatar" />
            <div class="message-content">
              <div class="bubble" :class="{ 'error-bubble': entry.retry }">
                <img v-if="entry.photo" :src="entry.photo" alt="已发送的物品照片" class="sent-photo" />
                <p v-if="entry.text">{{ entry.text }}</p>
                <button v-if="entry.retry" type="button" class="text-action retry" :disabled="busy" @click="ask(entry.retry)">重试</button>
              </div>
              <div v-if="entry.posts?.length" class="post-list">
                <router-link v-for="post in entry.posts" :key="post.id" :to="`/items/${post.id}`" class="post-link">
                  <img v-if="post.imageUrl" :src="post.imageUrl" :alt="post.title" class="post-image" />
                  <span v-else class="post-image placeholder" aria-hidden="true"><el-icon><Picture /></el-icon></span>
                  <div class="post-info">
                    <strong>{{ post.title }}</strong>
                    <span>{{ [post.categoryName, post.locationName, formatTime(post.eventTime)].filter(Boolean).join(' · ') }}</span>
                    <span v-if="post.evidence" class="post-evidence">{{ post.evidence }}</span>
                  </div>
                  <span v-if="post.score != null" class="post-score" aria-label="图像相似度">{{ Number(post.score).toFixed(0) }}%</span>
                  <el-icon class="post-arrow" aria-hidden="true"><ArrowRight /></el-icon>
                </router-link>
              </div>
              <div v-if="entry.actions?.length" class="message-actions">
                <router-link v-for="action in entry.actions" :key="action.path" :to="action.path" class="action-link">
                  打开{{ action.label }}<el-icon><ArrowRight /></el-icon>
                </router-link>
              </div>
            </div>
            <span v-if="entry.role === 'user'" class="chat-avatar user-avatar" aria-hidden="true">{{ userInitial }}</span>
          </div>
          <div v-if="busy" class="chat-row assistant-row" role="status">
            <BrandMark class="chat-avatar" />
            <div class="bubble pending-bubble"><span class="pending-dots" aria-hidden="true"><i></i><i></i><i></i></span>正在查找…</div>
          </div>
        </template>
      </div>

      <form class="composer" aria-label="发送消息" @submit.prevent="sendMessage()">
        <div v-if="attachment" class="attachment">
          <img :src="attachment.url" alt="待发送的照片" />
          <div class="attachment-options">
            <el-select v-model="type" aria-label="照片对应的线索类型" size="small">
              <el-option label="我丢了物品" value="lost" />
              <el-option label="我捡到物品" value="found" />
            </el-select>
            <el-select v-model="categoryId" aria-label="物品分类" placeholder="全部分类" size="small" clearable>
              <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
            </el-select>
          </div>
          <button type="button" aria-label="移除照片" class="icon-control" @click="removeAttachment"><el-icon><Close /></el-icon></button>
        </div>
        <p v-if="inputError" class="input-error" role="alert">{{ inputError }}</p>
        <textarea ref="editor" v-model="draft" maxlength="300" rows="2" aria-label="输入消息"
          placeholder="描述遗失物品，或问问某个功能怎么用…" @keydown.enter="onEnter"></textarea>
        <div class="composer-actions">
          <input ref="fileInput" type="file" accept=".jpg,.jpeg,.png,.gif,.webp" class="file-input" aria-label="选择物品照片" @change="chooseFile" />
          <button type="button" class="attach-button" @click="fileInput?.click()"><el-icon><Camera /></el-icon><span>上传照片</span></button>
          <el-button type="primary" native-type="submit" :disabled="busy || (!draft.trim() && !attachment)" :loading="busy">发送<el-icon><Promotion /></el-icon></el-button>
        </div>
      </form>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { ArrowRight, Camera, Close, Document, Picture, Plus, Promotion, Search, Tickets } from '@element-plus/icons-vue'
import { useRoute } from 'vue-router'
import { sendAssistantMessage } from '../api/assistant'
import { getCategories } from '../api/options'
import BrandMark from '../components/BrandMark.vue'
import { useAuthStore } from '../stores/auth'
import { formatTime } from '../utils/format'

const greeting = '我是找物助手。你可以描述丢失的物品、上传照片，或问我平台功能在哪里、怎么用。'
const suggestions = [
  { icon: Search, text: '我在图书馆丢了一把藏青色折叠伞' },
  { icon: Document, text: '怎么发布失物信息？' },
  { icon: Tickets, text: '在哪里查看认领进度？' }
]
const auth = useAuthStore()
const route = useRoute()
const userInitial = computed(() => Array.from(auth.user?.name || '我')[0])
const log = ref(null)
const editor = ref(null)
const fileInput = ref(null)
const messages = ref([])
const draft = ref('')
const attachment = ref(null)
const type = ref('lost')
const categoryId = ref(null)
const categories = ref([])
const inputError = ref('')
const busy = ref(false)
let sequence = 0
let conversation = 0

onMounted(async () => {
  if (route.query.mode === 'photo') editor.value?.focus()
  try { categories.value = await getCategories() } catch { categories.value = [] }
})

function push(entry) {
  messages.value.push({ id: ++sequence, ...entry })
  nextTick(() => { if (log.value) log.value.scrollTop = log.value.scrollHeight })
}

function removeAttachment() {
  if (attachment.value) URL.revokeObjectURL(attachment.value.url)
  attachment.value = null
  inputError.value = ''
}

function chooseFile(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file) return
  if (!file.size || file.size > 2 * 1024 * 1024 || !/\.(jpe?g|png|gif|webp)$/i.test(file.name)) {
    inputError.value = '请选择 2 MB 以内的 JPG、PNG、GIF 或 WebP 照片。'
    return
  }
  removeAttachment()
  attachment.value = { file, url: URL.createObjectURL(file) }
}

function onEnter(event) {
  if (event.isComposing || event.keyCode === 229 || event.shiftKey || event.ctrlKey || event.altKey || event.metaKey) return
  event.preventDefault()
  sendMessage()
}

function sendMessage(suggestion) {
  const message = (suggestion ?? draft.value).trim()
  if (busy.value || (!message && !attachment.value)) return
  const previousMessage = messages.value.findLast(entry => entry.role === 'user' && entry.text)?.text
  const request = { message, previousMessage, attachment: attachment.value, type: type.value, categoryId: categoryId.value }
  push({ role: 'user', text: message, photo: request.attachment?.url })
  draft.value = ''
  attachment.value = null
  inputError.value = ''
  ask(request)
}

async function ask(request) {
  if (busy.value) return
  const current = conversation
  busy.value = true
  try {
    const reply = await sendAssistantMessage(request)
    if (current === conversation) push({ role: 'assistant', text: reply.message, posts: reply.posts, actions: reply.actions })
  } catch (e) {
    if (current === conversation) push({ role: 'assistant', text: e.message || '发送失败，请稍后重试。', retry: request })
  } finally {
    if (current === conversation) busy.value = false
  }
}

function releasePhotos() {
  removeAttachment()
  for (const entry of messages.value) if (entry.photo) URL.revokeObjectURL(entry.photo)
}

function newChat() {
  conversation++
  busy.value = false
  releasePhotos()
  messages.value = []
  draft.value = ''
  type.value = 'lost'
  categoryId.value = null
  editor.value?.focus()
}
watch(() => auth.user?.id, newChat)
onUnmounted(releasePhotos)
</script>

<style scoped>
.assistant-page { max-width: 1130px; padding-top: 28px; padding-bottom: 27px; }
.assistant-heading { display: flex; align-items: center; justify-content: space-between; margin-bottom: 17px; }
.assistant-heading h1 { margin: 0; font-size: clamp(27px, 4vw, 37px); }
.restart, .retry { border: 0; background: transparent; cursor: pointer; padding: 7px; }
.assistant-panel { height: min(720px, calc(100dvh - 173px)); min-height: 465px; display: flex; flex-direction: column; border: 1px solid var(--line); border-radius: 19px; overflow: hidden; background: var(--surface); }
.chat-log { flex: 1; min-height: 0; overflow-y: auto; padding: clamp(14px, 3.3vw, 32px); }
.welcome { min-height: 100%; display: flex; flex-direction: column; justify-content: center; align-items: center; text-align: center; padding: 12px 0; }
.brand-icon.welcome-avatar { width: 94px; height: 94px; border-radius: 28px; font-size: 54px; }
.welcome h2 { font-size: clamp(25px, 4vw, 34px); margin: 15px 0 6px; }
.welcome p { margin: 0; color: var(--muted); line-height: 1.65; }
.suggestions { display: flex; justify-content: center; flex-wrap: wrap; gap: 8px; margin-top: 23px; }
.suggestions button, .attach-button, .action-link { display: inline-flex; align-items: center; gap: 7px; border: 1px solid var(--line); background: var(--surface); border-radius: 8px; color: var(--accent-dark); font: inherit; font-size: 13px; padding: 9px 11px; cursor: pointer; text-align: left; }
.suggestions button:hover, .attach-button:hover, .action-link:hover { background: var(--accent-soft); border-color: var(--line-strong); }
.suggestion-arrow { font-size: 11px; }
.chat-row { display: flex; align-items: flex-start; gap: 10px; margin-bottom: 16px; }
.user-row { justify-content: flex-end; }
.chat-row .chat-avatar { width: 38px; height: 38px; flex-shrink: 0; border-radius: 11px; }
.user-avatar { display: grid; place-items: center; color: var(--accent-dark); background: #e4eee2; font-weight: 700; }
.message-content { width: fit-content; max-width: min(100% - 48px, 660px); min-width: 0; }
.bubble { padding: 10px 13px; border-radius: 4px 12px 12px 12px; background: var(--surface-soft); color: var(--ink); font-size: 14px; white-space: pre-wrap; overflow-wrap: anywhere; line-height: 1.65; }
.bubble p { margin: 0; }
.user-row .bubble { background: #24634e; color: #fffdf4; border-radius: 12px 4px 12px 12px; }
.error-bubble { background: #fbede6; }
.sent-photo { display: block; max-width: min(205px, 100%); max-height: 132px; object-fit: contain; border-radius: 6px; }
.sent-photo + p { margin-top: 6px; }
.post-list, .message-actions { display: grid; gap: 7px; margin-top: 8px; }
.post-link { display: flex; align-items: center; gap: 10px; border: 1px solid var(--line); padding: 8px; border-radius: 10px; background: var(--surface); }
.post-link:hover { border-color: var(--accent); }
.post-image { width: 66px; height: 49px; flex-shrink: 0; object-fit: cover; border-radius: 6px; }
.placeholder { display: grid; place-items: center; background: var(--surface-soft); color: var(--muted); }
.post-info { min-width: 0; flex: 1; display: grid; gap: 3px; overflow-wrap: anywhere; }
.post-info strong { font-size: 14px; }
.post-info span { font-size: 12px; color: var(--muted); }
.post-info .post-evidence { color: var(--accent-dark); }
.post-score { font-size: 14px; color: var(--accent-dark); font-weight: 700; }
.post-arrow { color: var(--accent); flex-shrink: 0; }
.action-link { width: fit-content; }
.pending-bubble { display: flex; align-items: center; gap: 8px; color: var(--muted); }
.pending-dots { display: inline-flex; gap: 3px; }
.pending-dots i { width: 4px; height: 4px; border-radius: 50%; background: var(--muted); }
.composer { padding: 11px 15px; margin: 0 clamp(8px, 3.3vw, 30px) 15px; border: 1px solid var(--line-strong); border-radius: 12px; background: var(--surface); }
.composer:focus-within { border-color: var(--accent); }
.composer textarea { display: block; width: 100%; min-height: 50px; max-height: 90px; border: 0; outline: 0; resize: vertical; padding: 3px 0; color: var(--ink); background: transparent; font: inherit; font-size: 14px; line-height: 1.55; }
.composer textarea::placeholder { color: var(--muted); }
.composer-actions { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.composer-actions .el-button .el-icon { margin-left: 6px; }
.file-input { display: none; }
.attachment { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.attachment > img { width: 52px; height: 40px; border-radius: 5px; object-fit: cover; }
.attachment-options { display: flex; flex-wrap: wrap; gap: 5px; }
.attachment-options .el-select { width: 111px; }
.icon-control { padding: 4px; border: 0; background: transparent; color: var(--muted); cursor: pointer; }
.input-error { margin: 0 0 6px; color: #974339; font-size: 13px; }
@media (max-width: 560px) {
  .assistant-panel { height: calc(100dvh - 182px); min-height: 460px; }
  .welcome { align-items: flex-start; text-align: left; }
  .brand-icon.welcome-avatar { width: 66px; height: 66px; border-radius: 18px; font-size: 39px; }
  .suggestions { justify-content: flex-start; margin-top: 12px; }
  .suggestion-arrow { display: none; }
  .post-image { width: 46px; height: 41px; }
}
</style>
