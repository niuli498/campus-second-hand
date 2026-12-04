
<template>
  <div class="orders-page">
    <header class="page-header">
      <div class="header-inner">
        <h2 @click="goBack">校园二手交易平台</h2>
        <div>
          <el-button @click="goBack">
            返回{{ isMerchant ? '商家工作台' : '商城首页' }}
          </el-button>
          <el-button v-if="!isMerchant" @click="router.push('/cart')">
            购物车
          </el-button>
          <el-button v-else @click="router.push('/merchant')">
            商家中心
          </el-button>
        </div>
      </div>
    </header>

    <main class="orders-container">
      <div class="title-row">
        <div>
          <h2>{{ isMerchant ? '商家订单管理' : '我的订单' }}</h2>
          <p class="page-tip">
            {{ isMerchant ? '查看买家订单、处理交易并核对资金明细' : '查看购买记录和订单交易状态' }}
          </p>
        </div>
        <el-button :loading="loading" @click="loadOrders">
          刷新订单
        </el-button>
      </div>

      <el-card shadow="never">
        <el-tabs v-model="activeTab">
          <el-tab-pane label="全部订单" name="all" />
          <el-tab-pane label="待处理" name="pending" />
          <el-tab-pane label="待收货" name="receiving" />
          <el-tab-pane label="已完成" name="completed" />
          <el-tab-pane label="已取消/拒绝" name="cancelled" />
        </el-tabs>
        <!-- 商家退货审核 -->
        <div v-if="isMerchant" class="return-audit-section">
          <div class="return-audit-header">
            <div>
              <h3>退货退款审核</h3>
              <p>处理买家提交的退货退款申请</p>
            </div>

            <el-button
              size="small"
              :loading="returnAuditLoading"
              @click="loadSellerReturnRequests"
            >
              刷新申请
            </el-button>
          </div>

          <el-table
            v-loading="returnAuditLoading"
            :data="returnRequests"
            border
            stripe
            empty-text="暂无退货退款申请"
            style="width: 100%"
          >
            <el-table-column prop="id" label="申请编号" width="90" />

            <el-table-column prop="orderId" label="订单编号" width="100" />

            <el-table-column prop="orderItemId" label="商品明细编号" width="120" />

            <el-table-column prop="buyerId" label="买家编号" width="100" />

            <el-table-column label="退货原因" min-width="150">
              <template #default="{ row }">
                {{ row.reason || '-' }}
              </template>
            </el-table-column>

            <el-table-column label="详细说明" min-width="180">
              <template #default="{ row }">
                {{ row.description || '-' }}
              </template>
            </el-table-column>

            <el-table-column label="退款金额" width="110">
              <template #default="{ row }">
                ￥{{ money(row.refundAmount) }}
              </template>
            </el-table-column>

            <el-table-column label="申请时间" min-width="165">
              <template #default="{ row }">
                {{ formatTime(row.applyTime || row.createTime) }}
              </template>
            </el-table-column>

            <el-table-column label="审核状态" width="110">
              <template #default="{ row }">
                <el-tag :type="getReturnStatusType(row.status)">
                  {{ getReturnStatusText(row.status) }}
                </el-tag>
              </template>
            </el-table-column>

            <el-table-column label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <template v-if="normalizeStatus(row.status) === 'PENDING'">
                  <el-button
                    link
                    type="success"
                    :loading="returnAuditOperatingId === row.id && returnAuditAction === 'approve'"
                    :disabled="returnAuditOperatingId !== null && returnAuditOperatingId !== row.id"
                    @click="auditReturn(row, true)"
                  >
                    通过
                  </el-button>

                  <el-button
                    link
                    type="danger"
                    :loading="returnAuditOperatingId === row.id && returnAuditAction === 'reject'"
                    :disabled="returnAuditOperatingId !== null && returnAuditOperatingId !== row.id"
                    @click="auditReturn(row, false)"
                  >
                    拒绝
                  </el-button>
                </template>

                <span v-else class="audit-finished">
                  已处理
                </span>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <div v-if="filteredOrders.length > 0">
          <div
            v-for="order in filteredOrders"
            :key="order.id"
            class="order-card"
          >
            <div class="order-header">
              <span>订单编号：{{ order.orderNo || order.id }}</span>

              <div class="order-header-tags">
                <el-tag :type="getStatusType(order.orderStatus)">
                  {{ getStatusText(order.orderStatus) }}
                </el-tag>

                <el-tag
                  v-if="!isMerchant && getOrderReturnSummary(order.id)"
                  :type="getReturnStatusType(getOrderReturnSummary(order.id).status)"
                >
                  {{ getReturnStatusText(getOrderReturnSummary(order.id).status) }}
                </el-tag>
              </div>
            </div>

            <div class="order-content">
              <div class="order-info">
                <p>
                  <span>订单金额：</span>
                  <strong>￥{{ money(order.totalAmount) }}</strong>
                </p>

                <p v-if="isMerchant">
                  <span>买家编号：</span>
                  {{ order.buyerId }}
                </p>

                <p v-else>
                  <span>卖家编号：</span>
                  {{ order.sellerId }}
                </p>

                <p>
                  <span>创建时间：</span>
                  {{ formatTime(order.createTime) }}
                </p>

                <p v-if="order.acceptedTime">
                  <span>商家接单时间：</span>
                  {{ formatTime(order.acceptedTime) }}
                </p>

                <p
                  v-if="normalizeStatus(order.orderStatus) === 'ACCEPTED' && order.acceptedTime"
                  class="auto-confirm-time"
                >
                  <span>自动确认收货：</span>
                  <strong>{{ getAutoConfirmText(order) }}</strong>
                </p>

                <p
                  v-if="normalizeStatus(order.orderStatus) === 'ACCEPTED' && !order.acceptedTime"
                  class="auto-confirm-time"
                >
                  <span>自动确认收货：</span>
                  <strong>暂时无法计算，请刷新订单</strong>
                </p>

                <p v-if="order.receivedTime">
                  <span>确认收货时间：</span>
                  {{ formatTime(order.receivedTime) }}
                </p>

                <p
                  v-if="!isMerchant && canReturnByTime(order)"
                  class="return-time-tip"
                >
                  <span>退货申请剩余时间：</span>
                  {{ getReturnTime(order) }}
                </p>

                <p v-if="order.meetingPlace">
                  <span>见面地点：</span>
                  {{ order.meetingPlace }}
                </p>

                <p v-if="order.meetingTime">
                  <span>见面时间：</span>
                  {{ formatTime(order.meetingTime) }}
                </p>
              </div>

              <div class="order-actions">
                <el-button
                  size="small"
                  :loading="detailLoadingId === order.id"
                  @click="showDetail(order)"
                >
                  订单详情
                </el-button>

                <template v-if="isMerchant">
                  <el-button
                    v-if="canAccept(order)"
                    type="success"
                    size="small"
                    :loading="operatingId === order.id"
                    @click="handleAccept(order)"
                  >
                    接单
                  </el-button>

                  <el-button
                    v-if="canReject(order)"
                    type="danger"
                    plain
                    size="small"
                    :loading="operatingId === order.id"
                    @click="handleReject(order)"
                  >
                    拒绝订单
                  </el-button>

                  <!-- 商家评价买家 -->
                  <el-button
                    v-if="normalizeStatus(order.orderStatus) === 'COMPLETED'"
                    type="warning"
                    size="small"
                    @click="openBuyerReview(order)"
                  >
                    评价买家
                  </el-button>
                </template>

                <template v-else>
                  <el-button
                    v-if="canCancel(order)"
                    type="danger"
                    plain
                    size="small"
                    :loading="operatingId === order.id"
                    @click="handleCancel(order)"
                  >
                    取消订单
                  </el-button>

                  <el-button
                    v-if="canConfirm(order)"
                    type="success"
                    size="small"
                    :loading="operatingId === order.id"
                    @click="handleConfirm(order)"
                  >
                    确认收货
                  </el-button>

                  <el-button
                    v-if="canReturnByTime(order)"
                    type="warning"
                    plain
                    size="small"
                    @click="openReturn(order)"
                  >
                    申请退货退款
                  </el-button>

                  <el-button
                    v-if="normalizeStatus(order.orderStatus) === 'COMPLETED'"
                    type="warning"
                    size="small"
                    @click="openReview(order)"
                  >
                    评价订单
                  </el-button>
                </template>
              </div>
            </div>
          </div>
        </div>

        <el-empty
          v-else
          :description="loading ? '正在加载订单...' : '暂无符合条件的订单'"
        />
      </el-card>
    </main>

    <!-- 订单详情弹窗 -->
    <el-dialog
      v-model="detailVisible"
      :title="isMerchant ? '商家订单详情' : '订单详情'"
      width="720px"
      destroy-on-close
      class="order-detail-dialog"
    >
      <div v-loading="detailLoading" v-if="currentDetail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="订单编号">
            {{ currentDetail.order?.orderNo || currentDetail.order?.id }}
          </el-descriptions-item>

          <el-descriptions-item label="订单状态">
            <el-tag :type="getStatusType(currentDetail.order?.orderStatus)">
              {{ getStatusText(currentDetail.order?.orderStatus) }}
            </el-tag>
          </el-descriptions-item>

          <el-descriptions-item label="订单金额">
            ￥{{ money(currentDetail.order?.totalAmount) }}
          </el-descriptions-item>

          <el-descriptions-item label="创建时间">
            {{ formatTime(currentDetail.order?.createTime) }}
          </el-descriptions-item>

          <el-descriptions-item label="买家编号">
            {{ currentDetail.order?.buyerId ?? '暂无' }}
          </el-descriptions-item>

          <el-descriptions-item label="卖家编号">
            {{ currentDetail.order?.sellerId ?? '暂无' }}
          </el-descriptions-item>

          <el-descriptions-item label="见面地点">
            {{ currentDetail.order?.meetingPlace || '未设置' }}
          </el-descriptions-item>

          <el-descriptions-item label="见面时间">
            {{ formatTime(currentDetail.order?.meetingTime) }}
          </el-descriptions-item>

          <el-descriptions-item label="卖家接单时间">
            {{ formatTime(currentDetail.order?.acceptedTime) }}
          </el-descriptions-item>

          <el-descriptions-item label="收货时间">
            {{ formatTime(currentDetail.order?.receivedTime) }}
          </el-descriptions-item>
        </el-descriptions>

        <h3 class="detail-title">订单商品明细</h3>

        <el-table
          :data="currentDetail.items || []"
          stripe
          border
          style="width: 100%"
          empty-text="暂无商品明细"
        >
          <el-table-column
            prop="productName"
            label="商品名称"
            min-width="150"
          />

          <el-table-column
            prop="quantity"
            label="数量"
            width="80"
            align="center"
          />

          <el-table-column label="单价" width="110" align="center">
            <template #default="{ row }">
              ￥{{ money(row.unitPrice) }}
            </template>
          </el-table-column>

          <el-table-column label="小计" width="120" align="center">
            <template #default="{ row }">
              <span class="price-text">
                ￥{{ money(row.subtotal) }}
              </span>
            </template>
          </el-table-column>
        </el-table>

        <template v-if="currentDetail.paymentDetails">
          <h3 class="detail-title">交易资金明细</h3>

          <el-descriptions :column="2" border>
            <el-descriptions-item label="商品总额">
              ￥{{ money(currentDetail.paymentDetails.grossAmount) }}
            </el-descriptions-item>

            <el-descriptions-item label="使用积分">
              {{ currentDetail.paymentDetails.pointsUsed || 0 }} 积分
            </el-descriptions-item>

            <el-descriptions-item label="积分抵扣">
              ￥{{ money(currentDetail.paymentDetails.discountAmount) }}
            </el-descriptions-item>

            <el-descriptions-item label="实际支付">
              <span class="price-text">
                ￥{{ money(currentDetail.paymentDetails.payAmount) }}
              </span>
            </el-descriptions-item>

            <el-descriptions-item label="手续费比例">
              {{ formatRate(currentDetail.paymentDetails.feeRate) }}
            </el-descriptions-item>

            <el-descriptions-item label="商家手续费">
              ￥{{ money(currentDetail.paymentDetails.feeAmount) }}
            </el-descriptions-item>

            <el-descriptions-item label="商家所得">
              <span class="income-text">
                ￥{{ money(currentDetail.paymentDetails.sellerAmount) }}
              </span>
            </el-descriptions-item>

            <el-descriptions-item label="资金状态">
              <el-tag :type="getFundStatusType(currentDetail.paymentDetails.fundStatus)">
                {{ getFundStatusText(currentDetail.paymentDetails.fundStatus) }}
              </el-tag>
            </el-descriptions-item>

            <el-descriptions-item label="资金冻结时间">
              {{ formatTime(currentDetail.paymentDetails.heldTime) }}
            </el-descriptions-item>

            <el-descriptions-item label="资金结算时间">
              {{ formatTime(currentDetail.paymentDetails.settledTime) }}
            </el-descriptions-item>
          </el-descriptions>
        </template>

        <el-empty
          v-else
          description="暂无资金明细"
          :image-size="65"
        />
      </div>

      <template #footer>
        <el-button @click="detailVisible = false">
          关闭
        </el-button>
      </template>
    </el-dialog>

    <!-- 退货退款申请弹窗 -->
    <el-dialog
      v-model="returnVisible"
      title="申请退货退款"
      width="580px"
      destroy-on-close
    >
      <div v-loading="returnLoading">
        <template v-if="returnOrder">
          <el-alert
            title="退货规则：确认收货后24小时内可以申请退货退款，提交后由商家审核。"
            type="warning"
            :closable="false"
            show-icon
          />

          <div class="return-order-info">
            <p>
              订单编号：
              {{ returnOrder.orderNo || returnOrder.id }}
            </p>

            <p>
              确认收货时间：
              {{ formatTime(returnOrder.receivedTime) }}
            </p>

            <p>
              剩余申请时间：
              <strong>{{ getReturnTime(returnOrder) }}</strong>
            </p>
          </div>

          <el-form label-position="top">
            <el-form-item label="选择退货商品">
              <el-select
                v-model="selectedReturnItemId"
                placeholder="请选择需要退货的商品"
                style="width: 100%"
              >
                <el-option
                  v-for="item in returnItems"
                  :key="item.id ?? item.orderItemId"
                  :label="getReturnItemLabel(item)"
                  :value="item.id ?? item.orderItemId"
                />
              </el-select>
            </el-form-item>

            <el-form-item label="退货原因">
              <el-select
                v-model="returnReason"
                placeholder="请选择退货原因"
                style="width: 100%"
              >
                <el-option
                  v-for="reason in returnReasons"
                  :key="reason"
                  :label="reason"
                  :value="reason"
                />
              </el-select>
            </el-form-item>

            <el-form-item label="详细说明">
              <el-input
                v-model="returnDescription"
                type="textarea"
                :rows="4"
                maxlength="500"
                show-word-limit
                placeholder="请描述商品问题或申请退货的具体原因"
              />
            </el-form-item>
          </el-form>

          <el-empty
            v-if="returnItems.length === 0 && !returnLoading"
            description="该订单没有可以申请退货的商品"
            :image-size="75"
          />
        </template>
      </div>

      <template #footer>
        <el-button @click="returnVisible = false">
          取消
        </el-button>

        <el-button
          type="warning"
          :loading="returnSubmitting"
          :disabled="returnItems.length === 0 || returnLoading"
          @click="submitReturn"
        >
          提交退货申请
        </el-button>
      </template>
    </el-dialog>

    <!-- 买家订单评价弹窗 -->
    <el-dialog
      v-model="reviewVisible"
      title="订单评价"
      width="620px"
      destroy-on-close
    >
      <div v-loading="reviewLoading">
        <template v-if="reviewOrder">
          <div class="review-order-info">
            <p>订单编号：{{ reviewOrder.orderNo || reviewOrder.id }}</p>
            <p>卖家编号：{{ reviewOrder.sellerId }}</p>
          </div>

          <el-divider />

          <div class="review-section">
            <h3>一、商品评价</h3>

            <el-form label-position="top">
              <el-form-item label="选择评价商品">
                <el-select
                  v-model="selectedProductId"
                  placeholder="请选择要评价的商品"
                  style="width: 100%"
                >
                  <el-option
                    v-for="item in reviewItems"
                    :key="item.productId"
                    :label="item.productName || ('商品ID：' + item.productId)"
                    :value="item.productId"
                  />
                </el-select>
              </el-form-item>

              <el-form-item label="商品评分">
                <el-rate
                  v-model="productRating"
                  :texts="['很差', '较差', '一般', '满意', '非常满意']"
                  show-text
                />
              </el-form-item>

              <el-form-item label="商品评价内容">
                <el-input
                  v-model="productContent"
                  type="textarea"
                  :rows="3"
                  maxlength="500"
                  show-word-limit
                  placeholder="请分享商品质量、成色、使用体验等"
                />
              </el-form-item>

              <el-button
                type="primary"
                :loading="productReviewSubmitting"
                :disabled="productReviewSubmitted"
                @click="submitProductReview"
              >
                {{ productReviewSubmitted ? '商品评价已提交' : '提交商品评价' }}
              </el-button>
            </el-form>
          </div>

          <el-divider />

          <div class="review-section">
            <h3>二、商家服务评价</h3>

            <el-form label-position="top">
              <el-form-item label="商家服务评分">
                <el-rate
                  v-model="merchantRating"
                  :texts="['很差', '较差', '一般', '满意', '非常满意']"
                  show-text
                />
              </el-form-item>

              <el-form-item label="商家服务评价内容">
                <el-input
                  v-model="merchantContent"
                  type="textarea"
                  :rows="3"
                  maxlength="500"
                  show-word-limit
                  placeholder="请评价商家的服务态度、沟通情况等"
                />
              </el-form-item>

              <el-button
                type="success"
                :loading="merchantReviewSubmitting"
                :disabled="merchantReviewSubmitted"
                @click="submitMerchantReview"
              >
                {{ merchantReviewSubmitted ? '商家评价已提交' : '提交商家评价' }}
              </el-button>
            </el-form>
          </div>
        </template>

        <el-empty
          v-else
          description="无法获取订单评价信息"
        />
      </div>

      <template #footer>
        <el-button @click="reviewVisible = false">
          关闭
        </el-button>
      </template>
    </el-dialog>

    <!-- 商家评价买家弹窗 -->
    <el-dialog
      v-model="buyerReviewVisible"
      title="评价买家"
      width="520px"
      destroy-on-close
    >
      <div v-loading="buyerReviewLoading">
        <template v-if="buyerReviewOrder">
          <div class="review-order-info">
            <p>
              订单编号：
              {{ buyerReviewOrder.orderNo || buyerReviewOrder.id }}
            </p>
            <p>
              买家编号：
              {{ buyerReviewOrder.buyerId }}
            </p>
          </div>

          <el-divider />

          <el-alert
            title="请根据买家的交易表现、沟通态度和履约情况进行客观评价。"
            type="info"
            :closable="false"
            show-icon
          />

          <el-form label-position="top" style="margin-top: 20px">
            <el-form-item label="买家信用评分">
              <el-rate
                v-model="buyerRating"
                :texts="['很差', '较差', '一般', '满意', '非常满意']"
                show-text
              />
            </el-form-item>

            <el-form-item label="评价内容">
              <el-input
                v-model="buyerContent"
                type="textarea"
                :rows="4"
                maxlength="500"
                show-word-limit
                placeholder="请评价买家的沟通态度、付款情况、收货情况等"
              />
            </el-form-item>
          </el-form>

          <el-alert
            v-if="buyerReviewSubmitted"
            title="该订单已经评价过买家"
            type="success"
            :closable="false"
            show-icon
          />
        </template>
      </div>

      <template #footer>
        <el-button @click="buyerReviewVisible = false">
          关闭
        </el-button>

        <el-button
          v-if="!buyerReviewSubmitted"
          type="primary"
          :loading="buyerReviewSubmitting"
          :disabled="buyerReviewLoading || !buyerReviewOrder"
          @click="submitBuyerReview"
        >
          提交评价
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'

