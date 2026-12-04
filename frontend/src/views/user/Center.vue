
<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  User,
  Wallet,
  Coin,
  Refresh,
  SwitchButton,
  ArrowLeft,
  Shop,
  Goods,
  Document,
  Setting
} from '@element-plus/icons-vue'
import {
  getWallet,
  getWalletTransactions
} from '../../api/wallet'

import {
  getMyProfile,
  updateMyProfile,
  changeMyPassword
} from '../../api/profile'

const router = useRouter()

const username = ref(localStorage.getItem('username') || '校园用户')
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

// 资金流水
const transactions = ref([])
const transactionLoading = ref(false)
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

const roleName = {
  USER: '普通用户',
  MERCHANT: '商家',
  ADMIN: '管理员'
}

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

// 查询当前登录用户自己的资金流水
async function loadTransactions() {
  transactionLoading.value = true

  try {
    const response = await getWalletTransactions()
    const data = getResponseData(response)

    // 后端返回 List<WalletTransaction>，即数组
    if (Array.isArray(data)) {
      transactions.value = data
    } else if (Array.isArray(data?.records)) {
      transactions.value = data.records
    } else if (Array.isArray(data?.list)) {
      transactions.value = data.list
    } else {
      transactions.value = []
    }
  } catch (error) {
    console.error('获取资金流水失败：', error)
    ElMessage.error(getErrorMessage(error, '资金流水加载失败'))
  } finally {
    transactionLoading.value = false
  }
}

