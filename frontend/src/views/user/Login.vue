
<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-title">
        <h2>校园二手交易平台</h2>
        <p>欢迎回来，请登录你的账号</p>
      </div>

      <el-form
        ref="loginFormRef"
        :model="loginForm"
        :rules="rules"
        label-position="top"
        @keyup.enter="handleLogin"
      >
        <el-form-item label="手机号" prop="phone">
          <el-input
            v-model="loginForm.phone"
            placeholder="请输入注册手机号"
            maxlength="11"
            clearable
          />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="请输入密码"
            show-password
          />
        </el-form-item>

        <el-button
          type="primary"
          class="login-button"
          :loading="loading"
          @click="handleLogin"
        >
          登 录
        </el-button>
      </el-form>

      <div class="login-footer">
        <span>还没有账号？</span>
        <router-link to="/register">立即注册</router-link>
        <span class="back-home" @click="$router.push('/')">
          返回首页
        </span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '../../api/request'

const router = useRouter()
const loginFormRef = ref(null)
const loading = ref(false)

const loginForm = reactive({
  phone: '',
  password: ''
})

const rules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    {
      pattern: /^1[3-9]\d{9}$/,
      message: '请输入正确的手机号',
      trigger: 'blur'
    }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    {
      min: 6,
      max: 20,
      message: '密码长度为6至20位',
      trigger: 'blur'
    }
  ]
}

async function handleLogin() {
  if (!loginFormRef.value) return

  try {
    await loginFormRef.value.validate()
  } catch {
    return
  }

  loading.value = true

  try {
    const res = await request.post('/user/login', {
      phone: loginForm.phone,
      password: loginForm.password
    })

    if (!res || !res.token) {
      ElMessage.error(res?.message || '登录失败，服务器未返回令牌')
      return
    }

    // 保存登录信息
    localStorage.setItem('token', res.token)
    localStorage.setItem('userId', String(res.userId))
    localStorage.setItem('username', res.username)
    localStorage.setItem('role', res.role)

    ElMessage.success('登录成功！')

    /// 根据角色进入对应页面
     if (res.role === 'ADMIN') {
       router.push('/admin')
     } else if (res.role === 'MERCHANT') {
       router.push('/merchant')
     } else {
       router.push('/')
     }

  } catch (error) {
    ElMessage.error(
      error.response?.data?.message || '登录失败，请检查手机号和密码'
    )
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background: linear-gradient(135deg, #e8f2ff, #f5f7fb);
}

.login-card {
  width: 400px;
  padding: 40px;
  background: #fff;
  border-radius: 14px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.08);
}

.login-title {
  text-align: center;
  margin-bottom: 30px;
}

.login-title h2 {
  color: #303133;
  margin-bottom: 10px;
}

.login-title p {
  color: #909399;
  font-size: 14px;
}

.login-button {
  width: 100%;
  margin-top: 10px;
  height: 42px;
}

.login-footer {
  margin-top: 24px;
  text-align: center;
  font-size: 14px;
  color: #606266;
}

.login-footer a {
  color: #409eff;
  text-decoration: none;
  margin-left: 5px;
}

.back-home {
  margin-left: 18px;
  color: #409eff;
  cursor: pointer;
}
</style>