import request from '../../api/request'

import {
  getMyOrders,
  getSellerOrders,
  getOrderDetail,
  cancelOrder,
  acceptOrder,
  rejectOrder,
  confirmReceipt
} from '../../api/order'

const router = useRouter()

const role = localStorage.getItem('role')
const isMerchant = role === 'MERCHANT'

const orders = ref([])
// 商家退货审核状态
const returnAuditLoading = ref(false)
const returnAuditOperatingId = ref(null)
const returnAuditAction = ref('')
const activeTab = ref('all')

const detailVisible = ref(false)
const currentDetail = ref(null)

const loading = ref(false)
const detailLoading = ref(false)
const detailLoadingId = ref(null)
const operatingId = ref(null)

// 买家评价商品、商家相关状态
const reviewVisible = ref(false)
const reviewLoading = ref(false)
const reviewOrder = ref(null)
const reviewItems = ref([])
const selectedProductId = ref(null)

const productRating = ref(5)
const productContent = ref('')

const merchantRating = ref(5)
const merchantContent = ref('')

const productReviewSubmitting = ref(false)
const merchantReviewSubmitting = ref(false)

const productReviewSubmitted = ref(false)
const merchantReviewSubmitted = ref(false)

// 商家评价买家相关状态
const buyerReviewVisible = ref(false)
const buyerReviewLoading = ref(false)
const buyerReviewSubmitting = ref(false)
const buyerReviewOrder = ref(null)
const buyerRating = ref(5)
const buyerContent = ref('')
const buyerReviewSubmitted = ref(false)

