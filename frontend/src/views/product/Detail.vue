
<template>
  <div class="detail-page">
    <header class="page-header">
      <div class="header-inner">
        <h2 @click="router.push('/')">校园二手交易平台</h2>
        <div class="header-actions">
          <el-button @click="router.push('/')">返回首页</el-button>
          <el-button @click="router.push('/cart')">购物车</el-button>
        </div>
      </div>
    </header>

    <main class="detail-container">
      <el-skeleton v-if="loading" :rows="8" animated />

      <el-empty
        v-else-if="!product"
        description="商品信息不存在或已下架"
      >
        <el-button type="primary" @click="router.push('/')">
          返回首页
        </el-button>
      </el-empty>

      <template v-else>
        <div class="breadcrumb">
          <span @click="router.push('/')">首页</span>
          <el-icon><ArrowRight /></el-icon>
          <span>商品详情</span>
        </div>

        <el-card shadow="never" class="detail-card">
          <div class="product-layout">
            <!-- 商品图片 -->
            <div class="image-section">
              <div class="main-image">
                <el-image
                  v-if="imageList.length > 0"
                  :src="imageList[activeImageIndex]"
                  :preview-src-list="imageList"
                  :initial-index="activeImageIndex"
                  fit="contain"
                  preview-teleported
                />
                <div v-else class="image-placeholder">
                  <el-icon :size="70"><Goods /></el-icon>
                  <span>暂无商品图片</span>
                </div>
              </div>

              <div v-if="imageList.length > 1" class="thumbnail-list">
                <div
                  v-for="(image, index) in imageList"
                  :key="index"
                  class="thumbnail"
                  :class="{ active: activeImageIndex === index }"
                  @click="activeImageIndex = index"
                >
                  <el-image :src="image" fit="cover" />
                </div>
              </div>
            </div>

            <!-- 商品信息 -->
            <div class="product-section">
              <h1 class="product-title">
                {{ product.productName }}
              </h1>

              <div class="product-category">
                {{ product.category || '未分类' }}
              </div>

              <!-- 商品评分 -->
              <div class="product-rating">
                <el-rate
                  :model-value="reviewSummary.averageRating"
                  disabled
                  allow-half
                />
                <span class="rating-number">
                  {{ reviewSummary.averageRating.toFixed(1) }} 分
                </span>
                <span class="rating-count">
                  {{ reviewSummary.totalReviews }} 条评价
                </span>
              </div>

              <div class="price-panel">
                <span class="price-label">出售价格</span>
                <span class="product-price">
                  ￥{{ money(product.price) }}
                </span>
                <span
                  v-if="product.originalPrice"
                  class="original-price"
                >
                  原价：￥{{ money(product.originalPrice) }}
                </span>
              </div>

              <div class="product-attributes">
                <div class="attribute-item">
                  <span class="attribute-label">商品库存</span>
                  <span>{{ product.stock ?? 0 }} 件</span>
                </div>

                <div class="attribute-item">
                  <span class="attribute-label">已售数量</span>
                  <span>{{ product.salesVolume ?? 0 }} 件</span>
                </div>

                <div class="attribute-item">
                  <span class="attribute-label">新旧程度</span>
                  <span>{{ product.conditionLevel || '未填写' }}</span>
                </div>

                <div class="attribute-item">
                  <span class="attribute-label">是否议价</span>
                  <span>
                    {{ product.bargaining ? '支持议价' : '不支持议价' }}
                  </span>
                </div>

                <div class="attribute-item">
                  <span class="attribute-label">卖家</span>
                  <span>{{ product.sellerName || '未知卖家' }}</span>
                </div>

                <div class="attribute-item">
                  <span class="attribute-label">所在城市</span>
                  <span>{{ product.sellerCity || '未填写' }}</span>
                </div>

                <div
                  v-if="product.merchantLevel"
                  class="attribute-item"
                >
                  <span class="attribute-label">商家等级</span>
                  <span>等级 {{ product.merchantLevel }}</span>
                </div>
              </div>

              <el-divider />

              <div class="quantity-row">
                <span class="quantity-label">购买数量</span>
                <el-input-number
                  v-model="quantity"
                  :min="1"
                  :max="Math.max(1, Math.min(Number(product.stock || 0), 1000))"
                  :disabled="Number(product.stock || 0) <= 0"
                  controls-position="right"
                />
                <span class="stock-tip">
                  剩余 {{ product.stock ?? 0 }} 件
                </span>
              </div>

              <div class="action-buttons">
                <el-button
                  type="primary"
                  size="large"
                  :disabled="Number(product.stock || 0) <= 0 || addingCart"
                  :loading="addingCart"
                  @click="handleAddToCart"
                >
                  <el-icon><ShoppingCart /></el-icon>
                  加入购物车
                </el-button>

                <el-button
                  type="danger"
                  size="large"
                  :disabled="Number(product.stock || 0) <= 0"
                  @click="handleBuyNow"
                >
                  立即购买
                </el-button>
              </div>

              <div class="purchase-tip">
                <el-icon><InfoFilled /></el-icon>
                购买后请按照订单约定的时间和地点线下交易
              </div>
            </div>
          </div>

          <el-divider />

          <!-- 商品描述 -->
          <section class="description-section">
            <h3>商品描述</h3>
            <div class="description-content">
              {{ product.description || '卖家暂未填写商品描述' }}
            </div>
          </section>

          <el-divider />

          <!-- 商品评价 -->
          <section class="reviews-section">
            <div class="section-title">
              <h3>商品评价</h3>
              <el-button
                text
                type="primary"
                :loading="reviewLoading"
                @click="loadProductReviews"
              >
                <el-icon><Refresh /></el-icon>
                刷新评价
              </el-button>
            </div>

            <!-- 评价统计 -->
            <div class="review-summary" v-loading="reviewLoading">
              <div class="summary-score">
                <div class="average-score">
                  {{ reviewSummary.averageRating.toFixed(1) }}
                </div>
                <el-rate
                  :model-value="reviewSummary.averageRating"
                  disabled
                  allow-half
                />
                <span class="summary-caption">综合评分</span>
              </div>

              <div class="summary-divider"></div>

              <div class="summary-stat">
                <span class="stat-number">
                  {{ reviewSummary.totalReviews }}
                </span>
                <span class="stat-label">评价总数</span>
              </div>

              <div class="summary-stat">
                <span class="stat-number positive">
                  {{ reviewSummary.positiveRate }}%
                </span>
                <span class="stat-label">好评率</span>
              </div>
            </div>

            <!-- 评价列表 -->
            <div v-loading="reviewLoading" class="review-list">
              <el-empty
                v-if="!reviewLoading && reviewList.length === 0"
                description="该商品暂时还没有评价"
                :image-size="90"
              />

              <div
                v-for="(review, index) in reviewList"
                :key="review.id || index"
                class="review-item"
              >
                <div class="review-header">
                  <div class="review-user">
                    <el-avatar :size="38">
                      {{ review.userName?.charAt(0) || '匿' }}
                    </el-avatar>

                    <div class="review-user-info">
                      <span class="review-user-name">
                        {{ review.userName }}
                      </span>
                      <el-rate
                        :model-value="review.rating"
                        disabled
                      />
                    </div>
                  </div>

                  <span class="review-time">
                    {{ formatReviewTime(review.createTime) }}
                  </span>
                </div>

                <div class="review-content">
                  {{ review.content || '用户未填写评价内容' }}
                </div>
              </div>
            </div>
          </section>
        </el-card>
      </template>
    </main>

    <!-- 立即购买弹窗 -->
    <el-dialog
      v-model="buyDialogVisible"
      title="确认订单"
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form label-width="110px">
        <el-form-item label="购买商品">
          <div class="buy-product">
            <div class="buy-product-image">
              <el-image
                v-if="imageList.length > 0"
                :src="imageList[0]"
                fit="cover"
              />
              <el-icon v-else :size="26"><Goods /></el-icon>
            </div>

            <div class="buy-product-info">
              <div class="buy-product-name">
                {{ product?.productName }}
              </div>
              <div class="buy-product-price">
                ￥{{ money(product?.price) }} × {{ quantity }}
              </div>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="购买数量">
          <span>{{ quantity }} 件</span>
        </el-form-item>

        <el-form-item label="见面地点">
          <el-input
            v-model="buyForm.meetingPlace"
            placeholder="请输入线下见面地点"
            maxlength="200"
          />
        </el-form-item>

        <el-form-item label="见面时间">
          <el-date-picker
            v-model="buyForm.meetingTime"
            type="datetime"
            placeholder="请选择见面时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DDTHH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>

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

        <el-form-item label="使用积分">
          <el-input-number
            v-model="buyForm.pointsToUse"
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
        <el-button @click="buyDialogVisible = false">
          取消
        </el-button>

        <el-button
          type="primary"
          :loading="submittingBuy"
          :disabled="walletLoading"
          @click="submitBuyNow"
        >
          确认创建订单
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  Goods,
  ShoppingCart,
  ArrowRight,
  InfoFilled,
  Refresh
} from '@element-plus/icons-vue'

