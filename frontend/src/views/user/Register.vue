
<template>
  <div class="register-page">
    <div class="register-card">
      <div class="register-title">
        <h2>校园二手交易平台</h2>
        <p>{{ role === 'USER' ? '创建你的普通用户账号' : '申请开通商家账号' }}</p>
      </div>

      <!-- 注册身份选择 -->
      <div class="role-select">
        <div class="role-label">选择注册身份</div>
        <el-radio-group v-model="role" @change="handleRoleChange" class="role-group">
          <el-radio-button value="USER">普通用户注册</el-radio-button>
          <el-radio-button value="MERCHANT">商家注册</el-radio-button>
        </el-radio-group>
      </div>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
      >
        <el-form-item label="姓名 / 用户名" prop="username">
          <el-input v-model="form.username" placeholder="请输入姓名或用户名" />
        </el-form-item>

        <el-form-item label="手机号" prop="phone">
          <el-input
            v-model="form.phone"
            maxlength="11"
            placeholder="请输入手机号"
          />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            placeholder="请输入6至20位密码"
          />
        </el-form-item>

        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" placeholder="请输入邮箱" />
        </el-form-item>

        <el-form-item label="所在城市" prop="city">
          <el-input v-model="form.city" placeholder="请输入所在城市" />
        </el-form-item>

        <el-form-item label="性别" prop="gender">
          <el-select
            v-model="form.gender"
            placeholder="请选择性别"
            style="width: 100%"
          >
            <el-option label="男" value="男" />
            <el-option label="女" value="女" />
            <el-option label="其他" value="其他" />
          </el-select>
        </el-form-item>

        <el-form-item label="银行账号" prop="bankAccount">
          <el-input
            v-model="form.bankAccount"
            maxlength="16"
            placeholder="请输入16位数字银行账号"
          />
        </el-form-item>

        <!-- 商家专属资料 -->
        <template v-if="role === 'MERCHANT'">
          <div class="merchant-notice">
            <strong>商家专属资料</strong>
            <p>商家注册需要上传营业执照和身份证图片，提交后由管理员审核。</p>
          </div>

          <el-form-item label="营业执照图片">
            <el-upload
              :key="'license-' + uploadKey"
              :auto-upload="false"
              :limit="1"
              accept="image/*"
              :on-change="handleLicenseChange"
              :on-remove="handleLicenseRemove"
              list-type="picture"
            >
              <el-button type="primary" plain>
                上传营业执照
              </el-button>
              <template #tip>
                <div class="upload-tip">请上传清晰的营业执照图片</div>
              </template>
            </el-upload>
          </el-form-item>

          <el-form-item label="身份证图片">
            <el-upload
              :key="'idcard-' + uploadKey"
              :auto-upload="false"
              :limit="1"
              accept="image/*"
              :on-change="handleIdCardChange"
              :on-remove="handleIdCardRemove"
              list-type="picture"
            >
              <el-button type="primary" plain>
                上传身份证
              </el-button>
              <template #tip>
                <div class="upload-tip">请上传清晰的身份证图片</div>
              </template>
            </el-upload>
          </el-form-item>
        </template>

        <!-- 图片验证码 -->
        <el-form-item label="图片验证码" prop="captchaCode">
          <div class="captcha-row">
            <el-input
              v-model="form.captchaCode"
              maxlength="6"
              placeholder="请输入图片中的字符"
            />

            <img
              v-if="captchaImage"
              :src="captchaImage"
              class="captcha-image"
              alt="图片验证码"
              @click="getCaptcha"
            />

            <el-button
              v-else
              @click="getCaptcha"
              :loading="captchaLoading"
            >
              获取验证码
            </el-button>
          </div>
          <div class="captcha-tip">点击图片可以刷新验证码</div>
        </el-form-item>

        <el-button
          type="primary"
          class="register-button"
          :loading="loading"
          @click="handleRegister"
        >
          {{ role === 'USER' ? '立即注册' : '提交商家注册申请' }}
        </el-button>
      </el-form>

      <div class="register-footer">
        已有账号？
        <router-link to="/login">立即登录</router-link>
        <span @click="$router.push('/')" class="back-home">返回首页</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '../../api/request'

const router = useRouter()

const formRef = ref(null)
const loading = ref(false)
const captchaLoading = ref(false)
const captchaImage = ref('')

// USER：普通用户
// MERCHANT：商家
const role = ref('USER')

// 用于切换注册身份时重新创建上传组件
const uploadKey = ref(0)

// 商家证件文件
const businessLicenseFile = ref(null)
const idCardFile = ref(null)

const form = reactive({
  username: '',
  phone: '',
  password: '',
  email: '',
  city: '',
  gender: '',
  bankAccount: '',
  captchaId: '',
  captchaCode: ''
})

const rules = {
  username: [
    { required: true, message: '请输入姓名或用户名', trigger: 'blur' },
    { min: 2, max: 20, message: '姓名或用户名长度为2至20位', trigger: 'blur' }
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    {
      pattern: /^1[3-9]\d{9}$/,
      message: '手机号格式不正确',
      trigger: 'blur'
    }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度为6至20位', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    {
      type: 'email',
      message: '请输入正确的邮箱地址',
      trigger: 'blur'
    }
  ],
  city: [
    { required: true, message: '请输入所在城市', trigger: 'blur' }
  ],
  gender: [
    { required: true, message: '请选择性别', trigger: 'change' }
  ],
  bankAccount: [
    { required: true, message: '请输入银行账号', trigger: 'blur' },
    {
      pattern: /^\d{16}$/,
      message: '银行账号必须为16位数字',
      trigger: 'blur'
    }
  ],
  captchaCode: [
    { required: true, message: '请输入图片验证码', trigger: 'blur' },
    { min: 4, max: 6, message: '验证码长度不正确', trigger: 'blur' }
  ]
}