// 退货申请相关状态
const returnVisible = ref(false)
const returnLoading = ref(false)
const returnSubmitting = ref(false)

const returnOrder = ref(null)
const returnItems = ref([])
const selectedReturnItemId = ref(null)

const returnReason = ref('')
const returnDescription = ref('')

const returnRequests = ref([])

// 倒计时与自动刷新
const currentTime = ref(Date.now())
let returnTimer = null
let autoRefreshTimer = null

// 自动确认收货期限：商家接单后7天
const AUTO_CONFIRM_DAYS = 7
const AUTO_CONFIRM_MS = AUTO_CONFIRM_DAYS * 24 * 60 * 60 * 1000

const returnReasons = [
  '商品与描述不符',
  '商品存在质量问题',
  '商品损坏或无法正常使用',
  '收到错误商品',
  '其他原因'
]

// 返回对应页面
function goBack() {
  if (isMerchant) {
    router.push('/merchant')
  } else {
    router.push('/')
  }
}

// 提取错误信息
function getErrorMessage(error, defaultMessage) {
  return (
    error?.response?.data?.message ||
    error?.response?.data?.msg ||
    error?.message ||
    defaultMessage
  )
}

// 判断是否为用户取消弹窗
function isCancelError(error) {
  return error === 'cancel' ||
    error === 'close' ||
    error === 'closed'
}