import {
  getProductDetail,
  getProductReviews
} from '../../api/product'
import { addToCart } from '../../api/cart'
import { buyNow } from '../../api/order'
import { getWallet } from '../../api/wallet'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const addingCart = ref(false)
const submittingBuy = ref(false)

const product = ref(null)
const quantity = ref(1)
const activeImageIndex = ref(0)

// 商品评价
const reviewLoading = ref(false)
const reviewList = ref([])

const reviewSummary = ref({
  totalReviews: 0,
  averageRating: 0,
  positiveRate: 0
})

// 立即购买弹窗
const buyDialogVisible = ref(false)

// 钱包信息
const walletLoading = ref(false)

const walletInfo = ref({
  points: 0,
  balance: 0,
  redeemableAmount: 0,
  pointsRule: '100积分抵扣1元'
})

// 立即购买表单
const buyForm = ref({
  meetingPlace: '',
  meetingTime: '',
  pointsToUse: 0
})

// 兼容后端不同的数据包装格式
function extractData(res) {
  return res?.data?.data ?? res?.data ?? res
}

// 处理商品图片
const imageList = computed(() => {
  const images = product.value?.images

  if (!images) return []

  if (Array.isArray(images)) {
    return images.filter(item => typeof item === 'string' && item.trim())
  }

  if (typeof images === 'string') {
    const value = images.trim()

    if (!value) return []

    try {
      const parsed = JSON.parse(value)

      if (Array.isArray(parsed)) {
        return parsed.filter(item => typeof item === 'string' && item.trim())
      }
    } catch (error) {
      // 非JSON格式时继续按单张图片地址处理
    }

    return value.includes(',')
      ? value.split(',').map(item => item.trim()).filter(Boolean)
      : [value]
  }

  return []
})