// 格式化流水时间
function formatTransactionTime(value) {
  if (!value) return '--'

  return String(value).replace('T', ' ')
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

  if (
    passwordForm.newPassword.length < 6 ||
    passwordForm.newPassword.length > 20
  ) {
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

function goMerchant() {
  if (localStorage.getItem('role') !== 'MERCHANT') {
    ElMessage.error('当前账号没有商家权限')
    return
  }

  router.push('/merchant')
}

function goAdmin() {
  if (localStorage.getItem('role') !== 'ADMIN') {
    ElMessage.error('当前账号没有管理员权限')
    return
  }

  router.push('/admin')
}

async function logout() {
  try {
    await ElMessageBox.confirm(
      '确定退出当前账号吗？',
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

  role.value = localStorage.getItem('role') || 'USER'
  username.value = localStorage.getItem('username') || '校园用户'
  userId.value = localStorage.getItem('userId') || '--'

    loadWallet()
    loadTransactions()
  })
</script>


<template>
  <div class="center-page">
    <header class="topbar">
      <div class="brand" @click="goTo('/')">
        <span class="brand-icon">校</span>
        <span>校园二手交易平台</span>
      </div>

      <div class="top-actions">
        <span @click="goTo('/')">
          <el-icon><ArrowLeft /></el-icon>
          返回首页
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
          <el-icon><User /></el-icon>
        </div>

        <div class="welcome-info">
          <h1>你好，{{ username }}</h1>
          <p>欢迎来到校园二手交易平台个人中心</p>

          <div class="account-tags">
            <el-tag type="primary">
              {{ roleName[role] || role }}
            </el-tag>

            <el-tag type="info">
              账号ID：{{ userId }}
            </el-tag>
          </div>
        </div>
      </section>



      <!-- 商家专属工作台入口 -->
      <section v-if="role === 'MERCHANT'" class="merchant-section">
        <div class="section-title">
          <div>
            <h2>商家工作台</h2>
            <p>管理店铺商品、订单和经营资金</p>
          </div>

          <el-tag type="success">商家专属</el-tag>
        </div>

        <div class="merchant-card" @click="goMerchant">
          <div class="merchant-icon">
            <el-icon><Shop /></el-icon>
          </div>

          <div class="merchant-info">
            <h3>进入商家工作台</h3>
            <p>管理商家商品、订单及经营资金</p>
          </div>

          <div class="merchant-arrow">›</div>
        </div>
      </section>

      <!-- 管理员后台入口 -->
      <section v-if="role === 'ADMIN'" class="merchant-section">
        <div class="section-title">
          <div>
            <h2>管理员后台</h2>
            <p>管理平台用户、商品、订单和资金</p>
          </div>

          <el-tag type="danger">管理员专属</el-tag>
        </div>

        <div class="merchant-card" @click="goAdmin">
          <div class="merchant-icon">
            <el-icon><Setting /></el-icon>
          </div>

          <div class="merchant-info">
            <h3>进入管理员后台</h3>
            <p>管理平台运行及各项业务</p>
          </div>

          <div class="merchant-arrow">›</div>
        </div>
      </section>

      <!-- 钱包 -->
      <section class="wallet-section">
        <div class="section-title">
          <div>
            <h2>我的钱包</h2>
            <p>查看账户余额和积分信息</p>
          </div>

          <el-button
            text
            type="primary"
            :loading="loading"
            @click="loadWallet"
          >
            <el-icon><Refresh /></el-icon>
            刷新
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
            <p>可以用于交易的余额</p>
          </div>

          <div class="wallet-card points-card">
            <div class="card-top">
              <span>我的积分</span>
              <el-icon><Coin /></el-icon>
            </div>
            <div class="amount">
              {{ walletInfo.points ?? 0 }}
              <small>积分</small>
            </div>
            <p>{{ walletInfo.pointsRule }}</p>
          </div>

          <div class="wallet-card discount-card">
            <div class="card-top">
              <span>积分可抵扣金额</span>
              <el-icon><Wallet /></el-icon>
            </div>
            <div class="amount">
              ¥{{ money(walletInfo.redeemableAmount) }}
            </div>
            <p>当前积分最多可抵扣金额</p>
          </div>
        </div>
      </section>

      <!-- 账户明细 -->
      <section class="detail-section">
        <div class="section-title">
          <div>
            <h2>账户明细</h2>
            <p>了解自己的钱包情况</p>
          </div>
        </div>

        <div class="detail-grid">
          <div class="detail-item">
            <span>冻结金额</span>
            <strong>¥{{ money(walletInfo.frozenBalance) }}</strong>
          </div>

          <div class="detail-item">
            <span>累计充值</span>
            <strong>¥{{ money(walletInfo.totalRecharge) }}</strong>
          </div>

          <div class="detail-item">
            <span>累计消费</span>
            <strong>¥{{ money(walletInfo.totalConsumption) }}</strong>
          </div>
        </div>
      </section>

            <!-- 我的资金流水 -->
            <section class="transaction-section">
              <div class="section-title">
                <div>
                  <h2>我的资金流水</h2>
                  <p>查看自己的充值、消费、退款及其他资金变动记录</p>
                </div>

                <el-button
                  type="primary"
                  plain
                  :loading="transactionLoading"
                  @click="loadTransactions"
                >
                  <el-icon><Refresh /></el-icon>
                  刷新流水
                </el-button>
              </div>

              <div v-loading="transactionLoading" class="transaction-container">
                <el-table
                  :data="transactions"
                  stripe
                  border
                  empty-text="暂无资金流水记录"
                  style="width: 100%"
                >
                  <el-table-column
                    prop="transactionNo"
                    label="流水编号"
                    min-width="170"
                    show-overflow-tooltip
                  />

                  <el-table-column
                    prop="transactionType"
                    label="交易类型"
                    min-width="120"
                  />

                  <el-table-column
                    label="交易金额"
                    min-width="120"
                  >
                    <template #default="{ row }">
                      <span
                        :class="Number(row.amount) >= 0
                          ? 'transaction-positive'
                          : 'transaction-negative'"
                      >
                        ¥{{ money(row.amount) }}
                      </span>
                    </template>
                  </el-table-column>

                  <el-table-column
                    label="交易前余额"
                    min-width="120"
                  >
                    <template #default="{ row }">
                      ¥{{ money(row.balanceBefore) }}
                    </template>
                  </el-table-column>

                  <el-table-column
                    label="交易后余额"
                    min-width="120"
                  >
                    <template #default="{ row }">
                      ¥{{ money(row.balanceAfter) }}
                    </template>
                  </el-table-column>

                  <el-table-column
                    prop="relatedOrderId"
                    label="关联订单"
                    min-width="110"
                  >
                    <template #default="{ row }">
                      {{ row.relatedOrderId || '--' }}
                    </template>
                  </el-table-column>

                  <el-table-column
                    prop="description"
                    label="交易说明"
                    min-width="180"
                    show-overflow-tooltip
                  />

                  <el-table-column
                    label="交易时间"
                    min-width="180"
                  >
                    <template #default="{ row }">
                      {{ formatTransactionTime(row.createTime) }}
                    </template>
                  </el-table-column>
                </el-table>

                <div
                  v-if="!transactionLoading && transactions.length === 0"
                  class="transaction-empty-tip"
                >
                  暂时没有资金流水。完成充值、消费或退款等资金操作后，这里会显示对应记录。
                </div>
              </div>
            </section>

      <!-- 其他功能 -->
      <section class="other-section">
        <div class="section-title">
          <div>
            <h2>其他功能</h2>
            <p>商城及账户相关功能</p>
          </div>
        </div>


<div class="other-grid">
  <div class="other-card" @click="goTo('/')">
    <el-icon><Goods /></el-icon>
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

  <div
    v-if="role !== 'ADMIN'"
    class="other-card"
    @click="openProfile"
  >
    <el-icon><User /></el-icon>
    <div>
      <h3>个人资料</h3>
      <p>查看和修改个人信息</p>
    </div>
  </div>

  <div
    v-if="role !== 'ADMIN'"
    class="other-card"
    @click="openPasswordDialog"
  >
    <el-icon><Setting /></el-icon>
    <div>
      <h3>修改密码</h3>
      <p>修改当前账号登录密码</p>
    </div>
  </div>

  <div class="other-card" @click="loadWallet">
    <el-icon><Refresh /></el-icon>
    <div>
      <h3>刷新账户</h3>
      <p>刷新账户和钱包数据</p>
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
    <el-form :model="profileForm" label-width="90px">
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
  <el-form :model="passwordForm" label-width="100px">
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
      校园二手交易平台 · 个人中心
    </footer>
  </div>
</template>

<style scoped>
.center-page {
  min-height: 100vh;
  background: #f5f7fa;
  color: #303133;
}

.topbar {
  height: 68px;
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
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: white;
  color: #409eff;
  font-size: 40px;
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

.publish-section,
.wallet-section,
.detail-section,
.merchant-section,
.other-section {
  margin-top: 28px;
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

.publish-card,
.merchant-card {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 25px;
  border-radius: 14px;
  cursor: pointer;
  transition: 0.2s;
  background: linear-gradient(110deg, #ecf5ff, #f0f9eb);
  border: 1px solid #d9ecff;
}

.publish-card:hover,
.merchant-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 7px 20px rgba(64, 158, 255, 0.12);
}

.publish-icon,
.merchant-icon {
  width: 60px;
  height: 60px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: 15px;
  background: white;
  color: #409eff;
  font-size: 32px;
}

.publish-info,
.merchant-info {
  flex: 1;
}

.publish-info h3,
.merchant-info h3 {
  margin: 0 0 9px;
  font-size: 19px;
}

.publish-info p,
.merchant-info p {
  margin: 0;
  color: #909399;
  font-size: 13px;
}

.publish-arrow,
.merchant-arrow {
  font-size: 32px;
  color: #409eff;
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

.discount-card .amount {
  color: #67c23a;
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

.other-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.07);
}

.other-card > .el-icon {
  font-size: 30px;
  color: #409eff;
}

.other-card h3 {
  margin: 0 0 8px;
  font-size: 16px;
}

.other-card p {
  margin: 0;
  color: #909399;
  font-size: 12px;
}

.footer {
  padding: 30px;
  text-align: center;
  color: #909399;
}

@media (max-width: 768px) {
  .topbar {
    padding: 0 15px;
  }

  .brand {
    font-size: 15px;
  }

  .top-actions {
    gap: 12px;
    font-size: 12px;
  }

  .wallet-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .detail-grid,
  .other-grid {
    grid-template-columns: 1fr;
  }

  .welcome {
    padding: 20px;
  }

  .avatar {
    width: 60px;
    height: 60px;
    font-size: 30px;
  }

  .welcome-info h1 {
    font-size: 20px;
  }
}

@media (max-width: 480px) {
  .wallet-grid {
    grid-template-columns: 1fr;
  }

  .publish-card,
  .merchant-card {
    padding: 18px;
  }
}

/* 资金流水 */
.transaction-section {
  margin-top: 28px;
}

.transaction-container {
  padding: 20px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 3px 12px rgba(0, 0, 0, 0.03);
}

.transaction-positive {
  color: #67c23a;
  font-weight: 600;
}

.transaction-negative {
  color: #f56c6c;
  font-weight: 600;
}

.transaction-empty-tip {
  padding: 15px 10px 0;
  text-align: center;
  color: #909399;
  font-size: 13px;
}

@media (max-width: 768px) {
  .transaction-container {
    padding: 10px;
    overflow-x: auto;
  }
}
</style>