// 兼容不同列表响应格式
function extractList(res) {
  let data = res?.data ?? res

  if (data?.data !== undefined) {
    data = data.data
  }

  if (Array.isArray(data)) return data
  if (Array.isArray(data?.records)) return data.records
  if (Array.isArray(data?.list)) return data.list

  return []
}

// 兼容不同详情响应格式
function extractData(res) {
  let data = res?.data ?? res

  if (data?.data && !data.order) {
    data = data.data
  }

  return data
}

// 统一解析后端时间
function parseTime(value) {
  if (!value) return 0

  const normalized = String(value).replace(' ', 'T')
  const timestamp = new Date(normalized).getTime()

  return Number.isFinite(timestamp) ? timestamp : 0
}

// 根据角色加载订单
async function loadOrders(silent = false) {
  if (loading.value) return

  if (!silent) {
    loading.value = true
  }

  try {
    const res = isMerchant
      ? await getSellerOrders()
      : await getMyOrders()

    orders.value = extractList(res)

    if (isMerchant) {
      await loadSellerReturnRequests()
    } else {
      await loadReturnRequests()
    }
  } catch (error) {
    console.error('获取订单失败：', error)

    if (!silent) {
      ElMessage.error(
        getErrorMessage(error, '获取订单失败，请稍后重试')
      )
    }
  } finally {
    if (!silent) {
      loading.value = false
    }
  }
}

// 获取买家的退货申请记录
async function loadReturnRequests() {
  if (isMerchant) return

  try {
    const res = await request({
      url: '/return/buyer',
      method: 'get'
    })

    returnRequests.value = extractList(res)
  } catch (error) {
    console.error('获取退货记录失败：', error)
  }
}

// 商家获取自己收到的退货申请
async function loadSellerReturnRequests() {
  if (!isMerchant) return

  returnAuditLoading.value = true

  try {
    const res = await request({
      url: '/return/seller',
      method: 'get'
    })

    returnRequests.value = extractList(res)
  } catch (error) {
    console.error('获取商家退货申请失败：', error)

    ElMessage.error(
      getErrorMessage(error, '获取退货申请失败')
    )
  } finally {
    returnAuditLoading.value = false
  }
}