// 查询商品详情
async function loadProduct() {
  loading.value = true

  try {
    const res = await getProductDetail(route.params.id)
    const data = extractData(res)

    product.value = data?.product ?? data

    if (!product.value || !product.value.id) {
      product.value = null
      return
    }

    quantity.value = 1
    activeImageIndex.value = 0

    // 商品详情加载成功后，同时查询评价
    await loadProductReviews()
  } catch (error) {
    console.error('获取商品详情失败：', error)
    product.value = null
  } finally {
    loading.value = false
  }
}

// 查询商品评价
async function loadProductReviews() {
  if (!product.value?.id) return

  reviewLoading.value = true

  try {
    const res = await getProductReviews(product.value.id)
    const data = extractData(res)

    // 兼容后端返回数组或对象的情况
    const list = Array.isArray(data)
      ? data
      : (
          data?.reviews ||
          data?.records ||
          data?.list ||
          data?.reviewList ||
          []
        )

    reviewList.value = Array.isArray(list)
      ? list.map(item => ({
          id: item.id,
          userName:
            item.userName ||
            item.nickname ||
            item.username ||
            item.reviewerName ||
            '匿名用户',
          rating: Math.max(
            0,
            Math.min(
              5,
              Number(
                item.rating ??
                item.score ??
                item.star ??
                item.reviewScore ??
                0
              )
            )
          ),
          content:
            item.content ||
            item.reviewContent ||
            item.comment ||
            item.evaluateContent ||
            '',
          createTime:
            item.createTime ||
            item.reviewTime ||
            item.createdAt ||
            ''
        }))
      : []

    const total = Number(
      data?.totalReviews ??
      data?.total ??
      data?.totalCount ??
      reviewList.value.length
    )

    const average = Number(
      data?.averageRating ??
      data?.averageScore ??
      data?.avgRating ??
      data?.avgScore ??
      0
    )

    let positive = Number(
      data?.positiveRate ??
      data?.goodRate ??
      data?.positivePercentage ??
      0
    )

    // 兼容后端好评率返回 0.95 或 95 两种格式
    if (positive > 0 && positive <= 1) {
      positive = positive * 100
    }

    // 如果后端没有提供统计数据，则根据评价列表计算
    const calculatedAverage = reviewList.value.length
      ? reviewList.value.reduce(
          (sum, item) => sum + item.rating,
          0
        ) / reviewList.value.length
      : 0

    const calculatedPositive = reviewList.value.length
      ? reviewList.value.filter(item => item.rating >= 4).length /
        reviewList.value.length * 100
      : 0

    reviewSummary.value = {
      totalReviews: Math.max(0, total),
      averageRating: Math.max(
        0,
        Math.min(5, average || calculatedAverage)
      ),
      positiveRate: Math.round(
        Math.max(0, Math.min(100, positive || calculatedPositive))
      )
    }
  } catch (error) {
    console.error('获取商品评价失败：', error)

    reviewList.value = []
    reviewSummary.value = {
      totalReviews: 0,
      averageRating: 0,
      positiveRate: 0
    }
  } finally {
    reviewLoading.value = false
  }
}

