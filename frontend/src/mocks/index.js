// ============================================================
// 开发期 Mock：VITE_USE_MOCK=true 时启用（开关见 .env.example）。
// 全部接口路径、请求/响应字段与 docs/api.md 契约保持一致，
// 仅用于前端独立开发与页面演示。后端接口就绪后，
// 关闭开关并删除本文件即可，业务代码无需任何改动。
// ============================================================
import http from '../api/http'
import { CATEGORIES, LOCATIONS } from '../constants/options'

const delay = (ms = 200) => new Promise((resolve) => setTimeout(resolve, ms))

const ok = (data) => ({ status: 200, body: { code: 0, message: 'ok', data } })
const fail = (code, message, status = 200) => ({ status, body: { code, message, data: null } })

let seq = 100
const nextId = () => ++seq

const IMG = (seed) => `https://picsum.photos/seed/xunwu${seed}/400/300`
const DEMO_IMG = {
  umbrella: 'https://images.unsplash.com/photo-1519692933481-e162a57d6721?w=900&q=80',
  backpack: 'https://images.unsplash.com/photo-1553062407-98eeb64c6a62?w=900&q=80',
  earbuds: 'https://images.unsplash.com/photo-1606220945770-b5b6c2c55bf1?w=900&q=80',
  bottle: 'https://images.unsplash.com/photo-1602143407151-7111542de6e8?w=900&q=80'
}

