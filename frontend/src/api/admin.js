import http from './http'
import { normalizePage } from './items'

// 后台列表统一按数组返回，兼容 { list, total } 与纯数组
async function listOf(url) {
  return normalizePage(await http.get(url)).list
}

// GET /admin/users 用户管理
export function getAdminUsers() {
  return listOf('/admin/users')
}

// GET /admin/categories 分类管理
export function getAdminCategories() {
  return listOf('/admin/categories')
}

// GET /admin/locations 地点管理
export function getAdminLocations() {
  return listOf('/admin/locations')
}

// GET /admin/stats 统计
export function getAdminStats() {
  return http.get('/admin/stats')
}

export function getAdminLocationRanking() {
  return http.get('/admin/stats/locations')
}

// 分类增删改
export function createCategory(data) {
  return http.post('/admin/categories', data)
}
export function updateCategory(id, data) {
  return http.put(`/admin/categories/${id}`, data)
}
export function deleteCategory(id) {
  return http.delete(`/admin/categories/${id}`)
}

// 地点增删改
export function createLocation(data) {
  return http.post('/admin/locations', data)
}
export function updateLocation(id, data) {
  return http.put(`/admin/locations/${id}`, data)
}
export function deleteLocation(id) {
  return http.delete(`/admin/locations/${id}`)
}

// 用户角色 / 学生卡认证
export function updateAdminUser(id, data) {
  return http.patch(`/admin/users/${id}`, data)
}

// POST /admin/cleanup 手动触发过期/已完成帖子清理
export function triggerCleanup() {
  return http.post('/admin/cleanup')
}