// 格式化评价时间
function formatReviewTime(value) {
  if (!value) return '时间未知'

  const date = new Date(value)

  if (Number.isNaN(date.getTime())) {
    return value
  }

  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hour = String(date.getHours()).padStart(2, '0')
  const minute = String(date.getMinutes()).padStart(2, '0')

  return `${year}-${month}-${day} ${hour}:${minute}`
}

// 金额格式化
function money(value) {
  return Number(value || 0).toFixed(2)
}

// 当前商品总金额
const totalPrice = computed(() => {
  return Number(product.value?.price || 0) *
    Number(quantity.value || 0)
})

// 当前积分余额中，可以按100的整数倍使用的积分
const availablePoints = computed(() => {
  return Math.floor(Number(walletInfo.value.points || 0) / 100) * 100
})

// 当前商品订单最多允许使用的积分
const maxPointsToUse = computed(() => {
  const pointsLimit = availablePoints.value
  const amountLimit = Math.floor(totalPrice.value) * 100

  return Math.max(0, Math.min(pointsLimit, amountLimit))
})

// 积分抵扣金额
const discountAmount = computed(() => {
  return Number(buyForm.value.pointsToUse || 0) / 100
})

// 抵扣后的实际应付金额
const payableAmount = computed(() => {
  return Math.max(0, totalPrice.value - discountAmount.value)
})

// 检查登录状态
function checkLogin() {
  const token = localStorage.getItem('token')

  if (!token) {
    ElMessage.warning('请先登录后再购买商品')
    router.push('/login')
    return false
  }

  return true
}

// 加入购物车
async function handleAddToCart() {
  if (!checkLogin()) return

  if (!product.value) {
    ElMessage.warning('商品信息不存在')
    return
  }

  if (Number(product.value.stock || 0) <= 0) {
    ElMessage.warning('该商品库存不足')
    return
  }

  if (
    !Number.isInteger(Number(quantity.value)) ||
    Number(quantity.value) < 1 ||
    Number(quantity.value) > Number(product.value.stock)
  ) {
    ElMessage.warning('购买数量不能超过商品库存')
    return
  }

  addingCart.value = true

  try {
    await addToCart(product.value.id, Number(quantity.value))
    ElMessage.success('商品已加入购物车')
  } catch (error) {
    console.error('加入购物车失败：', error)
  } finally {
    addingCart.value = false
  }
}

// 查询当前用户钱包
async function loadWallet() {
  walletLoading.value = true

  try {
    const res = await getWallet()
    const data = extractData(res)

    walletInfo.value = {
      points: Number(data?.points ?? 0),
      balance: Number(data?.balance ?? 0),
      redeemableAmount: Number(data?.redeemableAmount ?? 0),
      pointsRule: data?.pointsRule || '100积分抵扣1元'
    }

    if (buyForm.value.pointsToUse > maxPointsToUse.value) {
      buyForm.value.pointsToUse = maxPointsToUse.value
    }
  } catch (error) {
    console.error('获取钱包信息失败：', error)
    ElMessage.error('获取钱包积分失败，请稍后重试')
    throw error
  } finally {
    walletLoading.value = false
  }
}