const db = {
  categories: CATEGORIES.map((c) => ({ ...c })),
  locations: LOCATIONS.map((l) => ({ ...l, parentId: null })),
  messages: [
    { id: 1, itemId: 4, senderId: 3, receiverId: 2, content: '你好，这把黑伞是我丢的，伞柄有蓝色挂绳吗？', isRead: false, createdAt: '2026-11-21T15:10:00+08:00' },
    { id: 2, itemId: 4, senderId: 2, receiverId: 3, content: '有的，你方便来食堂一楼服务台确认一下吗？', isRead: true, createdAt: '2026-11-21T15:15:00+08:00' }
  ],
  users: [
    { id: 1, studentNo: 'admin', name: '管理员', role: 'admin', contact: '13800000000', password: '123456', studentCardNo: null, studentVerified: false },
    { id: 2, studentNo: '2021001', name: '张三', role: 'student', contact: '13811112222', password: '123456', studentCardNo: 'S2021001', studentVerified: true },
    { id: 3, studentNo: '2021002', name: '李四', role: 'student', contact: '13833334444', password: '123456', studentCardNo: 'S2021002', studentVerified: false },
    { id: 4, studentNo: '2021003', name: '王五', role: 'student', contact: '13855556666', password: '123456', studentCardNo: 'S2021003', studentVerified: false }
  ],
  items: [
    { id: 1, userId: 2, title: '黑色折叠伞', description: '周四下午在图书馆三楼自习室遗失，伞柄有蓝色挂绳。', type: 'lost', status: 'pending', categoryId: 3, locationId: 1, eventTime: '2026-11-20T14:30:00+08:00', imageUrl: DEMO_IMG.umbrella, deletedAt: null, createdAt: '2026-11-20T15:00:00+08:00', updatedAt: '2026-11-20T15:00:00+08:00' },
    { id: 2, userId: 3, title: '校园卡', description: '学号 2021002，卡套是深绿色。', type: 'lost', status: 'pending', categoryId: 1, locationId: 4, eventTime: '2026-11-21T12:00:00+08:00', imageUrl: null, deletedAt: null, createdAt: '2026-11-21T12:30:00+08:00', updatedAt: '2026-11-21T12:30:00+08:00' },
    { id: 3, userId: 4, title: 'AirPods 耳机仓', description: '白色充电仓，右耳有划痕，操场看台附近丢失。', type: 'lost', status: 'pending', categoryId: 2, locationId: 5, eventTime: '2026-11-21T17:40:00+08:00', imageUrl: DEMO_IMG.earbuds, deletedAt: null, createdAt: '2026-11-21T18:00:00+08:00', updatedAt: '2026-11-21T18:00:00+08:00' },
    { id: 4, userId: 2, title: '黑色雨伞', description: '食堂一楼捡到一把黑色长柄伞，伞面完好。', type: 'found', status: 'pending', categoryId: 3, locationId: 4, eventTime: '2026-11-21T13:00:00+08:00', imageUrl: DEMO_IMG.umbrella, deletedAt: null, createdAt: '2026-11-21T13:20:00+08:00', updatedAt: '2026-11-21T13:20:00+08:00' },
    { id: 5, userId: 3, title: '学生证', description: '教学楼A 一层大厅捡到，学院：计算机学院。', type: 'found', status: 'claimed', categoryId: 1, locationId: 3, eventTime: '2026-11-20T10:00:00+08:00', imageUrl: null, deletedAt: null, createdAt: '2026-11-20T10:20:00+08:00', updatedAt: '2026-11-22T09:00:00+08:00' },
    { id: 6, userId: 2, title: '钥匙串', description: '三把钥匙加一个蓝色门禁扣，图书馆门口捡到。', type: 'found', status: 'completed', categoryId: 4, locationId: 1, eventTime: '2026-11-19T08:30:00+08:00', imageUrl: null, deletedAt: null, createdAt: '2026-11-19T09:00:00+08:00', updatedAt: '2026-11-20T16:00:00+08:00' },
    { id: 7, userId: 4, title: '绿色保温杯', description: '图书馆二楼遗失绿色保温杯，杯身有轻微磨痕。', type: 'lost', status: 'matched', categoryId: 5, locationId: 2, eventTime: '2026-11-19T16:00:00+08:00', imageUrl: DEMO_IMG.bottle, deletedAt: null, createdAt: '2026-11-19T16:30:00+08:00', updatedAt: '2026-11-21T10:00:00+08:00' },
    { id: 8, userId: 2, title: '绿色保温杯', description: '图书馆二楼捡到绿色保温杯，杯身有轻微磨痕。', type: 'found', status: 'matched', categoryId: 5, locationId: 2, eventTime: '2026-11-20T09:00:00+08:00', imageUrl: DEMO_IMG.bottle, bumpCount: 1, lastBumpedAt: '2026-11-22T10:00:00+08:00', deletedAt: null, createdAt: '2026-11-20T09:30:00+08:00', updatedAt: '2026-11-21T10:00:00+08:00' }
  ],
  matches: [
    { id: 1, lostItemId: 7, foundItemId: 8, score: 86.5, status: 'pending', createdAt: '2026-11-21T10:00:00+08:00' },
    { id: 2, lostItemId: 1, foundItemId: 4, score: 72.0, status: 'pending', createdAt: '2026-11-21T14:00:00+08:00' }
  ],
  claims: [
    { id: 1, itemId: 6, claimantId: 4, evidence: '钥匙扣上有我的姓名贴，可以现场说出三把钥匙的样式。', status: 'approved', createdAt: '2026-11-19T12:00:00+08:00', reviewedAt: '2026-11-20T15:30:00+08:00', handoverId: 1 },
    { id: 2, itemId: 5, claimantId: 4, evidence: '学生证上的学号是 2021003，可出示同班同学证明。', status: 'approved', createdAt: '2026-11-21T09:00:00+08:00', reviewedAt: '2026-11-22T09:00:00+08:00', handoverId: null },
    { id: 3, itemId: 4, claimantId: 3, evidence: '我的伞是周四下午丢的，伞柄没有挂绳但款式一致，想当面确认。', status: 'pending', createdAt: '2026-11-21T15:00:00+08:00', reviewedAt: null, handoverId: null }
  ],
  handovers: [
    { id: 1, claimId: 1, handTime: '2026-11-20T16:00:00+08:00', place: '图书馆一楼服务台', createdAt: '2026-11-20T15:30:00+08:00' }
  ],
  notifications: [
    { id: 1, userId: 2, type: 'claim', content: '你发布的「黑色雨伞」收到新的认领申请，请及时审核。', isRead: false, createdAt: '2026-11-21T15:00:00+08:00' },
    { id: 2, userId: 2, type: 'match', content: '你发布的「粉色保温杯」有 1 条新的匹配推荐。', isRead: false, createdAt: '2026-11-21T10:00:00+08:00' },
    { id: 3, userId: 4, type: 'review', content: '你对「钥匙串」的认领已通过，请联系发布者完成交接。', isRead: true, createdAt: '2026-11-20T15:30:00+08:00' },
    { id: 4, userId: 2, type: 'handover', content: '「钥匙串」交接完成，感谢你使用寻物雷达。', isRead: true, createdAt: '2026-11-20T16:00:00+08:00' }
  ]
}

// ---------- 工具函数 ----------

const byId = (arr, id) => arr.find((x) => x.id === Number(id))

const tokenUserId = (config) => {
  const headers = config.headers || {}
  const auth = headers.Authorization ?? (typeof headers.get === 'function' ? headers.get('Authorization') : '')
  if (!auth || !auth.startsWith('Bearer mock-token-')) return null
  return Number(auth.replace('Bearer mock-token-', ''))
}

const currentUser = (config) => {
  const id = tokenUserId(config)
  const user = id ? byId(db.users, id) : null
  if (!user) throw fail(401, '未登录或登录已过期', 401)
  return user
}

const publicUser = (u) => ({ id: u.id, studentNo: u.studentNo, name: u.name, role: u.role, contact: u.contact, studentCardNo: u.studentCardNo || null, studentVerified: !!u.studentVerified })

const maskContact = (contact) => {
  if (!contact) return ''
  if (contact.length <= 7) return contact.slice(0, 1) + '****'
  return contact.slice(0, 3) + '****' + contact.slice(-4)
}

