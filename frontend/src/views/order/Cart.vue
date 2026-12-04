
<template>
  <div class="cart-page">
    <header class="page-header">
      <div class="header-inner">
        <h2 @click="$router.push('/')">校园二手交易平台</h2>
        <el-button @click="$router.push('/')">返回首页</el-button>
      </div>
    </header>

    <main class="cart-container">
      <div class="title-row">
        <h2>我的购物车</h2>
        <el-button
          v-if="cartList.length > 0"
          type="danger"
          plain
          @click="handleClear"
        >
          清空购物车
        </el-button>
      </div>

      <el-card shadow="never" class="cart-card">
        <el-table
          v-if="cartList.length > 0"
          :data="cartList"
          style="width: 100%"
          row-key="id"
        >
          <el-table-column label="商品信息" min-width="230">
            <template #default="{ row }">
              <div class="product-info">
                <div class="product-placeholder">
                  <el-icon :size="30"><Goods /></el-icon>
                </div>
                <div>
                  <div
                    class="product-name"
                    @click="goDetail(row.productId)"
                  >
                    {{ row.productName }}
                  </div>
                  <div class="product-category">
                    {{ row.category || '未分类' }}
                  </div>
                </div>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="单价" width="120" align="center">
            <template #default="{ row }">
              <span class="price">￥{{ money(row.price) }}</span>
            </template>
          </el-table-column>

          <el-table-column label="库存" width="100" align="center">
            <template #default="{ row }">
              {{ row.stock }}
            </template>
          </el-table-column>

          <el-table-column label="数量" width="180" align="center">
            <template #default="{ row }">
              <el-input-number
                :model-value="row.quantity"
                :min="1"
                :max="Math.min(row.stock, 1000)"
                :disabled="updatingId === row.id"
                size="small"
                @change="(value) => handleQuantityChange(row, value)"
              />
            </template>
          </el-table-column>

          <el-table-column label="小计" width="130" align="center">
            <template #default="{ row }">
              <span class="subtotal">
                ￥{{ money(row.subtotal) }}
              </span>
            </template>
          </el-table-column>

          <el-table-column label="操作" width="100" align="center">
            <template #default="{ row }">
              <el-button
                type="danger"
                link
                @click="handleDelete(row)"
              >
                删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <el-empty
          v-else
          description="购物车还是空的，快去挑选商品吧"
        >
          <el-button type="primary" @click="$router.push('/')">
            去逛逛
          </el-button>
        </el-empty>
      </el-card>

      <div v-if="cartList.length > 0" class="cart-footer">
        <div class="total-info">
          <span>共 {{ totalQuantity }} 件商品</span>
          <span>
            合计：
            <strong>￥{{ money(totalPrice) }}</strong>
          </span>
        </div>

        <el-button
          type="primary"
          size="large"
          @click="openCheckout"
        >
          去结算
        </el-button>
      </div>
    </main>

    <!-- 订单结算弹窗 -->
    <el-dialog
      v-model="checkoutVisible"
      title="确认订单"
      width="500px"
    >
      <el-form label-width="110px">
        <el-form-item label="见面地点">
          <el-input
            v-model="checkoutForm.meetingPlace"
            placeholder="请输入线下见面地点"
            maxlength="200"
          />
        </el-form-item>

        <el-form-item label="见面时间">
          <el-date-picker
            v-model="checkoutForm.meetingTime"
            type="datetime"
            placeholder="请选择见面时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DDTHH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>

        <!-- 钱包积分信息 -->
        <el-divider content-position="left">
          钱包与积分
        </el-divider>

        <el-form-item label="当前积分">
          <span v-loading="walletLoading">
            {{ walletInfo.points }} 积分
          </span>
        </el-form-item>

        <el-form-item label="可用积分">
          <span class="wallet-points">
            {{ availablePoints }} 积分
          </span>
        </el-form-item>

        <el-form-item label="钱包余额">
          <span class="wallet-balance">
            ￥{{ money(walletInfo.balance) }}
          </span>
        </el-form-item>

        <el-form-item label="积分规则">
          <span class="form-tip">
            {{ walletInfo.pointsRule }}
          </span>
        </el-form-item>

        <!-- 使用积分 -->
        <el-form-item label="使用积分">
          <el-input-number
            v-model="checkoutForm.pointsToUse"
            :min="0"
            :step="100"
            :max="maxPointsToUse"
            :disabled="walletLoading || maxPointsToUse === 0"
          />

          <div class="form-tip">
            最多可使用 {{ maxPointsToUse }} 积分，
            抵扣 ￥{{ money(maxPointsToUse / 100) }}
          </div>
        </el-form-item>

        <el-divider content-position="left">
          订单金额
        </el-divider>

        <el-form-item label="商品总额">
          <span class="subtotal">
            ￥{{ money(totalPrice) }}
          </span>
        </el-form-item>

        <el-form-item label="积分抵扣">
          <span class="discount-price">
            -￥{{ money(discountAmount) }}
          </span>
        </el-form-item>

        <el-form-item label="实际应付">
          <span class="payable-price">
            ￥{{ money(payableAmount) }}
          </span>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="checkoutVisible = false">
          取消
        </el-button>

        <el-button
          type="primary"
          :loading="submittingOrder"
          :disabled="walletLoading"
          @click="submitOrder"
        >
          确认创建订单
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Goods } from '@element-plus/icons-vue'

