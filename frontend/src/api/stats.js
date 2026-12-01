import http from './http'

// GET /stats/locations 高遗失地点排行
export async function getLostLocationRanking() {
  const data = await http.get('/stats/locations')
  return Array.isArray(data) ? data : data.list || []
}
