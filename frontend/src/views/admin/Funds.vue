
<template>
  <div class="funds-page">
    <div class="page-header">
      <div>
        <h2>资金管理</h2>
        <p>查看平台资金概况、用户钱包和资金流水</p>
      </div>
      <el-button :loading="loading" @click="refreshAll">
        <el-icon><Refresh /></el-icon>
        刷新数据
      </el-button>
    </div>

    <div class="section-title">平台资金概况</div>

    <div class="overview-grid">
      <div class="overview-card">
        <div class="overview-label">钱包总数</div>
        <div class="overview-value">{{ overview.walletCount ?? 0 }}</div>
        <div class="overview-desc">已创建的钱包账户</div>
      </div>

      <div class="overview-card">
        <div class="overview-label">用户钱包余额总额</div>
        <div class="overview-value">¥{{ money(overview.totalBalance) }}</div>
        <div class="overview-desc">所有用户钱包余额合计</div>
      </div>

      <div class="overview-card">
        <div class="overview-label">冻结资金总额</div>
        <div class="overview-value">¥{{ money(overview.totalFrozenBalance) }}</div>
        <div class="overview-desc">当前被冻结的资金</div>
      </div>

      <div class="overview-card">
        <div class="overview-label">平台托管金额</div>
        <div class="overview-value">¥{{ money(overview.escrowBalance) }}</div>
        <div class="overview-desc">订单托管资金</div>
      </div>

      <div class="overview-card">
        <div class="overview-label">累计手续费收入</div>
        <div class="overview-value">¥{{ money(overview.totalFeeIncome) }}</div>
        <div class="overview-desc">平台累计手续费</div>
      </div>

      <div class="overview-card">
        <div class="overview-label">用户积分总额</div>
        <div class="overview-value">{{ overview.totalPoints ?? 0 }}</div>
        <div class="overview-desc">所有用户钱包积分合计</div>
      </div>
    </div>

    <div class="section-title section-gap">用户钱包</div>

    <div class="toolbar">
      <el-input
        v-model="walletKeyword"
        placeholder="搜索用户名或手机号"
        clearable
        class="search-input"
      />
      <el-select
        v-model="walletRole"
        placeholder="全部角色"
        clearable
        class="filter-select"
      >
        <el-option label="普通用户" value="USER" />
        <el-option label="商家" value="MERCHANT" />
        <el-option label="管理员" value="ADMIN" />
      </el-select>
      <el-button @click="loadWallets">查询钱包</el-button>
    </div>

    <el-table
      v-loading="walletLoading"
      :data="filteredWallets"
      border
      stripe
      empty-text="暂无钱包数据"
    >
      <el-table-column prop="userId" label="用户ID" width="90" />
      <el-table-column prop="username" label="用户名" min-width="120" />
      <el-table-column prop="phone" label="手机号" min-width="140" />

      <el-table-column label="角色" width="110">
        <template #default="{ row }">
          <el-tag :type="roleTag(row.role)">
            {{ roleText(row.role) }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column label="账户余额" min-width="120">
        <template #default="{ row }">
          ¥{{ money(row.balance) }}
        </template>
      </el-table-column>

      <el-table-column label="冻结金额" min-width="120">
        <template #default="{ row }">
          ¥{{ money(row.frozenBalance) }}
        </template>
      </el-table-column>

      <el-table-column prop="points" label="积分" width="100" />

      <el-table-column label="累计充值" min-width="120">
        <template #default="{ row }">
          ¥{{ money(row.totalRecharge) }}
        </template>
      </el-table-column>

      <el-table-column label="累计消费" min-width="120">
        <template #default="{ row }">
          ¥{{ money(row.totalConsumption) }}
        </template>
      </el-table-column>

      <el-table-column prop="updateTime" label="更新时间" min-width="170">
        <template #default="{ row }">
          {{ dateText(row.updateTime) }}
        </template>
      </el-table-column>

      <el-table-column label="操作" width="110" fixed="right">
        <template #default="{ row }">
          <el-button
            type="primary"
            link
            @click="viewUserTransactions(row)"
          >
            查看流水
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="table-footer">
      共 {{ filteredWallets.length }} 个钱包账户
    </div>

    <div class="section-title section-gap">资金流水</div>

    <div class="toolbar">
      <el-input
        v-model="transactionPhone"
        placeholder="输入用户手机号"
        clearable
        class="search-input"
      />

      <el-select
        v-model="transactionType"
        placeholder="全部流水类型"
        clearable
        class="filter-select"
      >
        <el-option label="全部类型" value="ALL" />
        <el-option label="充值" value="RECHARGE" />
        <el-option label="支付" value="PAYMENT" />
        <el-option label="退款" value="REFUND" />
        <el-option label="结算" value="SETTLEMENT" />
        <el-option label="积分变动" value="POINTS" />
        <el-option label="余额调整" value="ADJUSTMENT" />
      </el-select>

      <el-button type="primary" @click="loadTransactions()">
        查询流水
      </el-button>

      <el-button @click="resetTransactionFilter">
        重置
      </el-button>
    </div>

    <el-table
      v-loading="transactionLoading"
      :data="transactions"
      border
      stripe
      empty-text="暂无资金流水"
    >
      <el-table-column prop="transactionNo" label="流水编号" min-width="180" />
      <el-table-column prop="username" label="用户" min-width="110" />
      <el-table-column prop="phone" label="手机号" min-width="140" />

      <el-table-column label="流水类型" width="120">
        <template #default="{ row }">
          <el-tag :type="transactionTag(row.transactionType)">
            {{ transactionText(row.transactionType) }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column label="金额变动" width="130">
        <template #default="{ row }">
          <span :class="amountClass(row.amount)">
            {{ signedMoney(row.amount) }}
          </span>
        </template>
      </el-table-column>

      <el-table-column label="变动前余额" width="130">
        <template #default="{ row }">
          ¥{{ money(row.balanceBefore) }}
        </template>
      </el-table-column>

      <el-table-column label="变动后余额" width="130">
        <template #default="{ row }">
          ¥{{ money(row.balanceAfter) }}
        </template>
      </el-table-column>

      <el-table-column prop="pointsChange" label="积分变动" width="100" />
      <el-table-column prop="description" label="说明" min-width="180" show-overflow-tooltip />

      <el-table-column prop="createTime" label="发生时间" min-width="170">
        <template #default="{ row }">
          {{ dateText(row.createTime) }}
        </template>
      </el-table-column>

      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="showTransactionDetail(row)">
            详情
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="table-footer">
      共 {{ transactions.length }} 条流水记录
    </div>

    <el-dialog
      v-model="detailVisible"
      title="资金流水详情"
      width="600px"
    >
      <el-descriptions
        v-if="currentTransaction"
        :column="2"
        border
      >
        <el-descriptions-item label="流水编号">
          {{ currentTransaction.transactionNo || '-' }}
        </el-descriptions-item>

        <el-descriptions-item label="流水ID">
          {{ currentTransaction.id }}
        </el-descriptions-item>

        <el-descriptions-item label="用户">
          {{ currentTransaction.username || '-' }}
        </el-descriptions-item>

        <el-descriptions-item label="手机号">
          {{ currentTransaction.phone || '-' }}
        </el-descriptions-item>

        <el-descriptions-item label="流水类型">
          {{ transactionText(currentTransaction.transactionType) }}
        </el-descriptions-item>

        <el-descriptions-item label="金额变动">
          {{ signedMoney(currentTransaction.amount) }}
        </el-descriptions-item>

        <el-descriptions-item label="变动前余额">
          ¥{{ money(currentTransaction.balanceBefore) }}
        </el-descriptions-item>

        <el-descriptions-item label="变动后余额">
          ¥{{ money(currentTransaction.balanceAfter) }}
        </el-descriptions-item>

        <el-descriptions-item label="积分变动">
          {{ currentTransaction.pointsChange ?? 0 }}
        </el-descriptions-item>

        <el-descriptions-item label="关联订单ID">
          {{ currentTransaction.relatedOrderId ?? '-' }}
        </el-descriptions-item>

        <el-descriptions-item label="操作人ID">
          {{ currentTransaction.operatorId ?? '-' }}
        </el-descriptions-item>

        <el-descriptions-item label="钱包ID">
          {{ currentTransaction.walletId ?? '-' }}
        </el-descriptions-item>

        <el-descriptions-item label="说明" :span="2">
          {{ currentTransaction.description || '-' }}
        </el-descriptions-item>

        <el-descriptions-item label="发生时间" :span="2">
          {{ dateText(currentTransaction.createTime) }}
        </el-descriptions-item>
      </el-descriptions>

      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import request from '../../api/request'

const loading = ref(false)
const walletLoading = ref(false)
const transactionLoading = ref(false)

const overview = ref({})
const wallets = ref([])
const transactions = ref([])

const walletKeyword = ref('')
const walletRole = ref('')

const transactionPhone = ref('')
const transactionType = ref('ALL')

const detailVisible = ref(false)
const currentTransaction = ref(null)

// 兼容后端直接返回数据以及 { data: ... } 包装的数据
function unwrapData(res) {
  return res?.data ?? res
}

const filteredWallets = computed(() => {
  return wallets.value.filter(item => {
    const keyword = walletKeyword.value.trim().toLowerCase()

    const matchKeyword = !keyword ||
      String(item.username || '').toLowerCase().includes(keyword) ||
      String(item.phone || '').toLowerCase().includes(keyword)

    const matchRole = !walletRole.value ||
      item.role === walletRole.value

    return matchKeyword && matchRole
  })
})

function money(value) {
  const number = Number(value ?? 0)
  return Number.isFinite(number) ? number.toFixed(2) : '0.00'
}

function signedMoney(value) {
  const number = Number(value ?? 0)

  if (!Number.isFinite(number)) {
    return '¥0.00'
  }

  return `${number > 0 ? '+' : ''}¥${number.toFixed(2)}`
}

function amountClass(value) {
  return Number(value) > 0
    ? 'positive-amount'
    : Number(value) < 0
      ? 'negative-amount'
      : ''
}

function dateText(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ')
}

function roleText(role) {
  const map = {
    USER: '普通用户',
    MERCHANT: '商家',
    ADMIN: '管理员'
  }

  return map[role] || role || '-'
}

function roleTag(role) {
  const map = {
    USER: '',
    MERCHANT: 'success',
    ADMIN: 'danger'
  }

  return map[role] || 'info'
}

function transactionText(type) {
  const map = {
    RECHARGE: '充值',
    PAYMENT: '支付',
    REFUND: '退款',
    SETTLEMENT: '结算',
    FEE: '手续费',
    POINTS: '积分变动',
    ADJUSTMENT: '余额调整',
    FREEZE: '资金冻结',
    UNFREEZE: '资金解冻'
  }

  return map[type] || type || '其他'
}

function transactionTag(type) {
  const map = {
    RECHARGE: 'success',
    REFUND: 'success',
    PAYMENT: 'warning',
    FEE: 'danger',
    SETTLEMENT: 'success',
    ADJUSTMENT: 'info'
  }

  return map[type] || ''
}

// 获取平台资金概况
async function loadOverview() {
  const res = await request.get('/admin/funds/overview')
  const data = unwrapData(res)

  overview.value = data && typeof data === 'object' ? data : {}
}

// 获取全部用户钱包
async function loadWallets() {
  walletLoading.value = true

  try {
    const res = await request.get('/admin/funds/wallets')
    const data = unwrapData(res)

    wallets.value = Array.isArray(data) ? data : []

    console.log('管理员钱包数据：', wallets.value)
  } catch (error) {
    wallets.value = []
    ElMessage.error(
      error.response?.data?.message || '获取用户钱包失败'
    )
  } finally {
    walletLoading.value = false
  }
}

// 获取资金流水
async function loadTransactions(userId = null) {
  // 防止按钮点击事件被误当成用户ID
  if (userId && typeof userId === 'object') {
    userId = null
  }

  transactionLoading.value = true

  try {
    const params = {}

    if (userId) {
      params.userId = userId
    } else {
      // ALL 表示全部类型，不传给后端
      if (transactionType.value && transactionType.value !== 'ALL') {
        params.transactionType = transactionType.value
      }

      if (transactionPhone.value.trim()) {
        const phone = transactionPhone.value.trim()

        const matched = wallets.value.find(
          item => String(item.phone || '') === phone
        )

        if (!matched) {
          transactions.value = []
          ElMessage.info('没有找到该手机号对应的钱包')
          return
        }

        params.userId = matched.userId
      }
    }

    const res = await request.get('/admin/funds/transactions', {
      params
    })

    const data = unwrapData(res)
    transactions.value = Array.isArray(data) ? data : []

    console.log('管理员资金流水：', transactions.value)
  } catch (error) {
    transactions.value = []

    ElMessage.error(
      error.response?.data?.message || '获取资金流水失败'
    )
  } finally {
    transactionLoading.value = false
  }
}

// 刷新所有数据
async function refreshAll() {
  loading.value = true

  try {
    await Promise.all([
      loadOverview(),
      loadWallets()
    ])

    await loadTransactions()

    ElMessage.success('资金数据已刷新')
  } catch (error) {
    ElMessage.error(
      error.response?.data?.message || '刷新资金数据失败'
    )
  } finally {
    loading.value = false
  }
}

// 查看指定用户流水
function viewUserTransactions(row) {
  transactionPhone.value = ''
  transactionType.value = 'ALL'
  loadTransactions(row.userId)
}

// 重置流水筛选
function resetTransactionFilter() {
  transactionPhone.value = ''
  transactionType.value = 'ALL'
  loadTransactions()
}

// 查看流水详情
function showTransactionDetail(row) {
  currentTransaction.value = row
  detailVisible.value = true
}

onMounted(() => {
  refreshAll()
})
</script>

<style scoped>
.funds-page {
  width: 100%;
  color: #303133;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
}

.page-header h2 {
  margin: 0 0 8px;
  font-size: 22px;
}

.page-header p {
  margin: 0;
  color: #909399;
  font-size: 13px;
}

.section-title {
  margin-bottom: 16px;
  font-size: 17px;
  font-weight: 600;
}

.section-gap {
  margin-top: 32px;
}

.overview-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(180px, 1fr));
  gap: 16px;
}

.overview-card {
  padding: 22px;
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 8px;
}

.overview-label {
  color: #909399;
  font-size: 14px;
}

.overview-value {
  margin: 14px 0 8px;
  font-size: 25px;
  font-weight: 600;
  color: #303133;
  overflow-wrap: anywhere;
}

.overview-desc {
  color: #a8abb2;
  font-size: 12px;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
}

.search-input {
  width: 230px;
}

.filter-select {
  width: 160px;
}

.table-footer {
  margin-top: 14px;
  color: #909399;
  font-size: 13px;
  text-align: right;
}

.positive-amount {
  color: #67c23a;
  font-weight: 600;
}

.negative-amount {
  color: #f56c6c;
  font-weight: 600;
}

@media (max-width: 900px) {
  .overview-grid {
    grid-template-columns: repeat(2, minmax(150px, 1fr));
  }
}

@media (max-width: 600px) {
  .overview-grid {
    grid-template-columns: 1fr;
  }

  .page-header {
    align-items: flex-start;
    gap: 12px;
  }
}
</style>
