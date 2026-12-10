<template>
  <div class="page login-page">
    <div class="login-layout">
    <div class="login-visual"><img :src="heroPhoto" alt="" /></div>
    <el-card shadow="never" class="auth-card">
      <h1 class="auth-title">{{ tab === 'login' ? '登录' : '注册' }}</h1>
      <el-tabs v-model="tab" stretch>
        <el-tab-pane label="登录" name="login" />
        <el-tab-pane label="注册" name="register" />
      </el-tabs>

      <!-- 登录 -->
      <el-form v-if="tab === 'login'" ref="loginFormRef" :model="loginForm" :rules="loginRules" label-width="0" @keyup.enter="onLogin">
        <el-form-item prop="studentNo">
          <el-input v-model="loginForm.studentNo" placeholder="学号" size="large">
            <template #prefix><el-icon><User /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="loginForm.password" type="password" placeholder="密码" size="large" show-password>
            <template #prefix><el-icon><Lock /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-button type="primary" size="large" class="submit-btn" :loading="submitting" @click="onLogin">登录</el-button>
      </el-form>

      <!-- 注册 -->
      <el-form v-else ref="registerFormRef" :model="registerForm" :rules="registerRules" label-width="0">
        <el-form-item prop="studentNo">
          <el-input v-model="registerForm.studentNo" placeholder="学号" size="large" />
        </el-form-item>
        <el-form-item prop="name">
          <el-input v-model="registerForm.name" placeholder="姓名" size="large" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="registerForm.password" type="password" placeholder="密码" size="large" show-password />
        </el-form-item>
        <el-form-item prop="confirmPassword">
          <el-input v-model="registerForm.confirmPassword" type="password" placeholder="确认密码" size="large" show-password />
        </el-form-item>
        <el-form-item prop="contact">
          <el-input v-model="registerForm.contact" placeholder="联系方式（必填，用于交接联系）" size="large" />
        </el-form-item>
        <el-form-item prop="studentCardNo">
          <el-input v-model="registerForm.studentCardNo" placeholder="学生卡号（选填，管理员认证后可发学生卡专区）" size="large" />
        </el-form-item>
        <el-button type="primary" size="large" class="submit-btn" :loading="submitting" @click="onRegister">注册</el-button>
      </el-form>

      <div class="demo-accounts">
        <div class="demo-head">
          <span>演示账号</span>
          <em>点击自动填入</em>
        </div>
        <button
          v-for="a in demoAccounts"
          :key="a.no"
          type="button"
          class="demo-row"
          @click="fillDemo(a)"
        >
          <span class="demo-role">{{ a.role }}</span>
          <span class="demo-main"><strong>{{ a.no }}</strong><em>{{ a.name }}</em></span>
          <span class="demo-fill" aria-hidden="true">填入 →</span>
        </button>
      </div>
    </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import heroPhoto from '../assets/campus-hero.jpg'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const isMock = import.meta.env.VITE_USE_MOCK === 'true'

const demoAccounts = isMock
  ? [
      { role: '管理员', no: 'admin', password: '123456', name: '管理员' },
      { role: '学生', no: '2021001', password: '123456', name: '张三' },
      { role: '学生', no: '2021002', password: '123456', name: '李四' },
      { role: '学生', no: '2021003', password: '123456', name: '王五' }
    ]
  : [
      { role: '管理员', no: 'admin', password: 'admin123456', name: '管理员' },
      { role: '学生', no: '2023001', password: '123456', name: '张三 · 已认证' },
      { role: '学生', no: '2023002', password: '123456', name: '李四' },
      { role: '学生', no: '2023003', password: '123456', name: '王五' }
    ]

const tab = ref('login')
const submitting = ref(false)

const loginFormRef = ref(null)
const registerFormRef = ref(null)

const loginForm = reactive({ studentNo: '', password: '' })
const registerForm = reactive({ studentNo: '', name: '', password: '', confirmPassword: '', contact: '', studentCardNo: '' })

