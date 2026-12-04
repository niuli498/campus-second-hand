<template>
  <div class="orders-page">
    <div class="page-header">
      <div>
        <h2>订单管理</h2>
        <p>查看平台全部交易订单</p>
      </div>

      <el-button type="primary" @click="loadOrders">
        刷新订单
      </el-button>
    </div>

    <el-card shadow="never" class="filter-card">
      <div class="filter-row">
        <span>订单状态：</span>

        <el-select
          v-model="orderStatus"
          style="width: 190px"
          @change="loadOrders"
        >
          <el-option label="全部订单" value="ALL" />
          <el-option label="待接单" value="PENDING" />
          <el-option label="已接单" value="ACCEPTED" />
          <el-option label="已完成" value="COMPLETED" />
          <el-option label="部分退货" value="PARTIALLY_RETURNED" />
          <el-option label="已退货" value="RETURNED" />
          <el-option label="已取消" value="CANCELLED" />
          <el-option label="已拒绝" value="REJECTED" />
        </el-select>
      </div>
    </el-card>

    <el-row :gutter="16" class="statistics">
      <el-col :xs="12" :sm="8" :md="4">
        <el-card shadow="never">
          <div class="stat-label">当前订单数量</div>
          <div class="stat-value">{{ orders.length }}</div>
        </el-card>
      </el-col>

      <el-col :xs="12" :sm="8" :md="4">
        <el-card shadow="never">
          <div class="stat-label">待接单</div>
          <div class="stat-value warning">
            {{ countByStatus('PENDING') }}
          </div>
        </el-card>
      </el-col>

      <el-col :xs="12" :sm="8" :md="4">
        <el-card shadow="never">
          <div class="stat-label">已完成</div>
          <div class="stat-value success">
            {{ countByStatus('COMPLETED') }}
          </div>
        </el-card>
      </el-col>

      <el-col :xs="12" :sm="8" :md="4">
        <el-card shadow="never">
          <div class="stat-label">部分退货</div>
          <div class="stat-value warning">
            {{ countByStatus('PARTIALLY_RETURNED') }}
          </div>
        </el-card>
      </el-col>

      <el-col :xs="12" :sm="8" :md="4">
        <el-card shadow="never">
          <div class="stat-label">已退货</div>
          <div class="stat-value danger">
            {{ countByStatus('RETURNED') }}
          </div>
        </el-card>
      </el-col>

      <el-col :xs="12" :sm="8" :md="4">
        <el-card shadow="never">
          <div class="stat-label">已取消</div>
          <div class="stat-value danger">
            {{ countByStatus('CANCELLED') }}
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never">
      <el-table
        v-loading="loading"
        :data="orders"
        border
        stripe
        empty-text="暂无订单数据"
      >
        <el-table-column prop="id" label="订单ID" width="85" />

        <el-table-column
          prop="orderNo"
          label="订单编号"
          min-width="180"
          show-overflow-tooltip
        />

        <el-table-column prop="buyerId" label="买家ID" width="95" />

        <el-table-column prop="sellerId" label="商家ID" width="95" />

        <el-table-column label="订单金额" width="120">
          <template #default="{ row }">
            <span class="amount">
              ¥{{ formatMoney(row.totalAmount) }}
            </span>
          </template>
        </el-table-column>

        <el-table-column label="订单状态" width="120">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.orderStatus)">
              {{ getStatusLabel(row.orderStatus) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column
          prop="meetingPlace"
          label="见面地点"
          min-width="140"
          show-overflow-tooltip
        />

        <el-table-column label="创建时间" min-width="170">
          <template #default="{ row }">
            {{ formatDate(row.createTime) }}
          </template>
        </el-table-column>

        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button
              type="primary"
              link
              @click="showDetail(row)"
            >
              查看详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        共 {{ orders.length }} 条订单
      </div>
    </el-card>

    <el-dialog
      v-model="detailVisible"
      title="订单详情"
      width="760px"
      destroy-on-close
    >
      <div v-loading="detailLoading" class="detail-content">
        <template v-if="detail">
          <h3>基本信息</h3>

          <el-descriptions :column="2" border>
            <el-descriptions-item label="订单ID">
              {{ detail.order?.id }}
            </el-descriptions-item>

            <el-descriptions-item label="订单编号">
              {{ detail.order?.orderNo || '-' }}
            </el-descriptions-item>

            <el-descriptions-item label="买家ID">
              {{ detail.order?.buyerId }}
            </el-descriptions-item>

            <el-descriptions-item label="商家ID">
              {{ detail.order?.sellerId }}
            </el-descriptions-item>

            <el-descriptions-item label="订单金额">
              ¥{{ formatMoney(detail.order?.totalAmount) }}
            </el-descriptions-item>

            <el-descriptions-item label="订单状态">
              <el-tag :type="getStatusType(detail.order?.orderStatus)">
                {{ getStatusLabel(detail.order?.orderStatus) }}
              </el-tag>
            </el-descriptions-item>

            <el-descriptions-item label="见面地点">
              {{ detail.order?.meetingPlace || '-' }}
            </el-descriptions-item>

            <el-descriptions-item label="见面时间">
              {{ formatDate(detail.order?.meetingTime) }}
            </el-descriptions-item>

            <el-descriptions-item label="创建时间">
              {{ formatDate(detail.order?.createTime) }}
            </el-descriptions-item>

            <el-descriptions-item label="更新时间">
              {{ formatDate(detail.order?.updateTime) }}
            </el-descriptions-item>
          </el-descriptions>

          <h3>商品明细</h3>

          <el-table :data="detail.items || []" border>
            <el-table-column prop="productId" label="商品ID" width="90" />

            <el-table-column
              prop="productName"
              label="商品名称"
              min-width="160"
            />

            <el-table-column prop="quantity" label="数量" width="80" />

            <el-table-column label="单价" width="110">
              <template #default="{ row }">
                ¥{{ formatMoney(row.unitPrice) }}
              </template>
            </el-table-column>

            <el-table-column label="小计" width="110">
              <template #default="{ row }">
                ¥{{ formatMoney(row.subtotal) }}
              </template>
            </el-table-column>
          </el-table>

          <h3>资金明细</h3>

          <el-descriptions
            v-if="detail.paymentDetails"
            :column="2"
            border
          >
            <el-descriptions-item label="商品总额">
              ¥{{ formatMoney(detail.paymentDetails.grossAmount) }}
            </el-descriptions-item>

            <el-descriptions-item label="使用积分">
              {{ detail.paymentDetails.pointsUsed ?? 0 }}
            </el-descriptions-item>

            <el-descriptions-item label="积分抵扣">
              ¥{{ formatMoney(detail.paymentDetails.discountAmount) }}
            </el-descriptions-item>

            <el-descriptions-item label="实际支付">
              ¥{{ formatMoney(detail.paymentDetails.payAmount) }}
            </el-descriptions-item>

            <el-descriptions-item label="手续费比例">
              {{ detail.paymentDetails.feeRate ?? '-' }}
            </el-descriptions-item>

            <el-descriptions-item label="手续费金额">
              ¥{{ formatMoney(detail.paymentDetails.feeAmount) }}
            </el-descriptions-item>

            <el-descriptions-item label="商家所得">
              ¥{{ formatMoney(detail.paymentDetails.sellerAmount) }}
            </el-descriptions-item>

            <el-descriptions-item label="资金状态">
              {{ detail.paymentDetails.fundStatus || '-' }}
            </el-descriptions-item>
          </el-descriptions>

          <el-empty v-else description="暂无资金明细" />
        </template>
      </div>

      <template #footer>
        <el-button @click="detailVisible = false">
          关闭
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '../../api/request'

const loading = ref(false)
const detailLoading = ref(false)
const detailVisible = ref(false)

const orders = ref([])
const orderStatus = ref('ALL')
const detail = ref(null)

const normalizeResponse = (response) => {
  let data = response?.data ?? response

  if (data?.data !== undefined) {
    data = data.data
  }

  return data
}

const loadOrders = async () => {
  loading.value = true

  try {
    const response = await request.get('/admin/orders/list', {
      params: {
        orderStatus: orderStatus.value
      }
    })

    const data = normalizeResponse(response)

    orders.value = Array.isArray(data)
      ? data
      : data?.records || data?.list || []
  } catch (error) {
    console.error('获取订单失败：', error)

    ElMessage.error(
      error.response?.data?.message || '获取订单列表失败'
    )
  } finally {
    loading.value = false
  }
}

const showDetail = async (row) => {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null

  try {
    const response = await request.get(`/admin/orders/${row.id}`)
    detail.value = normalizeResponse(response)
  } catch (error) {
    console.error('获取订单详情失败：', error)

    ElMessage.error(
      error.response?.data?.message || '获取订单详情失败'
    )
  } finally {
    detailLoading.value = false
  }
}

const countByStatus = (status) => {
  return orders.value.filter(
    item => item.orderStatus === status
  ).length
}

const getStatusLabel = (status) => {
  const labels = {
    PENDING: '待接单',
    ACCEPTED: '已接单',
    COMPLETED: '已完成',
    PARTIALLY_RETURNED: '部分退货',
    RETURNED: '已退货',
    CANCELLED: '已取消',
    REJECTED: '已拒绝',
    WAITING: '待处理',
    RECEIVED: '已完成'
  }

  return labels[status] || status || '未知状态'
}

const getStatusType = (status) => {
  const types = {
    PENDING: 'warning',
    ACCEPTED: 'primary',
    COMPLETED: 'success',
    PARTIALLY_RETURNED: 'warning',
    RETURNED: 'danger',
    CANCELLED: 'info',
    REJECTED: 'danger',
    WAITING: 'warning',
    RECEIVED: 'success'
  }

  return types[status] || 'info'
}

const formatMoney = (value) => {
  if (value === null || value === undefined || value === '') {
    return '0.00'
  }

  const number = Number(value)

  return Number.isFinite(number) ? number.toFixed(2) : '0.00'
}

const formatDate = (value) => {
  if (!value) return '-'

  return String(value).replace('T', ' ')
}

onMounted(loadOrders)
</script>

<style scoped>
.orders-page {
  padding: 4px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.page-header h2 {
  margin: 0 0 8px;
  font-size: 22px;
  color: #303133;
}

.page-header p {
  margin: 0;
  color: #909399;
  font-size: 13px;
}

.filter-card {
  margin-bottom: 18px;
}

.filter-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.statistics {
  margin-bottom: 18px;
}

.stat-label {
  color: #909399;
  font-size: 13px;
  margin-bottom: 12px;
}

.stat-value {
  font-size: 27px;
  font-weight: 600;
  color: #303133;
}

.warning {
  color: #e6a23c;
}

.success {
  color: #67c23a;
}

.danger {
  color: #f56c6c;
}

.amount {
  color: #f56c6c;
  font-weight: 600;
}

.table-footer {
  padding-top: 16px;
  color: #909399;
  font-size: 13px;
  text-align: right;
}

.detail-content h3 {
  margin: 22px 0 14px;
  font-size: 16px;
  color: #303133;
}

.detail-content h3:first-child {
  margin-top: 0;
}
</style>