const enrichItem = (item, config) => {
  const user = byId(db.users, item.userId)
  const cat = db.categories.find((c) => c.id === Number(item.categoryId))
  const loc = db.locations.find((l) => l.id === Number(item.locationId))
  // api.md §4：匿名 null；发布者/管理员/认领已通过申请人完整；其他登录用户脱敏
  const viewerId = config ? tokenUserId(config) : null
  const viewer = viewerId ? byId(db.users, viewerId) : null
  let contact = null
  if (viewer && user) {
    const approvedClaim = db.claims.some(
      (c) => c.itemId === item.id && c.claimantId === viewer.id && c.status === 'approved'
    )
    contact = viewer.id === user.id || viewer.role === 'admin' || approvedClaim ? user.contact : maskContact(user.contact)
  }
  return {
    ...item,
    zone: item.zone || 'general',
    aiKeywords: [],
    aiStatus: item.imageUrl ? 'done' : 'none',
    bumpCount: item.bumpCount || 0,
    lastBumpedAt: item.lastBumpedAt || null,
    expireAt: item.expireAt || new Date(new Date(item.createdAt).getTime() + 30 * 86400000).toISOString(),
    publisherName: user ? user.name : '',
    publisherContact: contact,
    categoryName: cat ? cat.name : '',
    locationName: loc ? (loc.floor ? `${loc.building} ${loc.floor}` : loc.building) : ''
  }
}

const openPhoto = (item) => item && !item.deletedAt && item.imageUrl && ['pending', 'matched'].includes(item.status)

const matchCandidate = (item, score) => {
  const detail = enrichItem(item)
  return {
    otherId: detail.id, otherTitle: detail.title, otherDescription: detail.description, otherType: detail.type,
    categoryId: detail.categoryId, categoryName: detail.categoryName, locationId: detail.locationId,
    locationName: detail.locationName, eventTime: detail.eventTime, imageUrl: detail.imageUrl,
    score, similarity: score / 100, reasons: ['演示图像相似度']
  }
}

const enrichMatch = (match, sourceId = match.lostItemId) => {
  const other = byId(db.items, sourceId === match.lostItemId ? match.foundItemId : match.lostItemId)
  return { ...match, ...matchCandidate(other, match.score) }
}

const enrichClaim = (claim) => {
  const item = byId(db.items, claim.itemId)
  const owner = item ? byId(db.users, item.userId) : null
  const claimant = byId(db.users, claim.claimantId)
  return {
    ...claim,
    itemTitle: item ? item.title : '',
    itemType: item ? item.type : '',
    ownerId: item ? item.userId : null,
    ownerName: owner ? owner.name : '',
    claimantName: claimant ? claimant.name : ''
  }
}

const notify = (userId, type, content) => {
  db.notifications.unshift({ id: nextId(), userId, type, content, isRead: false, createdAt: new Date().toISOString() })
}

// ---------- 路由表 ----------