// 商家审核退货申请
async function auditReturn(row, approved) {
  if (!row || !row.id) {
    ElMessage.warning('退货申请信息不存在')
    return
  }

  if (normalizeStatus(row.status) !== 'PENDING') {
    ElMessage.warning('该申请已经处理，不能重复审核')
    return
  }

  try {
    await ElMessageBox.confirm(
      approved
        ? `确定通过订单 ${row.orderId} 的退货退款申请吗？通过后系统将执行退款。`
        : `确定拒绝订单 ${row.orderId} 的退货退款申请吗？`,
      approved ? '确认退货审核' : '确认拒绝申请',
      {
        confirmButtonText: approved ? '确认通过' : '确认拒绝',
        cancelButtonText: '取消',
        type: approved ? 'success' : 'warning'
      }
    )
  } catch {
    return
  }

  returnAuditOperatingId.value = row.id
  returnAuditAction.value = approved ? 'approve' : 'reject'

  try {
    await request({
      url: `/return/audit/${row.id}`,
      method: 'put',
      params: {
        approved: approved
      }
    })

    ElMessage.success(
      approved
        ? '退货审核通过，退款处理成功'
        : '已拒绝该退货申请'
    )

    // 重新加载退货申请和订单
    await loadSellerReturnRequests()
    await loadOrders(true)
  } catch (error) {
    console.error('退货审核失败：', error)

    ElMessage.error(
      getErrorMessage(error, '退货审核失败，请稍后重试')
    )
  } finally {
    returnAuditOperatingId.value = null
    returnAuditAction.value = ''
  }
}

// 订单状态
function normalizeStatus(status) {
  return String(status || '').toUpperCase()
}

function getStatusText(status) {
  const statusMap = {
    PENDING: '待卖家接单',
    ACCEPTED: '待买家收货',
    COMPLETED: '已完成',
    CANCELLED: '已取消',
    REJECTED: '已拒绝'
  }

  return statusMap[normalizeStatus(status)] || '未知状态'
}

function getStatusType(status) {
  const typeMap = {
    PENDING: 'warning',
    ACCEPTED: 'primary',
    COMPLETED: 'success',
    CANCELLED: 'info',
    REJECTED: 'danger'
  }

  return typeMap[normalizeStatus(status)] || 'info'
}

// 资金状态文字
function getFundStatusText(status) {
  const statusMap = {
    FROZEN: '冻结中',
    HELD: '托管中',
    SETTLED: '已结算',
    REFUNDED: '已退款',
    CANCELLED: '已取消'
  }

  return statusMap[normalizeStatus(status)] || status || '暂无'
}

function getFundStatusType(status) {
  const typeMap = {
    FROZEN: 'warning',
    HELD: 'warning',
    SETTLED: 'success',
    REFUNDED: 'info',
    CANCELLED: 'info'
  }

  return typeMap[normalizeStatus(status)] || 'info'
}

// 手续费比例格式化
function formatRate(value) {
  if (value === null || value === undefined || value === '') {
    return '暂无'
  }

  const rate = Number(value)

  if (!Number.isFinite(rate)) {
    return value
  }

  return `${rate <= 1 ? (rate * 100).toFixed(2) : rate.toFixed(2)}%`
}

// 订单筛选
const filteredOrders = computed(() => {
  if (activeTab.value === 'all') {
    return orders.value
  }

  return orders.value.filter(order => {
    const status = normalizeStatus(order.orderStatus)

    if (activeTab.value === 'pending') {
      return status === 'PENDING'
    }

    if (activeTab.value === 'receiving') {
      return status === 'ACCEPTED'
    }

    if (activeTab.value === 'completed') {
      return status === 'COMPLETED'
    }

    if (activeTab.value === 'cancelled') {
      return status === 'CANCELLED' || status === 'REJECTED'
    }

    return true
  })
})

// 操作权限
function canAccept(order) {
  return normalizeStatus(order.orderStatus) === 'PENDING'
}

function canReject(order) {
  return normalizeStatus(order.orderStatus) === 'PENDING'
}

function canCancel(order) {
  return normalizeStatus(order.orderStatus) === 'PENDING'
}

function canConfirm(order) {
  return normalizeStatus(order.orderStatus) === 'ACCEPTED'
}

// 获取自动确认收货剩余时间
function getAutoConfirmRemaining(order) {
  if (normalizeStatus(order?.orderStatus) !== 'ACCEPTED') {
    return null
  }

  const acceptedTimestamp = parseTime(order.acceptedTime)

  if (!acceptedTimestamp) {
    return null
  }

  const deadline = acceptedTimestamp + AUTO_CONFIRM_MS

  return Math.max(0, deadline - currentTime.value)
}

// 格式化自动确认倒计时
function getAutoConfirmText(order) {
  const remaining = getAutoConfirmRemaining(order)

  if (remaining === null) {
    return '无法计算'
  }

  if (remaining <= 0) {
    return '已达到自动确认时间，等待系统更新'
  }

  const days = Math.floor(remaining / 86400000)
  const hours = Math.floor((remaining % 86400000) / 3600000)
  const minutes = Math.floor((remaining % 3600000) / 60000)
  const seconds = Math.floor((remaining % 60000) / 1000)

  return `${days}天 ${hours}小时 ${minutes}分 ${seconds}秒`
}

// 获取确认收货时间
function getReceivedTimestamp(order) {
  return parseTime(order?.receivedTime)
}

// 判断订单是否处于24小时退货期限内
function canReturnByTime(order) {
  if (isMerchant) return false

  if (normalizeStatus(order?.orderStatus) !== 'COMPLETED') {
    return false
  }

  const receivedTimestamp = getReceivedTimestamp(order)

  if (!receivedTimestamp) return false

  const deadline = receivedTimestamp + 24 * 60 * 60 * 1000

  return currentTime.value < deadline
}

// 计算剩余退货时间
function getReturnTime(order) {
  const receivedTimestamp = getReceivedTimestamp(order)

  if (!receivedTimestamp) return '无法计算'

  const remaining =
    receivedTimestamp + 24 * 60 * 60 * 1000 - currentTime.value

  if (remaining <= 0) return '已超过退货期限'

  const hours = Math.floor(remaining / 3600000)
  const minutes = Math.floor((remaining % 3600000) / 60000)
  const seconds = Math.floor((remaining % 60000) / 1000)

  return `${hours}小时${minutes}分${seconds}秒`
}