// 打开立即购买弹窗
async function handleBuyNow() {
  if (!checkLogin()) return

  if (!product.value) {
    ElMessage.warning('商品信息不存在')
    return
  }

  if (Number(product.value.stock || 0) <= 0) {
    ElMessage.warning('该商品库存不足')
    return
  }

  if (
    !Number.isInteger(Number(quantity.value)) ||
    Number(quantity.value) < 1 ||
    Number(quantity.value) > Number(product.value.stock)
  ) {
    ElMessage.warning('购买数量不能超过商品库存')
    return
  }

  buyForm.value = {
    meetingPlace: '',
    meetingTime: '',
    pointsToUse: 0
  }

  buyDialogVisible.value = true

  try {
    await loadWallet()
  } catch (error) {
    buyDialogVisible.value = false
  }
}

// 提交立即购买订单
async function submitBuyNow() {
  if (!product.value) {
    ElMessage.warning('商品信息不存在')
    return
  }

  if (!checkLogin()) return

  if (
    !Number.isInteger(Number(quantity.value)) ||
    Number(quantity.value) < 1 ||
    Number(quantity.value) > Number(product.value.stock)
  ) {
    ElMessage.warning('购买数量不能超过商品库存')
    return
  }

  const meetingPlace = buyForm.value.meetingPlace.trim()

  if (!meetingPlace) {
    ElMessage.warning('请输入线下见面地点')
    return
  }

  if (meetingPlace.length > 200) {
    ElMessage.warning('见面地点不能超过200个字符')
    return
  }

  if (!buyForm.value.meetingTime) {
    ElMessage.warning('请选择线下见面时间')
    return
  }

  const meetingDate = new Date(buyForm.value.meetingTime)

  if (
    Number.isNaN(meetingDate.getTime()) ||
    meetingDate.getTime() <= Date.now()
  ) {
    ElMessage.warning('见面时间必须晚于当前时间')
    return
  }

  const pointsToUse = Number(buyForm.value.pointsToUse)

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

  submittingBuy.value = true

  try {
    await buyNow({
      productId: product.value.id,
      quantity: Number(quantity.value),
      meetingPlace,
      meetingTime: buyForm.value.meetingTime,
      pointsToUse
    })

    ElMessage.success('立即购买成功，订单已创建')
    buyDialogVisible.value = false

    router.push('/orders')
  } catch (error) {
    console.error('立即购买失败：', error)
  } finally {
    submittingBuy.value = false
  }
}

onMounted(() => {
  loadProduct()
})
</script>

<style scoped>
.detail-page {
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

.header-actions {
  display: flex;
  gap: 10px;
}

.detail-container {
  max-width: 1200px;
  margin: 25px auto 40px;
}

.breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 18px;
  color: #909399;
  font-size: 14px;
}

.breadcrumb span:first-child {
  cursor: pointer;
}

.breadcrumb span:first-child:hover {
  color: #409eff;
}

.detail-card {
  border-radius: 8px;
}

.product-layout {
  display: grid;
  grid-template-columns: 440px minmax(0, 1fr);
  gap: 45px;
  padding: 10px;
}

.image-section {
  min-width: 0;
}

.main-image {
  width: 100%;
  height: 420px;
  background: #f5f7fa;
  border-radius: 8px;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
}

.main-image :deep(.el-image) {
  width: 100%;
  height: 100%;
}

.main-image :deep(.el-image__inner) {
  max-width: 100%;
  max-height: 100%;
}

.image-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  color: #c0c4cc;
}

.thumbnail-list {
  display: flex;
  gap: 10px;
  margin-top: 14px;
  flex-wrap: wrap;
}

.thumbnail {
  width: 68px;
  height: 68px;
  border: 2px solid transparent;
  border-radius: 5px;
  overflow: hidden;
  cursor: pointer;
}

.thumbnail.active {
  border-color: #409eff;
}

.thumbnail :deep(.el-image) {
  width: 100%;
  height: 100%;
}

.product-section {
  min-width: 0;
  padding: 8px 10px;
}

.product-title {
  margin: 0;
  color: #303133;
  font-size: 25px;
  line-height: 1.5;
  font-weight: 600;
}

.product-category {
  margin-top: 10px;
  color: #909399;
  font-size: 14px;
}

.product-rating {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 14px;
  flex-wrap: wrap;
}

.rating-number {
  color: #e6a23c;
  font-size: 14px;
  font-weight: bold;
}

.rating-count {
  color: #909399;
  font-size: 13px;
}

.price-panel {
  margin-top: 25px;
  padding: 20px;
  background: #fdf6ec;
  border-radius: 6px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}