const routes = {
  'POST /auth/register': (config) => {
    const { studentNo, name, password, contact, studentCardNo } = JSON.parse(config.data || '{}')
    if (!studentNo || !name || !password) throw fail(400, '学号、姓名、密码不能为空')
    if (db.users.some((u) => u.studentNo === studentNo)) throw fail(409, '该学号已注册')
    const user = { id: nextId(), studentNo, name, role: 'student', contact: contact || '', password, studentCardNo: studentCardNo || null, studentVerified: false }
    db.users.push(user)
    return ok(publicUser(user))
  },
  'POST /auth/login': (config) => {
    const { studentNo, password } = JSON.parse(config.data || '{}')
    const user = db.users.find((u) => u.studentNo === studentNo && u.password === password)
    if (!user) throw fail(400, '学号或密码错误')
    return ok({ token: `mock-token-${user.id}`, user: publicUser(user) })
  },
  'GET /auth/me': (config) => ok(publicUser(currentUser(config))),

  'GET /items': (config) => {
    const { keyword, type, categoryId, locationId, zone, page = 1, pageSize = 12 } = config.params || {}
    let list = db.items.filter((i) => !i.deletedAt)
    if (keyword) list = list.filter((i) =>
      (i.title || '').includes(keyword) || (i.description || '').includes(keyword))
    if (type) list = list.filter((i) => i.type === type)
    if (categoryId) list = list.filter((i) => i.categoryId === Number(categoryId))
    if (locationId) list = list.filter((i) => i.locationId === Number(locationId))
    if (zone) list = list.filter((i) => (i.zone || 'general') === zone)
    list = [...list].sort((a, b) =>
      String(b.lastBumpedAt || b.createdAt).localeCompare(String(a.lastBumpedAt || a.createdAt)))
    const total = list.length
    const start = (Number(page) - 1) * Number(pageSize)
    return ok({ list: list.slice(start, start + Number(pageSize)).map((i) => enrichItem(i, config)), total, page: Number(page), pageSize: Number(pageSize) })
  },
  'POST /items': (config) => {
    const user = currentUser(config)
    const body = JSON.parse(config.data || '{}')
    const { title, type } = body
    if (!title) throw fail(400, '标题不能为空')
    if (!['lost', 'found'].includes(type)) throw fail(400, '类型只能为 lost 或 found')
    const now = new Date().toISOString()
    const item = {
      id: nextId(), userId: user.id,
      title, description: body.description || '', type,
      status: 'pending', categoryId: body.categoryId ?? null, locationId: body.locationId ?? null,
      eventTime: body.eventTime || now, imageUrl: body.imageUrl || null,
      zone: body.zone || 'general',
      bumpCount: 0, lastBumpedAt: null,
      expireAt: new Date(Date.now() + 30 * 86400000).toISOString(),
      deletedAt: null, createdAt: now, updatedAt: now
    }
    db.items.unshift(item)
    return ok(enrichItem(item, config))
  },
  'GET /items/:id': (config, id) => {
    const item = byId(db.items, id)
    if (!item || item.deletedAt) throw fail(404, '物品不存在', 404)
    // api.md §7：登录用户返回其对该物品的认领状态，匿名或无认领为 null
    const viewerId = tokenUserId(config)
    let myClaim = null
    if (viewerId) {
      const claim = db.claims.find((c) => c.itemId === item.id && c.claimantId === viewerId)
      if (claim) myClaim = { id: claim.id, status: claim.status, createdAt: claim.createdAt }
    }
    return ok({ ...enrichItem(item, config), myClaim })
  },
  'PUT /items/:id': (config, id) => {
    const user = currentUser(config)
    const item = byId(db.items, id)
    if (!item || item.deletedAt) throw fail(404, '物品不存在', 404)
    if (item.userId !== user.id && user.role !== 'admin') throw fail(403, '只有发布者可以编辑')
    const body = JSON.parse(config.data || '{}')
    if (body.title) item.title = body.title
    if (body.description != null) item.description = body.description
    if (body.type) item.type = body.type
    if (body.categoryId != null) item.categoryId = body.categoryId
    if (body.locationId != null) item.locationId = body.locationId
    if (body.eventTime) item.eventTime = body.eventTime
    if (body.imageUrl != null) item.imageUrl = body.imageUrl
    if (body.zone) item.zone = body.zone
    item.updatedAt = new Date().toISOString()
    return ok(enrichItem(item, config))
  },
  'DELETE /items/:id': (config, id) => {
    const user = currentUser(config)
    const item = byId(db.items, id)
    if (!item || item.deletedAt) throw fail(404, '物品不存在', 404)
    if (item.userId !== user.id && user.role !== 'admin') throw fail(403, '只有发布者或管理员可以删除')
    item.deletedAt = new Date().toISOString()
    return ok(null)
  },
  'POST /items/:id/bump': (config, id) => {
    const user = currentUser(config)
    const item = byId(db.items, id)
    if (!item || item.deletedAt) throw fail(404, '物品不存在', 404)
    if (item.userId !== user.id && user.role !== 'admin') throw fail(403, '只有发布者或管理员可以擦亮')
    if (item.lastBumpedAt && Date.now() - new Date(item.lastBumpedAt).getTime() < 24 * 3600 * 1000) {
      throw fail(409, '24 小时内只能擦亮一次')
    }
    item.bumpCount = (item.bumpCount || 0) + 1
    item.lastBumpedAt = new Date().toISOString()
    item.expireAt = new Date(Date.now() + 30 * 86400000).toISOString()
    return ok(enrichItem(item, config))
  },

  'GET /items/:id/matches': (config, id) => {
    const source = byId(db.items, id)
    if (!source || source.deletedAt) throw fail(404, '物品不存在', 404)
    if (!openPhoto(source)) return ok([])
    const list = db.matches
      .filter((m) => m.status !== 'rejected' && (m.lostItemId === source.id || m.foundItemId === source.id))
      .filter((m) => {
        const other = byId(db.items, m.lostItemId === source.id ? m.foundItemId : m.lostItemId)
        return openPhoto(other) && other.userId !== source.userId && other.categoryId === source.categoryId
      })
      .sort((a, b) => b.score - a.score)
      .slice(0, 5)
      .map((m) => enrichMatch(m, source.id))
    return ok(list)
  },
  'POST /matches/image-search': (config) => {
    const user = currentUser(config)
    const type = config.data.get('type')
    const categoryId = config.data.get('categoryId')
    const file = config.data.get('file')
    if (!['lost', 'found'].includes(type)) throw fail(400, '线索类型无效', 400)
    if (!file?.size || file.size > 2 * 1024 * 1024) throw fail(400, '请选择 2 MB 以内的图片', 400)
    const list = db.items.filter((item) => openPhoto(item) && item.type !== type && item.userId !== user.id
      && (!categoryId || item.categoryId === Number(categoryId)))
      .slice(0, 6)
      .map((item, index) => matchCandidate(item, 88 - index * 9))
    return ok(list)
  },
  'POST /matches/text-search': (config) => {
    const user = currentUser(config)
    const body = typeof config.data === 'string' ? JSON.parse(config.data) : config.data
    const description = body?.description?.trim()
    if (!description || description.length > 300) throw fail(400, '请填写 300 字以内的物品描述', 400)
    const query = description.toLowerCase()
    const posts = db.items.filter((item) => !item.deletedAt && item.type === 'found'
      && ['pending', 'matched'].includes(item.status) && item.userId !== user.id)
      .map((item) => {
        const { id, title, categoryName, locationName, eventTime, imageUrl, expireAt } = enrichItem(item)
        const evidence = [title, categoryName].find((word) => word && query.includes(word.toLowerCase()))
        return { id, title, categoryName, locationName, eventTime, imageUrl, evidence, expireAt }
      })
      .filter((post) => post.evidence && Date.parse(post.expireAt) > Date.now())
      .slice(0, 5)
    return ok({ mode: 'keyword', posts })
  },
  'POST /assistant/chat': (config) => {
    currentUser(config)
    const message = config.data.get('message')?.trim() || ''
    const reply = (text, posts = [], actions = []) => ok({ message: text, posts, actions })
    if (config.data.get('file')?.size) {
      const { body } = routes['POST /matches/image-search'](config)
      const posts = body.data.map(({ otherId, otherTitle, ...post }) => ({ id: otherId, title: otherTitle, ...post }))
      return reply(posts.length ? '这里是照片查找的演示候选。' : '暂时没有相似的照片。', posts)
    }
    if (!message || message.length > 300) throw fail(400, '请填写 300 字以内的消息', 400)
    if (/怎么|在哪|如何/.test(message)) {
      if (message.includes('认领')) return reply('点击顶部的「我的认领」查看进度。', [], [{ label: '我的认领', path: '/claims' }])
      if (message.includes('发布')) return reply('点击顶部的「发布信息」，填写失物线索后提交。', [], [{ label: '发布信息', path: '/publish' }])
      return reply('你可以在顶部打开「寻物招领」浏览帖子，或继续问我发布和认领怎么用。')
    }
    const { body } = routes['POST /matches/text-search']({ ...config, data: { description: message } })
    return reply(body.data.posts.length ? '按关键词找到这些招领帖。' : '暂时没有找到相关招领帖。', body.data.posts)
  },
  'POST /matches/:id/confirm': (config, id) => {
    const user = currentUser(config)
    const m = byId(db.matches, id)
    if (!m) throw fail(404, '匹配记录不存在', 404)
    const lost = byId(db.items, m.lostItemId)
    if (lost && lost.userId !== user.id && user.role !== 'admin') throw fail(403, '只有失主可以确认匹配')
    m.status = 'confirmed'
    if (lost) lost.status = 'matched'
    const found = byId(db.items, m.foundItemId)
    if (found) found.status = 'matched'
    if (found) notify(found.userId, 'match', `你发布的「${found.title}」匹配已被确认，请留意认领申请。`)
    return ok(enrichMatch(m))
  },
  'POST /matches/:id/reject': (config, id) => {
    const user = currentUser(config)
    const m = byId(db.matches, id)
    if (!m) throw fail(404, '匹配记录不存在', 404)
    const lost = byId(db.items, m.lostItemId)
    if (lost && lost.userId !== user.id && user.role !== 'admin') throw fail(403, '只有失主可以拒绝匹配')
    m.status = 'rejected'
    return ok(enrichMatch(m))
  },

  'POST /claims': (config) => {
    const user = currentUser(config)
    const body = JSON.parse(config.data || '{}')
    const { itemId, evidence } = body
    const item = byId(db.items, itemId)
    if (!item || item.deletedAt) throw fail(404, '物品不存在', 404)
    if (!evidence) throw fail(400, '请填写认领证据')
    if (item.userId === user.id) throw fail(400, '不能认领自己发布的物品')
    if (db.claims.some((c) => c.itemId === Number(itemId) && c.claimantId === user.id)) throw fail(409, '你已经提交过认领申请')
    const claim = { id: nextId(), itemId: Number(itemId), claimantId: user.id, evidence, status: 'pending', createdAt: new Date().toISOString(), reviewedAt: null, handoverId: null }
    db.claims.unshift(claim)
    notify(item.userId, 'claim', `你发布的「${item.title}」收到新的认领申请，请及时审核。`)
    return ok(enrichClaim(claim))
  },
  'GET /claims/mine': (config) => {
    const user = currentUser(config)
    const list = db.claims
      .filter((c) => c.claimantId === user.id || byId(db.items, c.itemId)?.userId === user.id)
      .map(enrichClaim)
      .sort((a, b) => (b.createdAt > a.createdAt ? 1 : -1))
    return ok(list)
  },
  'POST /claims/:id/approve': (config, id) => {
    const user = currentUser(config)
    const claim = byId(db.claims, id)
    if (!claim) throw fail(404, '认领记录不存在', 404)
    const item = byId(db.items, claim.itemId)
    if (item.userId !== user.id && user.role !== 'admin') throw fail(403, '只有发布者可以审核认领')
    if (claim.status !== 'pending') throw fail(409, '该认领已审核过')
    // api.md §3：handTime/place 同时传则单事务完成通过+交接+归档，都不传只通过，只传一个 400
    const body = JSON.parse(config.data || '{}')
    const hasTime = !!body.handTime
    const hasPlace = !!body.place
    if (hasTime !== hasPlace) throw fail(400, '交接时间和地点需要同时填写，或都不填写')
    claim.status = 'approved'
    claim.reviewedAt = new Date().toISOString()
    let handover = null
    if (hasTime && hasPlace) {
      handover = { id: nextId(), claimId: claim.id, handTime: body.handTime, place: body.place, createdAt: new Date().toISOString() }
      db.handovers.push(handover)
      claim.handoverId = handover.id
      item.status = 'completed'
      notify(claim.claimantId, 'review', `你对「${item.title}」的认领已通过，交接时间：${body.handTime}，地点：${body.place}。`)
      notify(claim.claimantId, 'handover', `「${item.title}」交接完成，请确认物品无误。`)
    } else {
      item.status = 'claimed'
      notify(claim.claimantId, 'review', `你对「${item.title}」的认领已通过，请及时与发布者联系完成交接。`)
    }
    return ok({ claim: enrichClaim(claim), handover })
  },
  'POST /claims/:id/reject': (config, id) => {
    const user = currentUser(config)
    const claim = byId(db.claims, id)
    if (!claim) throw fail(404, '认领记录不存在', 404)
    const item = byId(db.items, claim.itemId)
    if (item.userId !== user.id && user.role !== 'admin') throw fail(403, '只有发布者可以审核认领')
    if (claim.status !== 'pending') throw fail(409, '该认领已审核过')
    const reason = (JSON.parse(config.data || '{}').reason || '').trim()
    if (!reason) throw fail(400, '请填写驳回理由')
    claim.status = 'rejected'
    claim.reason = reason
    claim.reviewedAt = new Date().toISOString()
    notify(claim.claimantId, 'review', `你对「${item.title}」的认领已被驳回：${reason}`)
    return ok(enrichClaim(claim))
  },

  'POST /handovers': (config) => {
    const user = currentUser(config)
    const body = JSON.parse(config.data || '{}')
    const { claimId, handTime, place } = body
    const claim = byId(db.claims, claimId)
    if (!claim) throw fail(404, '认领记录不存在', 404)
    const item = byId(db.items, claim.itemId)
    if (item.userId !== user.id && user.role !== 'admin') throw fail(403, '只有发布者可以登记交接')
    if (claim.status !== 'approved') throw fail(409, '只有审核通过的认领才能登记交接')
    if (claim.handoverId) throw fail(409, '该认领已登记过交接')
    if (!handTime || !place) throw fail(400, '交接时间和地点不能为空')
    const handover = { id: nextId(), claimId: Number(claimId), handTime, place, createdAt: new Date().toISOString() }
    db.handovers.push(handover)
    claim.handoverId = handover.id
    item.status = 'completed'
    notify(claim.claimantId, 'handover', `「${item.title}」交接完成，请确认物品无误。`)
    return ok(handover)
  },
  'GET /handovers/:id': (config, id) => {
    const user = currentUser(config)
    const handover = byId(db.handovers, id)
    if (!handover) throw fail(404, '交接记录不存在', 404)
    const claim = byId(db.claims, handover.claimId)
    const item = claim ? byId(db.items, claim.itemId) : null
    const claimant = claim ? byId(db.users, claim.claimantId) : null
    const owner = item ? byId(db.users, item.userId) : null
    // api.md §6：仅认领人、物品发布者、管理员可查看
    const involved = claim && (user.id === claim.claimantId || (item && user.id === item.userId))
    if (!involved && user.role !== 'admin') throw fail(403, '只有交接双方或管理员可以查看')
    return ok({
      ...handover,
      itemId: item ? item.id : null,
      itemTitle: item ? item.title : '',
      itemType: item ? item.type : '',
      claimantId: claim ? claim.claimantId : null,
      claimantName: claimant ? claimant.name : '',
      claimantContact: claimant ? claimant.contact : '',
      ownerId: owner ? owner.id : null,
      ownerName: owner ? owner.name : '',
      ownerContact: owner ? owner.contact : ''
    })
  },

  'GET /notifications': (config) => {
    const user = currentUser(config)
    const list = db.notifications
      .filter((n) => n.userId === user.id)
      .sort((a, b) => (b.createdAt > a.createdAt ? 1 : -1))
    return ok(list)
  },
  'POST /notifications/:id/read': (config, id) => {
    const user = currentUser(config)
    const n = byId(db.notifications, id)
    if (!n || n.userId !== user.id) throw fail(404, '通知不存在', 404)
    n.isRead = true
    return ok(n)
  },

  'GET /admin/users': (config) => {
    const user = currentUser(config)
    if (user.role !== 'admin') throw fail(403, '无权限访问')
    return ok(db.users.map(publicUser))
  },
  // api.md §1：公开的分类/地点接口，返回 { list: [...] }
  'GET /categories': () => ok({ list: db.categories }),
  'GET /locations': () => ok({ list: db.locations }),
  // api.md §9：图片上传，登录后可用，multipart/form-data，字段名 file，≤2MB
  'POST /uploads/images': (config) => {
    currentUser(config)
    const data = config.data
    const file = typeof data?.get === 'function' ? data.get('file') : null
    if (!file) throw fail(400, '请选择图片文件')
    if (!(file.type || '').startsWith('image/')) throw fail(400, '只支持图片文件')
    if (file.size > 2 * 1024 * 1024) throw fail(400, '图片大小不能超过 2MB')
    return ok({ url: `https://picsum.photos/seed/upload${Date.now()}/400/300` })
  },
  'GET /admin/categories': (config) => {
    const user = currentUser(config)
    if (user.role !== 'admin') throw fail(403, '无权限访问')
    return ok(db.categories)
  },
  'GET /admin/locations': (config) => {
    const user = currentUser(config)
    if (user.role !== 'admin') throw fail(403, '无权限访问')
    return ok(db.locations)
  },
  'GET /admin/stats/locations': (config) => {
    const user = currentUser(config)
    if (user.role !== 'admin') throw fail(403, '无权限访问')
    const posts = db.items.filter((item) => !item.deletedAt)
    return ok(db.locations.map(({ id, building, floor }) => {
      const located = posts.filter((item) => Number(item.locationId) === id)
      return {
        locationId: id, building, floor, totalCount: located.length,
        lostCount: located.filter((item) => item.type === 'lost').length,
        foundCount: located.filter((item) => item.type === 'found').length
      }
    }).filter((row) => row.totalCount).sort((a, b) => b.totalCount - a.totalCount || a.locationId - b.locationId))
  },
  'GET /stats/locations': () => {
    const map = new Map()
    db.items.filter((i) => !i.deletedAt && i.type === 'lost').forEach((i) => {
      const loc = db.locations.find((l) => l.id === Number(i.locationId))
      const name = loc ? `${loc.building}${loc.floor ? ' ' + loc.floor : ''}` : '未知地点'
      map.set(name, (map.get(name) || 0) + 1)
    })
    return ok([...map.entries()].map(([locationName, lostCount]) => ({ locationName, lostCount }))
      .sort((a, b) => b.lostCount - a.lostCount))
  },

  'GET /messages/conversations': (config) => {
    const me = currentUser(config)
    const map = new Map()
    db.messages
      .filter((m) => m.senderId === me.id || m.receiverId === me.id)
      .sort((a, b) => (b.createdAt > a.createdAt ? 1 : -1))
      .forEach((m) => {
        const mine = m.senderId === me.id
        const otherId = mine ? m.receiverId : m.senderId
        const key = m.itemId + ':' + otherId
        if (!map.has(key)) {
          const other = byId(db.users, otherId)
          const item = byId(db.items, m.itemId)
          map.set(key, { itemId: m.itemId, itemTitle: item ? item.title : '', otherUserId: otherId,
            otherName: other ? other.name : '', lastContent: m.content, lastAt: m.createdAt, unread: 0 })
        }
        if (!mine && !m.isRead) map.get(key).unread += 1
      })
    return ok([...map.values()])
  },
  'GET /messages': (config) => {
    const me = currentUser(config)
    const itemId = Number(config.params?.itemId)
    const other = Number(config.params?.otherUserId)
    db.messages.forEach((m) => {
      if (m.itemId === itemId && m.receiverId === me.id && m.senderId === other) m.isRead = true
    })
    const list = db.messages.filter((m) => m.itemId === itemId &&
      ((m.senderId === me.id && m.receiverId === other) || (m.senderId === other && m.receiverId === me.id)))
      .map((m) => ({ ...m, itemTitle: byId(db.items, m.itemId)?.title || '',
        senderName: byId(db.users, m.senderId)?.name || '', receiverName: byId(db.users, m.receiverId)?.name || '' }))
    return ok(list)
  },
  'POST /messages': (config) => {
    const me = currentUser(config)
    const body = JSON.parse(config.data || '{}')
    const item = byId(db.items, body.itemId)
    if (!item) throw fail(404, '物品不存在', 404)
    if (item.userId !== me.id && item.userId !== body.receiverId) throw fail(403, '只能与物品发布者聊天')
    const msg = { id: nextId(), itemId: Number(body.itemId), senderId: me.id, receiverId: Number(body.receiverId),
      content: body.content, isRead: false, createdAt: new Date().toISOString() }
    db.messages.push(msg)
    return ok(msg)
  },
  'POST /messages/read': (config) => {
    const me = currentUser(config)
    const itemId = Number(config.params?.itemId)
    const other = Number(config.params?.otherUserId)
    db.messages.forEach((m) => {
      if (m.itemId === itemId && m.receiverId === me.id && m.senderId === other) m.isRead = true
    })
    return ok(null)
  },

  'POST /admin/categories': (config) => {
    const user = currentUser(config)
    if (user.role !== 'admin') throw fail(403, '无权限访问')
    const body = JSON.parse(config.data || '{}')
    if (db.categories.some((c) => c.name === body.name)) throw fail(409, '分类名已存在')
    const row = { id: nextId(), name: body.name }
    db.categories.push(row)
    return ok(row)
  },
  'PUT /admin/categories/:id': (config, id) => {
    const user = currentUser(config)
    if (user.role !== 'admin') throw fail(403, '无权限访问')
    const row = byId(db.categories, id)
    if (!row) throw fail(404, '分类不存在', 404)
    row.name = JSON.parse(config.data || '{}').name
    return ok(row)
  },
  'DELETE /admin/categories/:id': (config, id) => {
    const user = currentUser(config)
    if (user.role !== 'admin') throw fail(403, '无权限访问')
    const idx = db.categories.findIndex((c) => c.id === Number(id))
    if (idx < 0) throw fail(404, '分类不存在', 404)
    db.categories.splice(idx, 1)
    return ok(null)
  },
  'POST /admin/locations': (config) => {
    const user = currentUser(config)
    if (user.role !== 'admin') throw fail(403, '无权限访问')
    const body = JSON.parse(config.data || '{}')
    const row = { id: nextId(), building: body.building, floor: body.floor || null, parentId: body.parentId || null }
    db.locations.push(row)
    return ok(row)
  },
  'PUT /admin/locations/:id': (config, id) => {
    const user = currentUser(config)
    if (user.role !== 'admin') throw fail(403, '无权限访问')
    const row = byId(db.locations, id)
    if (!row) throw fail(404, '地点不存在', 404)
    const body = JSON.parse(config.data || '{}')
    row.building = body.building
    row.floor = body.floor || null
    row.parentId = body.parentId || null
    return ok(row)
  },
  'DELETE /admin/locations/:id': (config, id) => {
    const user = currentUser(config)
    if (user.role !== 'admin') throw fail(403, '无权限访问')
    const idx = db.locations.findIndex((l) => l.id === Number(id))
    if (idx < 0) throw fail(404, '地点不存在', 404)
    db.locations.splice(idx, 1)
    return ok(null)
  },
  'PATCH /admin/users/:id': (config, id) => {
    const user = currentUser(config)
    if (user.role !== 'admin') throw fail(403, '无权限访问')
    const row = byId(db.users, id)
    if (!row) throw fail(404, '用户不存在', 404)
    const body = JSON.parse(config.data || '{}')
    if (body.role) row.role = body.role
    if (body.studentVerified != null) row.studentVerified = !!body.studentVerified
    return ok(publicUser(row))
  },

  'POST /admin/cleanup': (config) => {
    const user = currentUser(config)
    if (user.role !== 'admin') throw fail(403, '无权限访问')
    return ok({ deleted: 0 })
  },

  'GET /admin/stats': (config) => {
    const user = currentUser(config)
    if (user.role !== 'admin') throw fail(403, '无权限访问')
    return ok({
      totalUsers: db.users.length,
      totalItems: db.items.filter((i) => !i.deletedAt).length,
      lostCount: db.items.filter((i) => !i.deletedAt && i.type === 'lost').length,
      foundCount: db.items.filter((i) => !i.deletedAt && i.type === 'found').length,
      pendingClaims: db.claims.filter((c) => c.status === 'pending').length,
      totalMatches: db.matches.length,
      confirmedMatches: db.matches.filter((m) => m.status === 'confirmed').length,
      completedItems: db.items.filter((i) => i.status === 'completed').length
    })
  }
}

function dispatch(url, method, config) {
  const path = url.split('?')[0]
  const parts = path.split('/').filter(Boolean)
  const normalized = '/' + parts.map((p) => (/^\d+$/.test(p) ? ':id' : p)).join('/')
  const handler = routes[`${method} ${normalized}`]
  if (!handler) throw fail(500, `Mock 未实现该接口：${method} ${normalized}`, 501)
  const id = parts.find((p) => /^\d+$/.test(p))
  return handler(config, id)
}

export function installMock() {
  if (import.meta.env.VITE_USE_MOCK !== 'true') return
  http.defaults.adapter = async (config) => {
    await delay()
    try {
      const { status, body } = dispatch(config.url || '', (config.method || 'get').toUpperCase(), config)
      return { data: body, status, statusText: '', headers: {}, config }
    } catch (e) {
      if (e && e.status && e.body) {
        return { data: e.body, status: e.status, statusText: '', headers: {}, config }
      }
      throw e
    }
  }
}
