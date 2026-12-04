

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Wallet,
  Coin,
  ShoppingCart,
  Document,
  Refresh,
  SwitchButton,
  ArrowLeft,
  Goods,
  Shop,
  TrendCharts,
  Setting
} from '@element-plus/icons-vue'
import { getWallet } from '../../api/wallet'
import {
  getMyProfile,
  updateMyProfile,
  changeMyPassword
} from '../../api/profile'

const router = useRouter()

const username = ref(localStorage.getItem('username') || '商家')
const userId = ref(localStorage.getItem('userId') || '--')
const role = ref(localStorage.getItem('role') || 'USER')

const walletInfo = ref({
  balance: 0,
  frozenBalance: 0,
  availableBalance: 0,
  points: 0,
  redeemableAmount: 0,
  totalRecharge: 0,
  totalConsumption: 0,
  pointsRule: '100积分抵扣1元'
})

const loading = ref(false)
const profileLoading = ref(false)
const profileDialogVisible = ref(false)
const passwordDialogVisible = ref(false)
const savingProfile = ref(false)
const changingPassword = ref(false)

const profileForm = reactive({
  username: '',
  phone: '',
  email: '',
  city: '',
  gender: ''
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

function money(value) {
  return Number(value ?? 0).toFixed(2)
}

function getResponseData(response) {
  return response?.data ?? response
}

function getErrorMessage(error, fallback) {
  return error?.response?.data?.message
    || error?.message
    || fallback
}

async function loadWallet() {
  loading.value = true

  try {
    const response = await getWallet()
    const data = getResponseData(response)

    walletInfo.value = {
      ...walletInfo.value,
      ...(data || {})
    }
  } catch (error) {
    console.error('获取钱包信息失败：', error)
    ElMessage.error('钱包信息加载失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

// 获取个人资料
async function loadProfile() {
  profileLoading.value = true

  try {
    const response = await getMyProfile()
    const data = getResponseData(response)

    Object.assign(profileForm, {
      username: data.username || '',
      phone: data.phone || '',
      email: data.email || '',
      city: data.city || '',
      gender: data.gender || ''
    })

    username.value = data.username || username.value
  } catch (error) {
    console.error('获取个人资料失败：', error)
    ElMessage.error(getErrorMessage(error, '个人资料加载失败'))
  } finally {
    profileLoading.value = false
  }
}

// 打开个人资料
async function openProfile() {
  await loadProfile()
  profileDialogVisible.value = true
}

// 保存个人资料
async function saveProfile() {
  if (!profileForm.username.trim()) {
    ElMessage.warning('用户名不能为空')
    return
  }

  savingProfile.value = true

  try {
    const response = await updateMyProfile({
      username: profileForm.username.trim(),
      email: profileForm.email,
      city: profileForm.city,
      gender: profileForm.gender
    })

    const data = getResponseData(response)
    const updatedProfile = data.profile || profileForm

    username.value = updatedProfile.username || profileForm.username
    localStorage.setItem('username', username.value)

    ElMessage.success(data.message || '个人资料修改成功')
    profileDialogVisible.value = false
  } catch (error) {
    console.error('修改个人资料失败：', error)
    ElMessage.error(getErrorMessage(error, '个人资料修改失败'))
  } finally {
    savingProfile.value = false
  }
}

// 打开修改密码窗口
function openPasswordDialog() {
  passwordForm.oldPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  passwordDialogVisible.value = true
}

// 修改密码
async function submitPassword() {
  if (!passwordForm.oldPassword) {
    ElMessage.warning('请输入原密码')
    return
  }

  if (!passwordForm.newPassword) {
    ElMessage.warning('请输入新密码')
    return
  }

  if (passwordForm.newPassword.length < 6 || passwordForm.newPassword.length > 20) {
    ElMessage.warning('新密码长度必须为6至20位')
    return
  }

  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }

  changingPassword.value = true

  try {
    const response = await changeMyPassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })

    const data = getResponseData(response)

    ElMessage.success(data.message || '密码修改成功')
    passwordDialogVisible.value = false
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
  } catch (error) {
    console.error('修改密码失败：', error)
    ElMessage.error(getErrorMessage(error, '密码修改失败'))
  } finally {
    changingPassword.value = false
  }
}

function goTo(path) {
  router.push(path)
}

async function logout() {
  try {
    await ElMessageBox.confirm(
      '确定退出当前商家账号吗？',
      '退出登录',
      {
        confirmButtonText: '确定退出',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    localStorage.removeItem('token')
    localStorage.removeItem('userId')
    localStorage.removeItem('username')
    localStorage.removeItem('role')

    ElMessage.success('已退出登录')
    router.push('/login')
  } catch {
    // 用户取消退出
  }
}

onMounted(() => {
  if (!localStorage.getItem('token')) {
    ElMessage.warning('请先登录')
    router.replace('/login')
    return
  }

  if (role.value !== 'MERCHANT') {
    ElMessage.error('当前账号不是商家账号')
    router.replace('/')
    return
  }

  loadWallet()
})
</script>


<template>
  <div class="merchant-page">
    <header class="topbar">
      <div class="brand" @click="goTo('/')">
        <span class="brand-icon">校</span>
        <span>校园二手交易平台</span>
        <el-tag type="success">商家中心</el-tag>
      </div>

      <div class="top-actions">
        <span @click="goTo('/')">
          <el-icon><ArrowLeft /></el-icon>
          返回商城
        </span>

        <span class="logout" @click="logout">
          <el-icon><SwitchButton /></el-icon>
          退出登录
        </span>
      </div>
    </header>

    <main class="main">
      <section class="welcome">
        <div class="avatar">
          <el-icon><Shop /></el-icon>
        </div>

        <div class="welcome-info">
          <h1>欢迎回来，{{ username }}</h1>
          <p>欢迎使用校园二手交易平台商家工作台</p>

          <div class="account-tags">
            <el-tag type="success">商家账号</el-tag>
            <el-tag type="info">商家ID：{{ userId }}</el-tag>
          </div>
        </div>

        <div class="welcome-right">
          <div class="welcome-date">商家工作台</div>
          <div class="welcome-tip">管理商品 · 处理订单 · 查看资金</div>
        </div>
      </section>

      <section class="quick-section">
        <div class="section-title">
          <div>
            <h2>商家经营入口</h2>
            <p>快速进入商家日常经营功能</p>
          </div>
        </div>

        <div class="quick-grid">
          <div class="quick-card" @click="goTo('/merchant/products')">
            <div class="quick-icon blue">
              <el-icon><Goods /></el-icon>
            </div>
            <div class="quick-info">
              <h3>商品管理</h3>
              <p>管理商品、查看上下架状态</p>
            </div>
            <span class="arrow">›</span>
          </div>

          <div class="quick-card" @click="goTo('/merchant/publish')">
            <div class="quick-icon green">
              <el-icon><Shop /></el-icon>
            </div>
            <div class="quick-info">
              <h3>发布商品</h3>
              <p>发布二手商品，上传商品图片</p>
            </div>
            <span class="arrow">›</span>
          </div>

          <div class="quick-card" @click="goTo('/orders')">
            <div class="quick-icon orange">
              <el-icon><Document /></el-icon>
            </div>
            <div class="quick-info">
              <h3>订单管理</h3>
              <p>查看订单并处理交易</p>
            </div>
            <span class="arrow">›</span>
          </div>

          <!-- 修改：资金管理现在跳转到商家资金管理页面 -->
          <div class="quick-card" @click="goTo('/merchant/funds')">
            <div class="quick-icon purple">
              <el-icon><TrendCharts /></el-icon>
            </div>
            <div class="quick-info">
              <h3>资金管理</h3>
              <p>查看交易金额、手续费和结算收入</p>
            </div>
            <span class="arrow">›</span>
          </div>
        </div>
      </section>

      <section class="wallet-section">
        <div class="section-title">
          <div>
            <h2>商家钱包</h2>
            <p>查看店铺交易资金和积分情况</p>
          </div>

          <el-button
            text
            type="primary"
            :loading="loading"
            @click="loadWallet"
          >
            <el-icon><Refresh /></el-icon>
            刷新数据
          </el-button>
        </div>

        <div v-loading="loading" class="wallet-grid">
          <div class="wallet-card balance-card">
            <div class="card-top">
              <span>账户余额</span>
              <el-icon><Wallet /></el-icon>
            </div>
            <div class="amount">
              ¥{{ money(walletInfo.balance) }}
            </div>
            <p>当前钱包总余额</p>
          </div>

          <div class="wallet-card available-card">
            <div class="card-top">
              <span>可用余额</span>
              <el-icon><Coin /></el-icon>
            </div>
            <div class="amount">
              ¥{{ money(walletInfo.availableBalance) }}
            </div>
            <p>当前可用于交易的余额</p>
          </div>

          <div class="wallet-card frozen-card">
            <div class="card-top">
              <span>冻结金额</span>
              <el-icon><Wallet /></el-icon>
            </div>
            <div class="amount">
              ¥{{ money(walletInfo.frozenBalance) }}
            </div>
            <p>当前冻结资金</p>
          </div>

          <div class="wallet-card points-card">
            <div class="card-top">
              <span>账户积分</span>
              <el-icon><Coin /></el-icon>
            </div>
            <div class="amount">
              {{ walletInfo.points ?? 0 }}
              <small>积分</small>
            </div>
            <p>{{ walletInfo.pointsRule }}</p>
          </div>
        </div>
      </section>

      <section class="detail-section">
        <div class="section-title">
          <div>
            <h2>资金统计</h2>
            <p>商家钱包资金明细</p>
          </div>
        </div>

        <div class="detail-grid">
          <div class="detail-item">
            <span>累计充值</span>
            <strong>¥{{ money(walletInfo.totalRecharge) }}</strong>
          </div>

          <div class="detail-item">
            <span>累计消费</span>
            <strong>¥{{ money(walletInfo.totalConsumption) }}</strong>
          </div>

          <div class="detail-item">
            <span>积分可抵扣金额</span>
            <strong class="green-text">
              ¥{{ money(walletInfo.redeemableAmount) }}
            </strong>
          </div>
        </div>
      </section>

      <section class="other-section">
        <div class="section-title">
          <div>
            <h2>其他功能</h2>
            <p>商城及账户相关功能</p>
          </div>
        </div>


<div class="other-grid">
  <div class="other-card" @click="goTo('/')">
    <el-icon><ShoppingCart /></el-icon>
    <div>
      <h3>浏览商城</h3>
      <p>查看平台商品</p>
    </div>
  </div>

  <div class="other-card" @click="goTo('/orders')">
    <el-icon><Document /></el-icon>
    <div>
      <h3>我的订单</h3>
      <p>查看订单交易记录</p>
    </div>
  </div>

  <div class="other-card" @click="openProfile">
    <el-icon><Setting /></el-icon>
    <div>
      <h3>个人资料</h3>
      <p>查看和修改个人信息</p>
    </div>
  </div>

  <div class="other-card" @click="openPasswordDialog">
    <el-icon><Setting /></el-icon>
    <div>
      <h3>修改密码</h3>
      <p>修改当前账号登录密码</p>
    </div>
  </div>
</div>

      </section>
    </main>

<!-- 个人资料弹窗 -->
<el-dialog
  v-model="profileDialogVisible"
  title="我的个人资料"
  width="500px"
  destroy-on-close
>
  <div v-loading="profileLoading">
    <el-form
      :model="profileForm"
      label-width="90px"
    >
      <el-form-item label="用户名">
        <el-input
          v-model="profileForm.username"
          maxlength="30"
          placeholder="请输入用户名"
        />
      </el-form-item>

      <el-form-item label="手机号">
        <el-input
          v-model="profileForm.phone"
          disabled
        />
      </el-form-item>

      <el-form-item label="邮箱">
        <el-input
          v-model="profileForm.email"
          maxlength="100"
          placeholder="请输入邮箱"
        />
      </el-form-item>

      <el-form-item label="所在城市">
        <el-input
          v-model="profileForm.city"
          maxlength="50"
          placeholder="请输入所在城市"
        />
      </el-form-item>

      <el-form-item label="性别">
        <el-select
          v-model="profileForm.gender"
          placeholder="请选择性别"
          style="width: 100%"
          clearable
        >
          <el-option label="男" value="男" />
          <el-option label="女" value="女" />
          <el-option label="保密" value="保密" />
        </el-select>
      </el-form-item>
    </el-form>
  </div>

  <template #footer>
    <el-button @click="profileDialogVisible = false">
      取消
    </el-button>
    <el-button
      type="primary"
      :loading="savingProfile"
      @click="saveProfile"
    >
      保存修改
    </el-button>
  </template>
</el-dialog>

<!-- 修改密码弹窗 -->
<el-dialog
  v-model="passwordDialogVisible"
  title="修改登录密码"
  width="500px"
>
  <el-form
    :model="passwordForm"
    label-width="100px"
  >
    <el-form-item label="原密码">
      <el-input
        v-model="passwordForm.oldPassword"
        type="password"
        show-password
        placeholder="请输入原密码"
      />
    </el-form-item>

    <el-form-item label="新密码">
      <el-input
        v-model="passwordForm.newPassword"
        type="password"
        show-password
        maxlength="20"
        placeholder="请输入6至20位新密码"
      />
    </el-form-item>

    <el-form-item label="确认新密码">
      <el-input
        v-model="passwordForm.confirmPassword"
        type="password"
        show-password
        maxlength="20"
        placeholder="请再次输入新密码"
      />
    </el-form-item>
  </el-form>

  <template #footer>
    <el-button @click="passwordDialogVisible = false">
      取消
    </el-button>
    <el-button
      type="primary"
      :loading="changingPassword"
      @click="submitPassword"
    >
      确认修改
    </el-button>
  </template>
</el-dialog>


    <footer class="footer">
      校园二手交易平台 · 商家工作台
    </footer>
  </div>
</template>

<style scoped>
.merchant-page {
  min-height: 100vh;
  background: #f5f7fa;
  color: #303133;
}

.topbar {
  min-height: 68px;
  padding: 0 8%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: white;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.04);
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 20px;
  font-weight: 700;
  cursor: pointer;
}

.brand-icon {
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  border-radius: 10px;
  background: #409eff;
  color: white;
}

.top-actions {
  display: flex;
  gap: 25px;
}

.top-actions span {
  display: flex;
  align-items: center;
  gap: 5px;
  color: #606266;
  cursor: pointer;
}

.top-actions span:hover {
  color: #409eff;
}

.top-actions .logout:hover {
  color: #f56c6c;
}

.main {
  max-width: 1150px;
  margin: 30px auto;
  padding: 0 20px;
}

.welcome {
  display: flex;
  align-items: center;
  gap: 22px;
  padding: 30px;
  border-radius: 16px;
  background: linear-gradient(110deg, #e8f3ff, #d9eaff);
}

.avatar {
  width: 82px;
  height: 82px;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: white;
  color: #409eff;
  font-size: 40px;
}

.welcome-info {
  flex: 1;
}

.welcome-info h1 {
  margin: 0 0 8px;
  font-size: 25px;
}

.welcome-info p {
  color: #606266;
  margin: 0 0 14px;
}

.account-tags {
  display: flex;
  gap: 10px;
}

.welcome-right {
  text-align: right;
  color: #409eff;
}

.welcome-date {
  font-size: 19px;
  font-weight: 700;
}

.welcome-tip {
  margin-top: 8px;
  color: #606266;
  font-size: 12px;
}

.quick-section,
.wallet-section,
.detail-section,
.other-section {
  margin-top: 30px;
}

.section-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
}

.section-title h2 {
  margin: 0 0 7px;
  font-size: 21px;
}

.section-title p {
  margin: 0;
  color: #909399;
  font-size: 13px;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 18px;
}

.quick-card {
  display: flex;
  align-items: center;
  gap: 17px;
  padding: 22px;
  background: white;
  border-radius: 13px;
  cursor: pointer;
  transition: 0.2s;
}

.quick-card:hover,
.other-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.07);
}

.quick-icon {
  width: 52px;
  height: 52px;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  border-radius: 13px;
  font-size: 25px;
}

.quick-icon.blue {
  background: #ecf5ff;
  color: #409eff;
}

.quick-icon.green {
  background: #f0f9eb;
  color: #67c23a;
}

.quick-icon.orange {
  background: #fdf6ec;
  color: #e6a23c;
}

.quick-icon.purple {
  background: #f4f0ff;
  color: #8e6de9;
}

.quick-info {
  flex: 1;
}

.quick-info h3,
.other-card h3 {
  margin: 0 0 8px;
  font-size: 16px;
}

.quick-info p,
.other-card p {
  margin: 0;
  color: #909399;
  font-size: 12px;
}

.arrow {
  color: #c0c4cc;
  font-size: 25px;
}

.wallet-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 18px;
}