// 获取订单的退货申请记录
function getOrderReturnRequests(orderId) {
  return returnRequests.value.filter(item =>
    Number(item.orderId) === Number(orderId)
  )
}

// 获取订单退货状态摘要
function getOrderReturnSummary(orderId) {
  const records = getOrderReturnRequests(orderId)

  if (records.length === 0) return null

  const pending = records.find(item =>
    normalizeStatus(item.status) === 'PENDING'
  )

  if (pending) return pending

  const refunded = records.find(item =>
    normalizeStatus(item.status) === 'REFUNDED'
  )

  if (refunded) return refunded

  return records[0]
}

// 判断商品是否已经存在有效退货申请
function hasActiveReturnRequest(orderId, orderItemId) {
  return returnRequests.value.some(item => {
    return Number(item.orderId) === Number(orderId) &&
      Number(item.orderItemId) === Number(orderItemId) &&
      ['PENDING', 'REFUNDED'].includes(
        normalizeStatus(item.status)
      )
  })
}

// 退货申请状态文字
function getReturnStatusText(status) {
  const statusMap = {
    PENDING: '退货审核中',
    REFUNDED: '已退款',
    REJECTED: '退货申请被驳回'
  }

  return statusMap[normalizeStatus(status)] || '退货状态未知'
}

// 退货申请状态颜色
function getReturnStatusType(status) {
  const typeMap = {
    PENDING: 'warning',
    REFUNDED: 'success',
    REJECTED: 'danger'
  }

  return typeMap[normalizeStatus(status)] || 'info'
}

// 获取商品退货选项文字
function getReturnItemLabel(item) {
  const name = item.productName || `商品ID：${item.productId || item.id}`
  const quantity = item.quantity ?? 1

  return `${name}（数量：${quantity}）`
}

// 打开退货申请弹窗
async function openReturn(order) {
  if (!canReturnByTime(order)) {
    ElMessage.warning('该订单已超过24小时退货期限或不符合申请条件')
    return
  }

  returnVisible.value = true
  returnLoading.value = true

  returnOrder.value = order
  returnItems.value = []
  selectedReturnItemId.value = null
  returnReason.value = ''
  returnDescription.value = ''

  try {
    await loadReturnRequests()

    const res = await getOrderDetail(order.id)
    const data = extractData(res)

    if (!data?.order) {
      throw new Error('订单详情数据格式不正确')
    }

    if (!canReturnByTime(data.order)) {
      throw new Error('该订单已超过24小时退货期限')
    }

    returnOrder.value = data.order

    returnItems.value = (data.items || []).filter(item => {
      const itemId = item.id ?? item.orderItemId

      if (itemId === null || itemId === undefined) {
        return false
      }

      return !hasActiveReturnRequest(order.id, itemId)
    })

    if (returnItems.value.length === 1) {
      selectedReturnItemId.value =
        returnItems.value[0].id ??
        returnItems.value[0].orderItemId
    }

    if (returnItems.value.length === 0) {
      ElMessage.warning('该订单的商品均已申请退货或没有可申请的商品')
    }
  } catch (error) {
    console.error('加载退货商品失败：', error)

    returnVisible.value = false

    ElMessage.error(
      getErrorMessage(error, '获取退货商品失败')
    )
  } finally {
    returnLoading.value = false
  }
}

// 提交退货申请
async function submitReturn() {
  if (!returnOrder.value?.id) {
    ElMessage.warning('订单信息不存在')
    return
  }

  if (!canReturnByTime(returnOrder.value)) {
    ElMessage.warning('已超过24小时退货期限，无法申请')
    return
  }

  if (
    selectedReturnItemId.value === null ||
    selectedReturnItemId.value === undefined
  ) {
    ElMessage.warning('请选择需要退货的商品')
    return
  }

  if (!returnReason.value) {
    ElMessage.warning('请选择退货原因')
    return
  }

  if (hasActiveReturnRequest(
    returnOrder.value.id,
    selectedReturnItemId.value
  )) {
    ElMessage.warning('该商品已经存在有效退货申请')
    await loadReturnRequests()
    return
  }

  returnSubmitting.value = true

  try {
    await request({
      url: '/return/apply',
      method: 'post',
      data: {
        orderId: returnOrder.value.id,
        orderItemId: selectedReturnItemId.value,
        reason: returnReason.value,
        description: returnDescription.value.trim()
      }
    })

    ElMessage.success('退货申请提交成功，请等待商家审核')

    returnVisible.value = false

    await loadReturnRequests()
  } catch (error) {
    console.error('提交退货申请失败：', error)

    ElMessage.error(
      getErrorMessage(error, '退货申请提交失败，请稍后重试')
    )
  } finally {
    returnSubmitting.value = false
  }
}

// 商家接单
async function handleAccept(order) {
  try {
    await ElMessageBox.confirm(
      '确定接受这个订单吗？',
      '商家接单',
      {
        confirmButtonText: '确认接单',
        cancelButtonText: '暂不接单',
        type: 'success'
      }
    )

    operatingId.value = order.id

    await acceptOrder(order.id)

    ElMessage.success('接单成功')
    await loadOrders()
  } catch (error) {
    if (!isCancelError(error)) {
      console.error('接单失败：', error)

      ElMessage.error(
        getErrorMessage(error, '接单失败，请稍后重试')
      )
    }
  } finally {
    operatingId.value = null
  }
}

// 商家拒绝订单
async function handleReject(order) {
  try {
    await ElMessageBox.confirm(
      '确定拒绝这个订单吗？拒绝后订单将无法继续交易。',
      '拒绝订单',
      {
        confirmButtonText: '确认拒绝',
        cancelButtonText: '返回',
        type: 'warning'
      }
    )

    operatingId.value = order.id

    await rejectOrder(order.id)

    ElMessage.success('已拒绝订单')
    await loadOrders()
  } catch (error) {
    if (!isCancelError(error)) {
      console.error('拒绝订单失败：', error)

      ElMessage.error(
        getErrorMessage(error, '拒绝订单失败，请稍后重试')
      )
    }
  } finally {
    operatingId.value = null
  }
}