const loginRules = {
  studentNo: [{ required: true, message: '请输入学号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const registerRules = {
  studentNo: [{ required: true, message: '请输入学号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        value === registerForm.password ? callback() : callback(new Error('两次输入的密码不一致'))
      },
      trigger: 'blur'
    }
  ],
  contact: [
    { required: true, message: '请输入联系方式', trigger: 'blur' },
    { max: 128, message: '联系方式不能超过 128 字', trigger: 'blur' }
  ]
}

const fillDemo = (account) => {
  tab.value = 'login'
  loginForm.studentNo = account.no
  loginForm.password = account.password
}

const afterLogin = () => {
  const redirect = route.query.redirect
  router.push(typeof redirect === 'string' && redirect.startsWith('/') ? redirect : auth.isAdmin ? '/admin' : '/')
}

const onLogin = () => {
  loginFormRef.value.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      await auth.login({ studentNo: loginForm.studentNo, password: loginForm.password })
      ElMessage.success('登录成功')
      afterLogin()
    } catch (e) {
      ElMessage.error(e.message || '登录失败')
    } finally {
      submitting.value = false
    }
  })
}

const onRegister = () => {
  registerFormRef.value.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      await auth.register({
        studentNo: registerForm.studentNo,
        name: registerForm.name,
        password: registerForm.password,
        contact: registerForm.contact,
        studentCardNo: registerForm.studentCardNo || undefined
      })
      ElMessage.success('注册成功，请登录')
      loginForm.studentNo = registerForm.studentNo
      loginForm.password = ''
      tab.value = 'login'
    } catch (e) {
      ElMessage.error(e.message || '注册失败')
    } finally {
      submitting.value = false
    }
  })
}
</script>

<style scoped>
.login-page { max-width: 1110px; }
.login-layout { display: grid; grid-template-columns: 1fr 1fr; border: 1px solid var(--line); border-radius: var(--radius-lg); overflow: hidden; background: var(--surface); }
.login-visual { position: relative; background: var(--bg-deep); }
.login-visual img { position: absolute; width: 100%; height: 100%; object-fit: cover; object-position: 61% 50%; }
.login-layout .auth-card { width: 100%; max-width: none; margin: 0; border: 0; border-radius: 0; }
.login-layout .auth-card :deep(.el-card__body) { padding: clamp(20px, 3.5vw, 43px); }
.auth-title {
  text-align: left;
  font-size: 30px;
  color: var(--ink);
  margin: 8px 0 4px;
}

.submit-btn {
  width: 100%;
}

.demo-accounts {
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px dashed var(--line);
}

.demo-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 9px;
  color: var(--ink-soft);
  font-size: 12px;
  font-weight: 600;
}

.demo-head em {
  color: var(--muted);
  font-style: normal;
  font-size: 10.5px;
  font-weight: 400;
}

.demo-row {
  width: 100%;
  display: grid;
  grid-template-columns: 54px 1fr auto;
  align-items: center;
  gap: 10px;
  padding: 9px 12px;
  margin-bottom: 6px;
  border: none;
  border-radius: 12px;
  background: var(--surface-soft);
  color: var(--ink-soft);
  font-family: inherit;
  font-size: 12px;
  text-align: left;
  cursor: pointer;
  transition: background 0.18s ease;
}

.demo-row:hover {
  background: var(--accent-soft);
}

.demo-role {
  color: var(--accent);
  font-weight: 600;
}

.demo-main {
  display: flex;
  align-items: baseline;
  gap: 8px;
  min-width: 0;
}

.demo-main strong {
  color: var(--ink);
  font-size: 12.5px;
}

.demo-main em {
  color: var(--muted);
  font-style: normal;
  font-size: 10.5px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.demo-fill {
  color: var(--accent);
  font-size: 11px;
  font-weight: 600;
}

@media (max-width: 690px) {
  .login-layout { grid-template-columns: 1fr; }
  .login-visual { display: none; }
}
</style>