.wallet-card {
  min-height: 155px;
  padding: 22px;
  border-radius: 13px;
  background: white;
  box-shadow: 0 3px 12px rgba(0, 0, 0, 0.03);
}

.card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #606266;
}

.card-top .el-icon {
  font-size: 23px;
  color: #409eff;
}

.amount {
  margin-top: 20px;
  color: #303133;
  font-size: 27px;
  font-weight: 700;
}

.amount small {
  font-size: 13px;
  font-weight: 400;
}

.wallet-card p {
  margin: 10px 0 0;
  color: #909399;
  font-size: 12px;
}

.points-card .amount {
  color: #e6a23c;
}

.frozen-card .amount {
  color: #e6a23c;
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 18px;
}

.detail-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 22px;
  background: white;
  border-radius: 12px;
}

.detail-item span {
  color: #909399;
}

.detail-item strong {
  font-size: 18px;
}

.green-text {
  color: #67c23a;
}

.other-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 18px;
}

.other-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 23px;
  background: white;
  border-radius: 12px;
  cursor: pointer;
  transition: 0.2s;
}

.other-card > .el-icon {
  font-size: 30px;
  color: #409eff;
}

.footer {
  padding: 30px;
  text-align: center;
  color: #909399;
}

@media (max-width: 768px) {
  .topbar {
    padding: 12px 15px;
    gap: 12px;
  }

  .brand {
    flex-wrap: wrap;
    font-size: 15px;
  }

  .top-actions {
    gap: 12px;
    font-size: 12px;
  }

  .welcome {
    padding: 20px;
  }

  .welcome-right {
    display: none;
  }

  .avatar {
    width: 60px;
    height: 60px;
    font-size: 30px;
  }

  .welcome-info h1 {
    font-size: 20px;
  }

  .quick-grid,
  .wallet-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .detail-grid,
  .other-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 480px) {
  .quick-grid,
  .wallet-grid {
    grid-template-columns: 1fr;
  }
}
</style>
