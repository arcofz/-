import http from './http'

// GET /messages/conversations 会话列表
export function getConversations() {
  return http.get('/messages/conversations')
}

// GET /messages?itemId=&otherUserId= 聊天记录
export function getMessages(itemId, otherUserId) {
  return http.get('/messages', { params: { itemId, otherUserId } })
}

// POST /messages 发送消息
export function sendMessage(data) {
  return http.post('/messages', data)
}

// POST /messages/read 标记该会话已读
export function markMessagesRead(itemId, otherUserId) {
  return http.post('/messages/read', null, { params: { itemId, otherUserId } })
}
