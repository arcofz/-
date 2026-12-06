import http from './http'

// GET /items/{id}/matches 返回最多 5 条图像推荐
export function getMatches(itemId) {
  return http.get(`/items/${itemId}/matches`)
}

// POST /matches/{id}/confirm 确认匹配
export function confirmMatch(id) {
  return http.post(`/matches/${id}/confirm`)
}

// POST /matches/{id}/reject 拒绝匹配
export function rejectMatch(id) {
  return http.post(`/matches/${id}/reject`)
}

export function searchByImage(file, type, categoryId) {
  const form = new FormData()
  form.append('file', file)
  form.append('type', type)
  if (categoryId != null) form.append('categoryId', categoryId)
  return http.post('/matches/image-search', form, { timeout: 120000 })
}