import {
  getCart,
  updateCartQuantity,
  deleteCartItem,
  clearCart
} from '../../api/cart'

import { createOrder } from '../../api/order'
import { getWallet } from '../../api/wallet'

const router = useRouter()

const cartList = ref([])
const updatingId = ref(null)

// 结算弹窗状态
const checkoutVisible = ref(false)
const submittingOrder = ref(false)

// 钱包信息
const walletInfo = ref({
  points: 0,
  balance: 0,
  redeemableAmount: 0,
  pointsRule: '100积分抵扣1元'
})

const walletLoading = ref(false)

// 结算表单
const checkoutForm = ref({
  meetingPlace: '',
  meetingTime: '',
  pointsToUse: 0
})

// 兼容后端直接返回数组或包装后的数组
function extractList(res) {
  if (Array.isArray(res)) return res
  if (Array.isArray(res?.data)) return res.data
  if (Array.isArray(res?.records)) return res.records
  if (Array.isArray(res?.list)) return res.list
  return []
}

// 查询购物车
async function loadCart() {
  try {
    const res = await getCart()
    cartList.value = extractList(res)
  } catch (error) {
    console.error('获取购物车失败：', error)
  }
}

// 查询当前用户钱包
async function loadWallet() {
  walletLoading.value = true

  try {
    const res = await getWallet()

    // 兼容 Axios 响应及后端包装的数据结构
    const data = res?.data?.data ?? res?.data ?? res

    walletInfo.value = {
      points: Number(data?.points ?? 0),
      balance: Number(data?.balance ?? 0),
      redeemableAmount: Number(data?.redeemableAmount ?? 0),
      pointsRule: data?.pointsRule || '100积分抵扣1元'
    }

    // 刷新钱包后，检查当前使用积分是否超过上限
    if (checkoutForm.value.pointsToUse > maxPointsToUse.value) {
      checkoutForm.value.pointsToUse = maxPointsToUse.value
    }
  } catch (error) {
    console.error('获取钱包信息失败：', error)
    ElMessage.error('获取钱包积分失败，请稍后重试')
    throw error
  } finally {
    walletLoading.value = false
  }
}

// 金额格式化
function money(value) {
  return Number(value || 0).toFixed(2)
}

// 商品数量总和
const totalQuantity = computed(() => {
  return cartList.value.reduce(
    (sum, item) => sum + Number(item.quantity || 0),
    0
  )
})

// 购物车总价
const totalPrice = computed(() => {
  return cartList.value.reduce((sum, item) => {
    const subtotal = item.subtotal ??
      Number(item.price || 0) * Number(item.quantity || 0)

    return sum + Number(subtotal || 0)
  }, 0)
})

// 当前积分余额中，可以按100的整数倍使用的积分
const availablePoints = computed(() => {
  return Math.floor(walletInfo.value.points / 100) * 100
})

// 本次订单最多允许使用的积分
const maxPointsToUse = computed(() => {
  const pointsLimit = availablePoints.value

  // 每100积分抵扣1元，不能超过商品总额
  const amountLimit =
    Math.floor((totalPrice.value + 0.0000001) * 100) * 100

  return Math.max(
    0,
    Math.min(pointsLimit, amountLimit)
  )
})

// 积分抵扣金额
const discountAmount = computed(() => {
  return Number(checkoutForm.value.pointsToUse || 0) / 100
})

// 抵扣后的应付金额
const payableAmount = computed(() => {
  return Math.max(
    0,
    totalPrice.value - discountAmount.value
  )
})

// 打开结算弹窗前刷新钱包积分
async function openCheckout() {
  checkoutForm.value.pointsToUse = 0
  checkoutVisible.value = true

  try {
    await loadWallet()
  } catch (error) {
    checkoutVisible.value = false
  }
}

// 修改商品数量
async function handleQuantityChange(row, value) {
  if (value === null || value === undefined) return

  const quantity = Number(value)

  if (
    !Number.isInteger(quantity) ||
    quantity < 1 ||
    quantity > Math.min(Number(row.stock), 1000)
  ) {
    ElMessage.warning('购买数量不能超过商品库存')
    return
  }

  if (quantity === Number(row.quantity)) return

  updatingId.value = row.id

  try {
    await updateCartQuantity(row.id, quantity)
    ElMessage.success('商品数量已更新')
    await loadCart()
  } catch (error) {
    await loadCart()
  } finally {
    updatingId.value = null
  }
}

