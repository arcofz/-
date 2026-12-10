<template>
  <el-container class="app">
    <el-header class="topbar" height="72px">
      <div class="topbar-inner">
      <router-link to="/" class="brand" aria-label="寻物雷达首页">
        <BrandMark />
        <span>寻物雷达</span>
      </router-link>
      <nav class="nav" aria-label="主导航">
        <router-link to="/">首页</router-link>
        <router-link to="/items">寻物招领</router-link>
        <router-link to="/assistant">找物助手</router-link>
        <router-link v-if="auth.isLoggedIn" to="/claims">我的认领</router-link>
        <router-link v-if="auth.isLoggedIn" to="/messages">消息</router-link>
        <router-link v-if="auth.isAdmin" to="/admin">后台</router-link>
      </nav>
      <div class="user-area">
        <el-badge v-if="auth.isLoggedIn" :value="notifyStore.unread" :hidden="notifyStore.unread === 0" class="bell">
          <router-link to="/notifications" class="icon-button" aria-label="通知"><el-icon><Bell /></el-icon></router-link>
        </el-badge>
        <el-dropdown v-if="auth.isLoggedIn" @command="onCommand">
          <button type="button" class="user-name">{{ auth.user?.name || auth.user?.studentNo || '我' }} <el-icon><ArrowDown /></el-icon></button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item disabled>
                {{ auth.user?.studentNo }}<template v-if="auth.user?.role === 'admin'"> · 管理员</template>
              </el-dropdown-item>
              <el-dropdown-item command="claims">我的认领</el-dropdown-item>
              <el-dropdown-item command="notifications">通知</el-dropdown-item>
              <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <router-link v-else to="/login" class="login-link">登录</router-link>
        <router-link to="/publish" class="header-cta"><el-icon><Plus /></el-icon>发布信息</router-link>
      </div>
      </div>
    </el-header>
    <el-main class="main">
      <router-view v-slot="{ Component }">
        <KeepAlive include="Assistant"><component :is="Component" /></KeepAlive>
      </router-view>
    </el-main>
  </el-container>
</template>

<script setup>
import { onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowDown, Bell, Plus } from '@element-plus/icons-vue'
import BrandMark from './components/BrandMark.vue'
import { useAuthStore } from './stores/auth'
import { useNotificationStore } from './stores/notifications'

const router = useRouter()
const auth = useAuthStore()
const notifyStore = useNotificationStore()

const onCommand = (cmd) => {
  if (cmd === 'logout') {
    auth.logout()
    notifyStore.unread = 0
    router.push('/')
  } else {
    router.push(`/${cmd}`)
  }
}

watch(
  () => auth.token,
  () => notifyStore.refresh()
)

onMounted(() => {
  notifyStore.refresh()
})
</script>
