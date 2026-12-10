import http from './http'

export function sendAssistantMessage({ message, previousMessage, attachment, type, categoryId }) {
  const form = new FormData()
  form.append('message', message)
  if (previousMessage) form.append('previousMessage', previousMessage)
  if (attachment) {
    form.append('file', attachment.file)
    form.append('type', type)
    if (categoryId != null) form.append('categoryId', categoryId)
  }
  return http.post('/assistant/chat', form, { timeout: 120000 })
}