// 删除购物车商品
async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定要删除“${row.productName}”吗？`,
      '删除商品',
      {
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    await deleteCartItem(row.id)
    ElMessage.success('删除成功')
    await loadCart()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除购物车商品失败：', error)
    }
  }
}

// 清空购物车
async function handleClear() {
  try {
    await ElMessageBox.confirm(
      '确定要清空购物车中的所有商品吗？',
      '清空购物车',
      {
        confirmButtonText: '确定清空',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    await clearCart()
    ElMessage.success('购物车已清空')
    cartList.value = []
  } catch (error) {
    if (error !== 'cancel') {
      console.error('清空购物车失败：', error)
    }
  }
}

// 查看商品详情
function goDetail(productId) {
  router.push(`/product/${productId}`)
}

// 提交订单
async function submitOrder() {
  if (cartList.value.length === 0) {
    ElMessage.warning('购物车为空，无法创建订单')
    return
  }

  // 检查见面地点
  const meetingPlace = checkoutForm.value.meetingPlace.trim()

  if (!meetingPlace) {
    ElMessage.warning('请输入线下见面地点')
    return
  }

  if (meetingPlace.length > 200) {
    ElMessage.warning('见面地点不能超过200个字符')
    return
  }

  // 检查见面时间
  if (!checkoutForm.value.meetingTime) {
    ElMessage.warning('请选择线下见面时间')
    return
  }

  const meetingDate = new Date(
    checkoutForm.value.meetingTime
  )

  if (
    Number.isNaN(meetingDate.getTime()) ||
    meetingDate.getTime() <= Date.now()
  ) {
    ElMessage.warning('见面时间必须晚于当前时间')
    return
  }

  // 检查积分
  const pointsToUse = Number(
    checkoutForm.value.pointsToUse
  )

  if (
    !Number.isInteger(pointsToUse) ||
    pointsToUse < 0 ||
    pointsToUse % 100 !== 0
  ) {
    ElMessage.warning('使用积分必须是100的整数倍')
    return
  }

  if (pointsToUse > walletInfo.value.points) {
    ElMessage.warning('钱包积分不足')
    return
  }

  if (pointsToUse > maxPointsToUse.value) {
    ElMessage.warning('使用积分不能超过本次订单允许抵扣的上限')
    return
  }

  submittingOrder.value = true

  try {
    const res = await createOrder({
      meetingPlace,
      meetingTime: checkoutForm.value.meetingTime,
      pointsToUse
    })

    const createdOrders = Array.isArray(res)
      ? res
      : Array.isArray(res?.data)
        ? res.data
        : []

    ElMessage.success(
      `订单创建成功，共生成 ${createdOrders.length} 个订单`
    )

    checkoutVisible.value = false

    checkoutForm.value = {
      meetingPlace: '',
      meetingTime: '',
      pointsToUse: 0
    }

    await loadCart()
    router.push('/orders')
  } catch (error) {
    console.error('创建订单失败：', error)
  } finally {
    submittingOrder.value = false
  }
}

onMounted(() => {
  loadCart()
})
</script>

<style scoped>
.cart-page {
  min-height: 100vh;
  background: #f5f7fa;
}

.page-header {
  background: #ffffff;
  border-bottom: 1px solid #ebeef5;
}

.header-inner {
  max-width: 1200px;
  height: 65px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.header-inner h2 {
  color: #409eff;
  cursor: pointer;
  font-size: 21px;
}

.cart-container {
  max-width: 1200px;
  margin: 30px auto;
}

.title-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.title-row h2 {
  color: #303133;
}

.cart-card {
  min-height: 250px;
  border-radius: 8px;
}

.product-info {
  display: flex;
  align-items: center;
  gap: 14px;
}

.product-placeholder {
  width: 65px;
  height: 65px;
  background: #f0f2f5;
  color: #909399;
  border-radius: 6px;
  display: flex;
  justify-content: center;
  align-items: center;
  flex-shrink: 0;
}

.product-name {
  font-weight: 600;
  color: #303133;
  cursor: pointer;
}

.product-name:hover {
  color: #409eff;
}

.product-category {
  margin-top: 8px;
  color: #909399;
  font-size: 13px;
}

.price {
  color: #606266;
}

.subtotal {
  color: #f56c6c;
  font-weight: bold;
}

.wallet-points {
  color: #409eff;
  font-weight: bold;
}

.wallet-balance {
  color: #67c23a;
  font-weight: bold;
}

.form-tip {
  width: 100%;
  margin-top: 5px;
  color: #909399;
  font-size: 12px;
  line-height: 1.6;
}

.discount-price {
  color: #67c23a;
  font-weight: bold;
}

.payable-price {
  color: #f56c6c;
  font-size: 22px;
  font-weight: bold;
}

.cart-footer {
  margin-top: 20px;
  padding: 20px 25px;
  background: #ffffff;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.total-info {
  display: flex;
  align-items: center;
  gap: 30px;
  color: #606266;
}

.total-info strong {
  color: #f56c6c;
  font-size: 24px;
}

@media (max-width: 768px) {
  .header-inner,
  .cart-container {
    margin-left: 12px;
    margin-right: 12px;
  }

  .cart-footer {
    gap: 12px;
    flex-wrap: wrap;
  }

  .total-info {
    gap: 12px;
    flex-wrap: wrap;
  }
}
</style>