.price-label {
  color: #606266;
  font-size: 14px;
}

.product-price {
  color: #f56c6c;
  font-size: 30px;
  font-weight: bold;
}

.original-price {
  color: #909399;
  font-size: 13px;
  text-decoration: line-through;
}

.product-attributes {
  margin-top: 25px;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px 20px;
}

.attribute-item {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #606266;
  font-size: 14px;
}

.attribute-label {
  min-width: 70px;
  color: #909399;
}

.quantity-row {
  display: flex;
  align-items: center;
  gap: 15px;
  margin-top: 20px;
}

.quantity-label {
  color: #606266;
  font-size: 14px;
}

.stock-tip {
  color: #909399;
  font-size: 13px;
}

.action-buttons {
  display: flex;
  gap: 15px;
  margin-top: 30px;
}

.action-buttons .el-button {
  min-width: 145px;
}

.purchase-tip {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 22px;
  color: #909399;
  font-size: 13px;
}

.description-section {
  padding: 10px 15px 20px;
}

.description-section h3,
.reviews-section h3 {
  margin: 0;
  padding-left: 12px;
  border-left: 4px solid #409eff;
  color: #303133;
  font-size: 18px;
}

.description-content {
  min-height: 80px;
  margin-top: 18px;
  color: #606266;
  line-height: 1.9;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

/* 商品评价 */
.reviews-section {
  padding: 10px 15px 25px;
}

.section-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.review-summary {
  display: flex;
  align-items: center;
  gap: 35px;
  margin: 22px 0;
  padding: 25px;
  background: #f8f9fb;
  border-radius: 8px;
}

.summary-score {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}

.average-score {
  color: #e6a23c;
  font-size: 36px;
  font-weight: bold;
}

.summary-caption {
  color: #909399;
  font-size: 13px;
}

.summary-divider {
  width: 1px;
  height: 65px;
  background: #dcdfe6;
}

.summary-stat {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}

.stat-number {
  color: #303133;
  font-size: 25px;
  font-weight: bold;
}

.stat-number.positive {
  color: #67c23a;
}

.stat-label {
  color: #909399;
  font-size: 13px;
}

.review-list {
  min-height: 100px;
}

.review-item {
  padding: 20px 5px;
  border-bottom: 1px solid #ebeef5;
}

.review-item:last-child {
  border-bottom: none;
}

.review-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 15px;
}

.review-user {
  display: flex;
  align-items: center;
  gap: 12px;
}

.review-user-info {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.review-user-name {
  color: #303133;
  font-size: 14px;
  font-weight: 600;
}

.review-time {
  color: #a8abb2;
  font-size: 12px;
}

.review-content {
  margin: 15px 0 0 50px;
  color: #606266;
  font-size: 14px;
  line-height: 1.8;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.buy-product {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 12px;
}

.buy-product-image {
  width: 60px;
  height: 60px;
  flex-shrink: 0;
  border-radius: 6px;
  background: #f0f2f5;
  color: #909399;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.buy-product-image :deep(.el-image) {
  width: 100%;
  height: 100%;
}

.buy-product-info {
  min-width: 0;
}

.buy-product-name {
  color: #303133;
  font-weight: 600;
  overflow-wrap: anywhere;
}

.buy-product-price {
  margin-top: 7px;
  color: #f56c6c;
  font-size: 13px;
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

.subtotal {
  color: #f56c6c;
  font-weight: bold;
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

@media (max-width: 768px) {
  .header-inner {
    margin: 0 12px;
  }

  .detail-container {
    margin: 15px 12px 30px;
  }

  .product-layout {
    grid-template-columns: 1fr;
    gap: 20px;
    padding: 0;
  }

  .main-image {
    height: 300px;
  }

  .product-section {
    padding: 5px;
  }

  .product-title {
    font-size: 21px;
  }

  .product-attributes {
    gap: 14px 8px;
  }

  .action-buttons {
    flex-wrap: wrap;
  }

  .action-buttons .el-button {
    flex: 1;
    min-width: 120px;
  }

  .review-summary {
    gap: 15px;
    padding: 15px 8px;
    justify-content: space-around;
  }

  .average-score {
    font-size: 28px;
  }

  .stat-number {
    font-size: 20px;
  }

  .review-header {
    align-items: flex-start;
  }

  .review-time {
    text-align: right;
  }
}
</style>