// 买家取消订单
async function handleCancel(order) {
  try {
    await ElMessageBox.confirm(
      '确定取消这个订单吗？取消后商品库存将恢复。',
      '取消订单',
      {
        confirmButtonText: '确定取消',
        cancelButtonText: '暂不取消',
        type: 'warning'
      }
    )

    operatingId.value = order.id

    await cancelOrder(order.id)

    ElMessage.success('订单取消成功')
    await loadOrders()
  } catch (error) {
    if (!isCancelError(error)) {
      console.error('取消订单失败：', error)

      ElMessage.error(
        getErrorMessage(error, '取消订单失败，请稍后重试')
      )
    }
  } finally {
    operatingId.value = null
  }
}

// 买家确认收货
async function handleConfirm(order) {
  try {
    await ElMessageBox.confirm(
      '确认已经收到商品吗？确认后订单将完成，退货申请期限将从确认收货时间开始计算。',
      '确认收货',
      {
        confirmButtonText: '确认收货',
        cancelButtonText: '再想想',
        type: 'warning'
      }
    )

    operatingId.value = order.id

    await confirmReceipt(order.id)

    ElMessage.success('确认收货成功')
    await loadOrders()
  } catch (error) {
    if (!isCancelError(error)) {
      console.error('确认收货失败：', error)

      ElMessage.error(
        getErrorMessage(error, '确认收货失败，请稍后重试')
      )
    }
  } finally {
    operatingId.value = null
  }
}

// 买家和商家查看订单详情
async function showDetail(order) {
  detailVisible.value = true
  detailLoading.value = true
  detailLoadingId.value = order.id
  currentDetail.value = null

  try {
    const res = await getOrderDetail(order.id)
    const data = extractData(res)

    if (!data || !data.order) {
      throw new Error('订单详情数据格式不正确')
    }

    currentDetail.value = data
  } catch (error) {
    console.error('获取订单详情失败：', error)

    detailVisible.value = false

    ElMessage.error(
      getErrorMessage(error, '获取订单详情失败，请稍后重试')
    )
  } finally {
    detailLoading.value = false
    detailLoadingId.value = null
  }
}

// 打开买家评价弹窗并加载订单商品
async function openReview(order) {
  if (isMerchant) return

  reviewVisible.value = true
  reviewLoading.value = true

  reviewOrder.value = order
  reviewItems.value = []
  selectedProductId.value = null

  productRating.value = 5
  productContent.value = ''
  merchantRating.value = 5
  merchantContent.value = ''

  productReviewSubmitted.value = false
  merchantReviewSubmitted.value = false

  try {
    const res = await getOrderDetail(order.id)
    const data = extractData(res)

    if (!data || !data.order) {
      throw new Error('订单详情数据格式不正确')
    }

    if (normalizeStatus(data.order.orderStatus) !== 'COMPLETED') {
      throw new Error('只有已完成的订单才能评价')
    }

    reviewOrder.value = data.order

    reviewItems.value = (data.items || []).filter(item => {
      return item.productId !== null &&
        item.productId !== undefined
    })

    if (reviewItems.value.length > 0) {
      selectedProductId.value = reviewItems.value[0].productId
    } else {
      ElMessage.warning('该订单没有可识别的商品编号，暂时无法评价商品')
    }
  } catch (error) {
    console.error('加载评价订单失败：', error)
    reviewVisible.value = false

    ElMessage.error(
      getErrorMessage(error, '加载订单评价信息失败')
    )
  } finally {
    reviewLoading.value = false
  }
}

// 提交商品评价
async function submitProductReview() {
  if (!reviewOrder.value?.id) {
    ElMessage.warning('订单信息不存在')
    return
  }

  if (!selectedProductId.value) {
    ElMessage.warning('请选择要评价的商品')
    return
  }

  if (!productRating.value) {
    ElMessage.warning('请选择商品评分')
    return
  }

  if (!productContent.value.trim()) {
    ElMessage.warning('请填写商品评价内容')
    return
  }

  productReviewSubmitting.value = true

  try {
    await request({
      url: `/product/reviews/${reviewOrder.value.id}/${selectedProductId.value}`,
      method: 'post',
      data: {
        rating: productRating.value,
        content: productContent.value.trim()
      }
    })

    productReviewSubmitted.value = true
    ElMessage.success('商品评价提交成功')
  } catch (error) {
    console.error('商品评价提交失败：', error)

    ElMessage.error(
      getErrorMessage(error, '商品评价提交失败，请稍后重试')
    )
  } finally {
    productReviewSubmitting.value = false
  }
}

// 提交商家服务评价
async function submitMerchantReview() {
  if (!reviewOrder.value?.id) {
    ElMessage.warning('订单信息不存在')
    return
  }

  if (!reviewOrder.value.sellerId) {
    ElMessage.warning('订单中没有卖家信息')
    return
  }

  if (!merchantRating.value) {
    ElMessage.warning('请选择商家服务评分')
    return
  }

  if (!merchantContent.value.trim()) {
    ElMessage.warning('请填写商家服务评价内容')
    return
  }

  merchantReviewSubmitting.value = true

  try {
    await request({
      url: `/merchant/reviews/${reviewOrder.value.id}`,
      method: 'post',
      data: {
        rating: merchantRating.value,
        content: merchantContent.value.trim()
      }
    })

    merchantReviewSubmitted.value = true
    ElMessage.success('商家服务评价提交成功')
  } catch (error) {
    console.error('商家评价提交失败：', error)

    ElMessage.error(
      getErrorMessage(error, '商家评价提交失败，请稍后重试')
    )
  } finally {
    merchantReviewSubmitting.value = false
  }
}

