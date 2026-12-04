
<template>
  <div class="merchant-funds-page">
    <div class="page-header">
      <div>
        <h2>资金管理</h2>
        <p>查看店铺交易金额、平台手续费、结算收入及资金流水</p>
      </div>
      <el-button type="primary" :loading="loading" @click="loadData">
        <el-icon><Refresh /></el-icon>
        刷新数据
      </el-button>
    </div>

    <!-- 商家资金概况 -->
    <div class="section-title">资金概况</div>

    <el-row :gutter="16" class="stat-row">
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-label">累计交易金额</div>
          <div class="stat-value">¥{{ money(statistics.totalTradeAmount) }}</div>
          <div class="stat-desc">店铺累计交易总额</div>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-label">平台手续费</div>
          <div class="stat-value orange">¥{{ money(statistics.totalFeeAmount) }}</div>
          <div class="stat-desc">平台累计收取手续费</div>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-label">待结算金额</div>
          <div class="stat-value blue">¥{{ money(statistics.pendingSettlement) }}</div>
          <div class="stat-desc">等待结算的商家收入</div>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-label">已结算收入</div>
          <div class="stat-value green">¥{{ money(statistics.settledIncome) }}</div>
          <div class="stat-desc">已经完成结算的收入</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 订单统计 -->
    <div class="section-title">订单统计</div>

    <el-row :gutter="16" class="stat-row">
      <el-col :xs="12" :sm="6">
        <el-card shadow="hover" class="count-card">
          <div class="count-value">{{ statistics.totalOrderCount }}</div>
          <div class="count-label">总订单数</div>
        </el-card>
      </el-col>

      <el-col :xs="12" :sm="6">
        <el-card shadow="hover" class="count-card">
          <div class="count-value blue">{{ statistics.pendingOrderCount }}</div>
          <div class="count-label">待结算订单</div>
        </el-card>
      </el-col>

      <el-col :xs="12" :sm="6">
        <el-card shadow="hover" class="count-card">
          <div class="count-value green">{{ statistics.settledOrderCount }}</div>
          <div class="count-label">已结算订单</div>
        </el-card>
      </el-col>

      <el-col :xs="12" :sm="6">
        <el-card shadow="hover" class="count-card">
          <div class="count-value red">{{ statistics.refundedOrderCount }}</div>
          <div class="count-label">退款订单</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 商家等级 -->
    <el-card shadow="never" class="level-card">
      <div class="level-content">
        <div>
          <div class="level-title">当前商家等级</div>
          <div class="level-value">{{ statistics.merchantLevel || '普通商家' }}</div>
        </div>
        <div class="level-description">
          {{ statistics.description || '平台根据商家等级计算交易手续费。' }}
        </div>
      </div>
    </el-card>

    <!-- 资金流水 -->
    <div class="section-title transaction-title">
      <span>资金流水明细</span>
      <span class="record-count">共 {{ filteredTransactions.length }} 条记录</span>
    </div>

    <el-card shadow="never" class="table-card">
      <div class="table-toolbar">
        <span class="toolbar-label">结算状态：</span>
        <el-select
          v-model="statusFilter"
          placeholder="选择结算状态"
          clearable
          style="width: 160px"
        >
          <el-option label="全部状态" value="" />
          <el-option label="待结算" value="HELD" />
          <el-option label="已结算" value="SETTLED" />
          <el-option label="已退款" value="REFUNDED" />
          <el-option label="冻结中" value="FROZEN" />
        </el-select>
      </div>

      <el-table
        v-loading="transactionsLoading"
        :data="filteredTransactions"
        stripe
        style="width: 100%"
        empty-text="暂无资金流水"
      >
        <el-table-column prop="id" label="资金记录编号" min-width="120" />

        <el-table-column label="订单金额" min-width="130">
          <template #default="{ row }">
            <span>¥{{ money(row.payAmount) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="平台手续费" min-width="130">
          <template #default="{ row }">
            <span class="fee-text">¥{{ money(row.feeAmount) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="商家实际收入" min-width="140">
          <template #default="{ row }">
            <span class="income-text">¥{{ money(row.sellerAmount) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="结算状态" min-width="120">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.fundStatus)" effect="light">
              {{ statusText(row.fundStatus) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="资金记录ID" min-width="110">
          <template #default="{ row }">
            #{{ row.id }}
          </template>
        </el-table-column>
      </el-table>

      <el-empty
        v-if="!transactionsLoading && transactions.length === 0"
        description="暂时没有资金流水记录"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import request from '../../api/request'

const loading = ref(false)
const transactionsLoading = ref(false)
const statusFilter = ref('')

const statistics = ref({
  merchantLevel: '',
  totalOrderCount: 0,
  pendingOrderCount: 0,
  settledOrderCount: 0,
  refundedOrderCount: 0,
  totalTradeAmount: 0,
  totalFeeAmount: 0,
  pendingSettlement: 0,
  settledIncome: 0,
  description: ''
})

const transactions = ref([])

// 兼容 request 拦截器直接返回数据，以及接口额外包装 data 的情况
const unwrapData = (response) => {
  let result = response?.data ?? response

  if (result && !Array.isArray(result) && result.data !== undefined) {
    result = result.data
  }

  return result
}

// 金额格式化
const money = (value) => {
  const number = Number(value ?? 0)
  return Number.isFinite(number) ? number.toFixed(2) : '0.00'
}

// 状态中文显示
const statusText = (status) => {
  const map = {
    HELD: '待结算',
    SETTLED: '已结算',
    REFUNDED: '已退款',
    FROZEN: '冻结中'
  }

  return map[status] || status || '未知状态'
}

// 状态标签颜色
const statusTagType = (status) => {
  const map = {
    HELD: 'warning',
    SETTLED: 'success',
    REFUNDED: 'danger',
    FROZEN: 'info'
  }

  return map[status] || 'info'
}

// 根据状态筛选资金流水
const filteredTransactions = computed(() => {
  if (!statusFilter.value) {
    return transactions.value
  }

  return transactions.value.filter(
    item => item.fundStatus === statusFilter.value
  )
})

// 加载商家资金统计
const loadStatistics = async () => {
  try {
    const response = await request.get('/wallet/merchant/statistics')
    const data = unwrapData(response)

    if (data && typeof data === 'object') {
      statistics.value = {
        ...statistics.value,
        ...data
      }
    }
  } catch (error) {
    console.error('获取商家资金统计失败：', error)
    ElMessage.error(error?.response?.data?.message || '获取资金统计失败')
  }
}

// 加载商家资金流水
const loadTransactions = async () => {
  transactionsLoading.value = true

  try {
    const response = await request.get('/wallet/merchant/transactions')
    const data = unwrapData(response)

    transactions.value = Array.isArray(data) ? data : []
  } catch (error) {
    console.error('获取商家资金流水失败：', error)
    transactions.value = []
    ElMessage.error(error?.response?.data?.message || '获取资金流水失败')
  } finally {
    transactionsLoading.value = false
  }
}

// 刷新全部页面数据
const loadData = async () => {
  loading.value = true

  try {
    await Promise.all([
      loadStatistics(),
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
.merchant-funds-page {
  padding: 24px;
  min-height: 100%;
  background: #f5f7fa;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 28px;
}

.page-header h2 {
  margin: 0 0 8px;
  font-size: 24px;
  color: #303133;
}

.page-header p {
  margin: 0;
  color: #909399;
  font-size: 14px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 24px 0 16px;
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.stat-row {
  margin-bottom: 18px;
}

.stat-card {
  margin-bottom: 16px;
  border-radius: 10px;
}

.stat-label {
  color: #909399;
  font-size: 14px;
}

.stat-value {
  margin-top: 14px;
  font-size: 26px;
  font-weight: 700;
  color: #303133;
}

.stat-desc {
  margin-top: 10px;
  font-size: 12px;
  color: #a8abb2;
}

.orange {
  color: #e6a23c;
}

.blue {
  color: #409eff;
}

.green {
  color: #67c23a;
}

.red {
  color: #f56c6c;
}

.count-card {
  margin-bottom: 16px;
  text-align: center;
  border-radius: 10px;
}

.count-value {
  font-size: 26px;
  font-weight: 700;
  color: #303133;
}

.count-label {
  margin-top: 10px;
  color: #909399;
  font-size: 13px;
}

.level-card {
  margin-top: 8px;
  border-radius: 10px;
}

.level-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
}

.level-title {
  color: #909399;
  font-size: 13px;
}

.level-value {
  margin-top: 8px;
  color: #409eff;
  font-size: 21px;
  font-weight: 700;
}

.level-description {
  color: #909399;
  font-size: 13px;
  text-align: right;
}

.transaction-title {
  justify-content: flex-start;
}

.record-count {
  color: #909399;
  font-size: 13px;
  font-weight: 400;
}

.table-card {
  border-radius: 10px;
}

.table-toolbar {
  display: flex;
  align-items: center;
  margin-bottom: 18px;
}

.toolbar-label {
  margin-right: 10px;
  color: #606266;
  font-size: 14px;
}

.fee-text {
  color: #e6a23c;
  font-weight: 600;
}

.income-text {
  color: #67c23a;
  font-weight: 600;
}

@media (max-width: 768px) {
  .merchant-funds-page {
    padding: 14px;
  }

  .page-header {
    align-items: flex-start;
    gap: 12px;
  }

  .page-header h2 {
    font-size: 20px;
  }

  .level-content {
    align-items: flex-start;
    flex-direction: column;
  }

  .level-description {
    text-align: left;
  }
}
</style>
