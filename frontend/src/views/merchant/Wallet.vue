
<template>
  <div class="merchant-wallet-page">
    <div class="page-header">
      <div>
        <h2>我的钱包</h2>
        <p>查看钱包余额、冻结资金和收支明细</p>
      </div>
      <el-button type="primary" :loading="loading" @click="loadData">
        <el-icon><Refresh /></el-icon>
        刷新
      </el-button>
    </div>

    <!-- 钱包余额 -->
    <el-card class="balance-card" shadow="hover">
      <div class="balance-label">钱包总余额</div>
      <div class="balance-value">
        ¥{{ money(wallet.balance) }}
      </div>

      <el-row :gutter="20" class="balance-details">
        <el-col :xs="12" :sm="6">
          <div class="detail-label">可用余额</div>
          <div class="detail-value">¥{{ money(wallet.availableBalance) }}</div>
        </el-col>
        <el-col :xs="12" :sm="6">
          <div class="detail-label">冻结金额</div>
          <div class="detail-value">¥{{ money(wallet.frozenBalance) }}</div>
        </el-col>
        <el-col :xs="12" :sm="6">
          <div class="detail-label">累计充值</div>
          <div class="detail-value">¥{{ money(wallet.totalRecharge) }}</div>
        </el-col>
        <el-col :xs="12" :sm="6">
          <div class="detail-label">累计消费</div>
          <div class="detail-value">¥{{ money(wallet.totalConsumption) }}</div>
        </el-col>
      </el-row>
    </el-card>

    <!-- 其他钱包数据 -->
    <el-row :gutter="16" class="summary-row">
      <el-col :xs="12" :sm="12">
        <el-card shadow="hover" class="summary-card">
          <div class="summary-label">当前积分</div>
          <div class="summary-value">{{ wallet.points || 0 }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="12">
        <el-card shadow="hover" class="summary-card">
          <div class="summary-label">可兑换金额</div>
          <div class="summary-value">¥{{ money(wallet.redeemableAmount) }}</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 钱包流水 -->
    <div class="section-header">
      <div>
        <h3>我的资金流水</h3>
        <p class="section-description">仅显示当前登录商家自己的资金记录</p>
      </div>
      <span class="record-count">共 {{ filteredTransactions.length }} 条</span>
    </div>

    <el-card shadow="never" class="transaction-card">
      <div class="toolbar">
        <el-select
          v-model="typeFilter"
          clearable
          placeholder="全部交易类型"
          style="width: 180px"
        >
          <el-option label="全部交易类型" value="" />
          <el-option label="商品付款" value="PAYMENT" />
          <el-option label="退款" value="RETURN_REFUND" />
          <el-option label="充值" value="RECHARGE" />
          <el-option label="提现" value="WITHDRAW" />
          <el-option label="收入" value="INCOME" />
          <el-option label="手续费" value="FEE" />
          <el-option label="订单付款" value="ORDER_PAYMENT" />
          <el-option label="订单退款" value="ORDER_REFUND" />
          <el-option label="管理员调整" value="ADMIN_ADJUST" />
        </el-select>
      </div>

      <el-table
        v-loading="transactionsLoading"
        :data="filteredTransactions"
        stripe
        border
        style="width: 100%"
        empty-text="暂无钱包收支记录"
      >
        <el-table-column
          prop="transactionNo"
          label="交易编号"
          min-width="170"
          show-overflow-tooltip
        />

        <el-table-column label="交易类型" min-width="120">
          <template #default="{ row }">
            <el-tag :type="typeTag(row.transactionType)">
              {{ typeText(row.transactionType) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="交易金额" min-width="120">
          <template #default="{ row }">
            <span :class="amountClass(row.transactionType)">
              {{ amountPrefix(row.transactionType) }}¥{{ money(row.amount) }}
            </span>
          </template>
        </el-table-column>

        <el-table-column label="交易前余额" min-width="120">
          <template #default="{ row }">
            ¥{{ money(row.balanceBefore) }}
          </template>
        </el-table-column>

        <el-table-column label="交易后余额" min-width="120">
          <template #default="{ row }">
            ¥{{ money(row.balanceAfter) }}
          </template>
        </el-table-column>

        <el-table-column label="关联订单" min-width="110">
          <template #default="{ row }">
            {{ row.relatedOrderId ? `订单 #${row.relatedOrderId}` : '—' }}
          </template>
        </el-table-column>

        <el-table-column
          prop="description"
          label="交易说明"
          min-width="180"
          show-overflow-tooltip
        />

        <el-table-column label="交易时间" min-width="170">
          <template #default="{ row }">
            {{ formatTime(row.createTime) }}
          </template>
        </el-table-column>
      </el-table>

      <el-empty
        v-if="!transactionsLoading && transactions.length === 0"
        description="暂时没有钱包收支记录"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import {
  getWallet,
  getWalletTransactions
} from '../../api/wallet'

const loading = ref(false)
const transactionsLoading = ref(false)
const typeFilter = ref('')

const wallet = ref({
  userId: null,
  balance: 0,
  frozenBalance: 0,
  availableBalance: 0,
  points: 0,
  redeemableAmount: 0,
  totalRecharge: 0,
  totalConsumption: 0
})

const transactions = ref([])

// 兼容 Axios 和后端不同的数据包装格式
function unwrapData(response) {
  let result = response?.data ?? response

  for (let i = 0; i < 3; i++) {
    if (
      result &&
      !Array.isArray(result) &&
      typeof result === 'object' &&
      result.data !== undefined
    ) {
      result = result.data
    } else {
      break
    }
  }

  return result
}

// 兼容不同的流水列表返回格式
function extractTransactions(data) {
  if (Array.isArray(data)) return data
  if (Array.isArray(data?.records)) return data.records
  if (Array.isArray(data?.list)) return data.list
  if (Array.isArray(data?.rows)) return data.rows
  if (Array.isArray(data?.transactions)) return data.transactions
  return []
}

function money(value) {
  const number = Number(value ?? 0)
  return Number.isFinite(number) ? number.toFixed(2) : '0.00'
}

// 交易类型中文名称
function typeText(type) {
  const map = {
    PAYMENT: '商品付款',
    RETURN_REFUND: '退款',
    RECHARGE: '充值',
    WITHDRAW: '提现',
    INCOME: '收入',
    FEE: '平台手续费',
    ORDER_PAYMENT: '订单付款',
    ORDER_REFUND: '订单退款',
    ADMIN_ADJUST: '管理员调整'
  }

  return map[type] || type || '其他交易'
}

function typeTag(type) {
  if (['RETURN_REFUND', 'RECHARGE', 'INCOME', 'ORDER_REFUND'].includes(type)) {
    return 'success'
  }

  if (['PAYMENT', 'ORDER_PAYMENT', 'FEE', 'WITHDRAW'].includes(type)) {
    return 'warning'
  }

  return 'info'
}

function amountClass(type) {
  if (['RETURN_REFUND', 'RECHARGE', 'INCOME', 'ORDER_REFUND'].includes(type)) {
    return 'income'
  }

  return 'expense'
}

function amountPrefix(type) {
  if (['RETURN_REFUND', 'RECHARGE', 'INCOME', 'ORDER_REFUND'].includes(type)) {
    return '+'
  }

  return '-'
}

// 流水类型筛选
const filteredTransactions = computed(() => {
  if (!typeFilter.value) {
    return transactions.value
  }

  return transactions.value.filter(
    item => item.transactionType === typeFilter.value
  )
})

// 格式化交易时间
function formatTime(value) {
  if (!value) return '—'

  const date = new Date(value)

  if (Number.isNaN(date.getTime())) {
    return String(value).replace('T', ' ')
  }

  return date.toLocaleString('zh-CN', { hour12: false })
}

// 获取当前商家钱包
async function loadWallet() {
  try {
    const response = await getWallet()
    const data = unwrapData(response)

    if (data && typeof data === 'object' && !Array.isArray(data)) {
      wallet.value = {
        ...wallet.value,
        ...data
      }
    }
  } catch (error) {
    console.error('获取商家钱包失败：', error)
    ElMessage.error(
      error?.response?.data?.message || '获取钱包信息失败'
    )
  }
}

// 获取当前登录商家自己的钱包流水
async function loadTransactions() {
  transactionsLoading.value = true

  try {
    const response = await getWalletTransactions()
    const data = unwrapData(response)

    transactions.value = extractTransactions(data)
  } catch (error) {
    console.error('获取商家钱包流水失败：', error)
    transactions.value = []

    ElMessage.error(
      error?.response?.data?.message || '获取钱包流水失败'
    )
  } finally {
    transactionsLoading.value = false
  }
}

// 刷新钱包和流水
async function loadData() {
  loading.value = true

  try {
    await Promise.all([
      loadWallet(),
      loadTransactions()
    ])
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.merchant-wallet-page {
  min-height: 100%;
  padding: 24px;
  background: #f5f7fa;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
}

.page-header h2 {
  margin: 0 0 8px;
  color: #303133;
  font-size: 24px;
}

.page-header p {
  margin: 0;
  color: #909399;
  font-size: 14px;
}

.balance-card {
  overflow: hidden;
  border: none;
  border-radius: 12px;
  background: linear-gradient(120deg, #3478d4, #55a4e8);
  color: white;
}

.balance-label {
  color: rgba(255, 255, 255, 0.85);
  font-size: 15px;
}

.balance-value {
  margin: 12px 0 28px;
  font-size: 36px;
  font-weight: 700;
}

.balance-details {
  padding-top: 20px;
  border-top: 1px solid rgba(255, 255, 255, 0.25);
}

.detail-label {
  margin-bottom: 8px;
  color: rgba(255, 255, 255, 0.8);
  font-size: 13px;
}

.detail-value {
  color: white;
  font-size: 18px;
  font-weight: 600;
}

.summary-row {
  margin-top: 18px;
}

.summary-card {
  margin-bottom: 16px;
  border-radius: 10px;
}

.summary-label {
  color: #909399;
  font-size: 14px;
}

.summary-value {
  margin-top: 12px;
  color: #303133;
  font-size: 24px;
  font-weight: 700;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 14px;
  margin: 26px 0 16px;
}

.section-header h3 {
  margin: 0;
  color: #303133;
  font-size: 18px;
}

.section-description {
  margin: 6px 0 0;
  color: #909399;
  font-size: 13px;
}

.record-count {
  color: #909399;
  font-size: 13px;
}

.transaction-card {
  border-radius: 10px;
}

.toolbar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 18px;
}

.income {
  color: #67c23a;
  font-weight: 600;
}

.expense {
  color: #e6a23c;
  font-weight: 600;
}

@media (max-width: 768px) {
  .merchant-wallet-page {
    padding: 14px;
  }

  .balance-value {
    font-size: 30px;
  }

  .detail-value {
    margin-bottom: 16px;
    font-size: 16px;
  }
}
</style>