// 商家打开评价买家弹窗
async function openBuyerReview(order) {
  if (!isMerchant) {
    ElMessage.warning('只有商家可以评价买家')
    return
  }

  if (normalizeStatus(order.orderStatus) !== 'COMPLETED') {
    ElMessage.warning('只有已完成的订单才能评价买家')
    return
  }

  if (
    order.buyerId === null ||
    order.buyerId === undefined
  ) {
    ElMessage.warning('订单中没有买家信息')
    return
  }

  buyerReviewVisible.value = true
  buyerReviewLoading.value = true
  buyerReviewOrder.value = order
  buyerRating.value = 5
  buyerContent.value = ''
  buyerReviewSubmitted.value = false

  try {
    // 查询该买家收到的评价记录
    const res = await request({
      url: `/merchant/buyer-reviews/${order.buyerId}`,
      method: 'get'
    })

    const data = extractData(res)
    const reviews = data?.reviews || []

    // 判断当前订单是否已经评价过
    buyerReviewSubmitted.value = reviews.some(item =>
      Number(item.orderId) === Number(order.id)
    )
  } catch (error) {
    console.error('查询买家评价记录失败：', error)

    ElMessage.error(
      getErrorMessage(error, '查询评价记录失败')
    )

    buyerReviewVisible.value = false
  } finally {
    buyerReviewLoading.value = false
  }
}

// 提交商家对买家的评价
async function submitBuyerReview() {
  if (!buyerReviewOrder.value?.id) {
    ElMessage.warning('订单信息不存在')
    return
  }

  if (!buyerRating.value || buyerRating.value < 1 || buyerRating.value > 5) {
    ElMessage.warning('请选择1～5星的买家评分')
    return
  }

  if (!buyerContent.value.trim()) {
    ElMessage.warning('请填写评价内容')
    return
  }

  if (buyerReviewSubmitted.value) {
    ElMessage.warning('该订单已经评价过买家')
    return
  }

  buyerReviewSubmitting.value = true

  try {
    await request({
      url: `/merchant/buyer-reviews/${buyerReviewOrder.value.id}`,
      method: 'post',
      data: {
        rating: buyerRating.value,
        content: buyerContent.value.trim()
      }
    })

    buyerReviewSubmitted.value = true

    ElMessage.success('买家评价提交成功')
  } catch (error) {
    console.error('评价买家失败：', error)

    ElMessage.error(
      getErrorMessage(error, '评价买家失败，请稍后重试')
    )
  } finally {
    buyerReviewSubmitting.value = false
  }
}

// 金额格式化
function money(value) {
  const number = Number(value ?? 0)
  return Number.isFinite(number) ? number.toFixed(2) : '0.00'
}

// 时间格式化
function formatTime(value) {
  if (!value) return '暂无'
  return String(value).replace('T', ' ')
}

// 页面初始化
onMounted(() => {
  if (
    !localStorage.getItem('token') ||
    (role !== 'MERCHANT' && role !== 'USER')
  ) {
    ElMessage.warning('请使用普通用户或商家账号登录')
    router.push('/login')
    return
  }

  // 每秒刷新倒计时
  returnTimer = setInterval(() => {
    currentTime.value = Date.now()
  }, 1000)

  // 首次加载订单
  loadOrders()

  // 每10秒向后端获取最新订单状态
  autoRefreshTimer = setInterval(() => {
    loadOrders(true)
  }, 10000)
})

onUnmounted(() => {
  if (returnTimer) {
    clearInterval(returnTimer)
    returnTimer = null
  }

  if (autoRefreshTimer) {
    clearInterval(autoRefreshTimer)
    autoRefreshTimer = null
  }
})
</script>

<style scoped>
.orders-page {
  min-height: 100vh;
  background: #f5f7fa;
}

.page-header {
  background: #fff;
  border-bottom: 1px solid #ebeef5;
}

.header-inner {
  max-width: 1200px;
  height: 65px;
  margin: 0 auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-inner h2 {
  color: #409eff;
  cursor: pointer;
}

.orders-container {
  max-width: 1200px;
  margin: 30px auto;
  padding: 0 12px;
}

.title-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  gap: 15px;
}

.title-row h2 {
  color: #303133;
  margin: 0;
}

.page-tip {
  margin: 8px 0 0;
  color: #909399;
  font-size: 13px;
}

.order-card {
  padding: 20px;
  margin-bottom: 16px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  background: #fff;
  transition: box-shadow 0.2s;
}

.order-card:hover {
  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.05);
}

.order-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 15px;
  border-bottom: 1px solid #ebeef5;
  color: #606266;
  font-size: 14px;
  gap: 12px;
  flex-wrap: wrap;
}

.order-header-tags {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.order-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 16px;
  gap: 15px;
}

.order-info p {
  margin: 8px 0;
  color: #606266;
  font-size: 14px;
}

.order-info p span {
  color: #909399;
}

.order-info strong {
  color: #f56c6c;
  font-size: 18px;
}

.auto-confirm-time {
  color: #e67e22 !important;
  font-weight: 500;
}

.auto-confirm-time span {
  color: #e67e22 !important;
}

.auto-confirm-time strong {
  color: #e67e22;
  font-size: 14px;
}

.return-time-tip {
  color: #e6a23c !important;
}

.return-time-tip span {
  color: #e6a23c !important;
}

.order-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.detail-title {
  margin: 24px 0 13px;
  font-size: 16px;
  color: #303133;
  padding-left: 10px;
  border-left: 3px solid #409eff;
}

.price-text {
  color: #f56c6c;
  font-weight: 600;
}

.income-text {
  color: #67c23a;
  font-weight: 600;
}

.review-order-info {
  color: #606266;
  font-size: 14px;
}

.review-order-info p {
  margin: 8px 0;
}

.review-section h3 {
  font-size: 16px;
  margin: 8px 0 18px;
  color: #303133;
}

.return-order-info {
  margin: 18px 0;
  padding: 14px;
  background: #f8f9fb;
  border-radius: 6px;
  color: #606266;
  font-size: 14px;
}

.return-order-info p {
  margin: 8px 0;
}

.return-order-info strong {
  color: #e6a23c;
}
.return-audit-section {
  margin: 20px 0;
  padding: 20px;
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 8px;
}

.return-audit-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 18px;
}

.return-audit-header h3 {
  margin: 0 0 8px;
  font-size: 18px;
  color: #303133;
}

.return-audit-header p {
  margin: 0;
  font-size: 13px;
  color: #909399;
}

.audit-finished {
  color: #909399;
  font-size: 13px;
}

@media (max-width: 768px) {
  .header-inner,
  .orders-container {
    margin-left: 12px;
    margin-right: 12px;
  }

  .header-inner {
    padding: 0 12px;
  }

  .header-inner h2 {
    font-size: 16px;
  }

  .order-content {
    align-items: flex-start;
    flex-direction: column;
  }

  .order-actions {
    width: 100%;
  }

  .title-row {
    align-items: flex-start;
  }
}
</style>