// 切换注册身份
function handleRoleChange() {
  businessLicenseFile.value = null
  idCardFile.value = null
  uploadKey.value++

  formRef.value?.clearValidate()
}

// 选择营业执照
function handleLicenseChange(uploadFile) {
  businessLicenseFile.value = uploadFile.raw || null
}

// 删除营业执照
function handleLicenseRemove() {
  businessLicenseFile.value = null
}

// 选择身份证
function handleIdCardChange(uploadFile) {
  idCardFile.value = uploadFile.raw || null
}

// 删除身份证
function handleIdCardRemove() {
  idCardFile.value = null
}

// 获取图片验证码
async function getCaptcha() {
  captchaLoading.value = true

  try {
    const res = await request.get('/user/captcha')

    form.captchaId = res.captchaId
    captchaImage.value = res.image
    form.captchaCode = ''

  } catch (error) {
    console.error('获取验证码失败：', error)
    ElMessage.error('获取图片验证码失败，请重试')
  } finally {
    captchaLoading.value = false
  }
}

// 普通用户注册
async function registerUser() {
  const data = {
    username: form.username,
    phone: form.phone,
    password: form.password,
    email: form.email,
    city: form.city,
    gender: form.gender,
    bankAccount: form.bankAccount,
    captchaId: form.captchaId,
    captchaCode: form.captchaCode
  }

  return await request.post('/user/register', data)
}

// 商家注册
async function registerMerchant() {
  const formData = new FormData()

  formData.append('username', form.username)
  formData.append('phone', form.phone)
  formData.append('password', form.password)
  formData.append('email', form.email)
  formData.append('city', form.city)
  formData.append('gender', form.gender)
  formData.append('bankAccount', form.bankAccount)

  formData.append('captchaId', form.captchaId)
  formData.append('captchaCode', form.captchaCode)

  formData.append('businessLicense', businessLicenseFile.value)
  formData.append('idCard', idCardFile.value)

  return await request.post('/user/merchant/register', formData)
}

// 提交注册
async function handleRegister() {
  if (!formRef.value) return

  try {
    await formRef.value.validate()
  } catch {
    return
  }

  if (!form.captchaId) {
    ElMessage.warning('请先获取图片验证码')
    await getCaptcha()
    return
  }

  // 商家必须上传两种证件
  if (role.value === 'MERCHANT') {
    if (!businessLicenseFile.value) {
      ElMessage.warning('请上传营业执照图片')
      return
    }

    if (!idCardFile.value) {
      ElMessage.warning('请上传身份证图片')
      return
    }
  }

  loading.value = true

  try {
    let res

    if (role.value === 'MERCHANT') {
      res = await registerMerchant()
    } else {
      res = await registerUser()
    }

    ElMessage.success(
      res?.message ||
      (role.value === 'MERCHANT'
        ? '商家注册申请提交成功，请等待管理员审核'
        : '注册申请提交成功，请等待管理员审核')
    )

    router.push('/login')

  } catch (error) {
    console.error('注册失败：', error)

    ElMessage.error(
      error.response?.data?.message ||
      error.response?.data ||
      '注册失败，请检查填写的信息'
    )

    // 验证码可能已经失效，重新获取
    await getCaptcha()

  } finally {
    loading.value = false
  }
}

onMounted(() => {
  getCaptcha()
})
</script>

<style scoped>
.register-page {
  min-height: 100vh;
  padding: 40px 15px;
  display: flex;
  justify-content: center;
  align-items: center;
  background: linear-gradient(135deg, #e8f2ff, #f5f7fb);
}

.register-card {
  width: 460px;
  max-width: 100%;
  padding: 35px;
  background: white;
  border-radius: 14px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.08);
}

.register-title {
  text-align: center;
  margin-bottom: 25px;
}

.register-title h2 {
  color: #303133;
}

.register-title p {
  color: #909399;
  font-size: 14px;
}

.role-select {
  margin-bottom: 24px;
  text-align: center;
}

.role-label {
  margin-bottom: 12px;
  font-size: 14px;
  color: #606266;
}

.role-group {
  width: 100%;
  display: flex;
}

.role-group :deep(.el-radio-button) {
  flex: 1;
}

.role-group :deep(.el-radio-button__inner) {
  width: 100%;
}

.merchant-notice {
  margin: 8px 0 18px;
  padding: 14px;
  border-radius: 8px;
  background: #f0f7ff;
  color: #409eff;
}

.merchant-notice strong {
  font-size: 14px;
}

.merchant-notice p {
  margin: 7px 0 0;
  color: #606266;
  font-size: 12px;
  line-height: 1.6;
}

.upload-tip {
  margin-top: 6px;
  color: #909399;
  font-size: 12px;
}

.captcha-row {
  display: flex;
  gap: 12px;
  width: 100%;
}

.captcha-row .el-input {
  flex: 1;
}

.captcha-image {
  width: 140px;
  height: 40px;
  object-fit: contain;
  cursor: pointer;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
}

.captcha-tip {
  margin-top: 5px;
  font-size: 12px;
  color: #909399;
}

.register-button {
  width: 100%;
  height: 42px;
  margin-top: 10px;
}

.register-footer {
  text-align: center;
  margin-top: 22px;
  color: #606266;
  font-size: 14px;
}

.register-footer a,
.back-home {
  color: #409eff;
  text-decoration: none;
  cursor: pointer;
  margin-left: 8px;
}

@media (max-width: 480px) {
  .register-card {
    padding: 24px 18px;
  }
}
</style>
