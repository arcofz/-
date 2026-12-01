<template>
  <div class="page chat-page">
    <h1>消息</h1>
    <div class="chat-layout">
      <el-card shadow="never" class="conv-card">
        <div class="conv-head">
          <span>会话</span>
          <el-button text @click="loadConversations">刷新</el-button>
        </div>
        <div v-if="conversations.length === 0" class="muted empty-tip">暂无会话</div>
        <div
          v-for="c in conversations"
          :key="c.itemId + ':' + c.otherUserId"
          class="conv-item"
          :class="{ active: active && active.itemId === c.itemId && active.otherUserId === c.otherUserId }"
          @click="openConversation(c)"
        >
          <div class="conv-main">
            <div class="conv-title">{{ c.itemTitle }}</div>
            <div class="conv-sub">{{ c.otherName }} · {{ c.lastContent }}</div>
          </div>
          <el-badge v-if="c.unread > 0" :value="c.unread" />
        </div>
      </el-card>

      <el-card shadow="never" class="thread-card">
        <template v-if="active">
          <div class="thread-head">
            <span>{{ active.itemTitle }}</span>
            <span class="muted">与 {{ active.otherName }}</span>
          </div>
          <div ref="scrollRef" class="messages">
            <div v-for="m in messages" :key="m.id" class="msg" :class="{ mine: m.senderId === auth.user?.id }">
              <div class="bubble">{{ m.content }}</div>
              <div class="time">{{ formatTime(m.createdAt) }}</div>
            </div>
            <el-empty v-if="messages.length === 0" description="还没有消息，打个招呼吧" />
          </div>
          <div class="send-row">
            <el-input v-model="draft" placeholder="输入消息" maxlength="1000" @keyup.enter="onSend" />
            <el-button type="primary" :loading="sending" @click="onSend">发送</el-button>
          </div>
        </template>
        <el-empty v-else description="选择一个会话开始聊天" />
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getItem } from '../api/items'
import { getConversations, getMessages, sendMessage, markMessagesRead } from '../api/messages'
import { useAuthStore } from '../stores/auth'
import { formatTime } from '../utils/format'

const route = useRoute()
const auth = useAuthStore()
const conversations = ref([])
const active = ref(null)
const messages = ref([])
const draft = ref('')
const sending = ref(false)
const scrollRef = ref(null)
let pollTimer = null

const scrollBottom = async () => {
  await nextTick()
  if (scrollRef.value) scrollRef.value.scrollTop = scrollRef.value.scrollHeight
}

const loadConversations = async () => {
  try {
    conversations.value = await getConversations()
  } catch (e) {
    ElMessage.error(e.message || '会话加载失败')
  }
}

const loadMessages = async (markRead = true) => {
  if (!active.value) return
  try {
    messages.value = await getMessages(active.value.itemId, active.value.otherUserId)
    if (markRead) await markMessagesRead(active.value.itemId, active.value.otherUserId)
    await scrollBottom()
  } catch (e) {
    ElMessage.error(e.message || '消息加载失败')
  }
}

const openConversation = async (conv) => {
  active.value = conv
  await loadMessages()
  loadConversations()
}

const onSend = async () => {
  const content = draft.value.trim()
  if (!content || !active.value) return
  sending.value = true
  try {
    await sendMessage({ itemId: active.value.itemId, receiverId: active.value.otherUserId, content })
    draft.value = ''
    await loadMessages(false)
    loadConversations()
  } catch (e) {
    ElMessage.error(e.message || '发送失败')
  } finally {
    sending.value = false
  }
}

const openFromQuery = async () => {
  const itemId = Number(route.query.itemId)
  const otherUserId = Number(route.query.userId)
  if (!itemId || !otherUserId) return
  try {
    const item = await getItem(itemId)
    active.value = {
      itemId,
      itemTitle: item.title,
      otherUserId,
      otherName: item.publisherName || '发布者',
      lastContent: '',
      unread: 0
    }
    await loadMessages()
  } catch (e) {
    ElMessage.error(e.message || '无法打开会话')
  }
}

onMounted(async () => {
  await loadConversations()
  await openFromQuery()
  pollTimer = setInterval(() => {
    if (active.value) loadMessages(false)
    loadConversations()
  }, 5000)
})

onUnmounted(() => {
  if (pollTimer) clearInterval(pollTimer)
})
</script>

<style scoped>
.chat-layout {
  display: grid;
  grid-template-columns: 300px 1fr;
  gap: 16px;
  align-items: start;
}
.conv-card,
.thread-card {
  border-radius: 10px;
}
.conv-head,
.thread-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
  font-weight: 600;
}
.conv-item {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  padding: 10px;
  border-radius: 8px;
  cursor: pointer;
}
.conv-item:hover {
  background: #f4f6f8;
}
.conv-item.active {
  background: #eef5ff;
}
.conv-main {
  min-width: 0;
}
.conv-title {
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.conv-sub {
  color: #8a94a3;
  font-size: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.empty-tip {
  padding: 20px 0;
  text-align: center;
  font-size: 13px;
}
.messages {
  height: 420px;
  overflow-y: auto;
  padding: 8px;
  background: #f8fafc;
  border-radius: 8px;
}
.msg {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  margin-bottom: 10px;
}
.msg.mine {
  align-items: flex-end;
}
.bubble {
  max-width: 70%;
  padding: 8px 12px;
  border-radius: 10px;
  background: #fff;
  border: 1px solid #e5eaf0;
  white-space: pre-wrap;
  word-break: break-word;
}
.msg.mine .bubble {
  background: #2a9d8f;
  color: #fff;
  border-color: #2a9d8f;
}
.time {
  font-size: 11px;
  color: #9aa4ae;
  margin-top: 3px;
}
.send-row {
  display: flex;
  gap: 8px;
  margin-top: 12px;
}
@media (max-width: 800px) {
  .chat-layout {
    grid-template-columns: 1fr;
  }
}
</style>
