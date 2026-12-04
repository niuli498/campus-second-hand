
<template>
  <div class="merchant-products">
    <div class="page-header">
      <div>
        <h2>商品管理</h2>
        <p>管理店铺商品，查看审核、在售、售罄和下架状态</p>
      </div>

      <div class="header-actions">
        <el-button @click="loadProducts" :loading="loading">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
        <el-button type="primary" @click="goPublish">
          <el-icon><Plus /></el-icon>
          发布商品
        </el-button>
      </div>
    </div>

    <div class="statistics">
      <div class="stat-card">
        <div class="stat-icon blue">
          <el-icon><Goods /></el-icon>
        </div>
        <div>
          <div class="stat-label">在售商品</div>
          <div class="stat-number">{{ onSaleProducts.length }}</div>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon purple">
          <el-icon><Clock /></el-icon>
        </div>
        <div>
          <div class="stat-label">待审核商品</div>
          <div class="stat-number">{{ pendingProducts.length }}</div>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon orange">
          <el-icon><Box /></el-icon>
        </div>
        <div>
          <div class="stat-label">已售罄商品</div>
          <div class="stat-number">{{ soldProducts.length }}</div>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon gray">
          <el-icon><Remove /></el-icon>
        </div>
        <div>
          <div class="stat-label">已下架商品</div>
          <div class="stat-number">{{ offSaleProducts.length }}</div>
        </div>
      </div>
    </div>

    <el-card shadow="never" class="product-card">
      <el-tabs v-model="activeTab">

        <!-- 在售商品 -->
        <el-tab-pane label="在售商品" name="onSale">
          <el-table
            :data="onSaleProducts"
            v-loading="loading"
            empty-text="暂无在售商品"
            stripe
          >
            <el-table-column label="商品图片" width="110">
              <template #default="{ row }">
                <el-image
                  v-if="getImage(row)"
                  :src="getImage(row)"
                  class="product-image"
                  fit="cover"
                  :preview-src-list="[getImage(row)]"
                  preview-teleported
                />
                <div v-else class="no-image">暂无图片</div>
              </template>
            </el-table-column>

            <el-table-column prop="productName" label="商品名称" min-width="160" />
            <el-table-column prop="category" label="分类" width="110" />

            <el-table-column label="价格" width="110">
              <template #default="{ row }">
                <span class="price">¥{{ row.price }}</span>
              </template>
            </el-table-column>

            <el-table-column prop="stock" label="库存" width="90" />
            <el-table-column prop="salesVolume" label="销量" width="90" />

            <el-table-column label="状态" width="100">
              <template #default>
                <el-tag type="success">在售</el-tag>
              </template>
            </el-table-column>

            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button type="danger" link @click="handleOffSale(row)">
                  下架
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 待审核商品 -->
        <el-tab-pane name="pending">
          <template #label>
            <span>待审核商品</span>
            <el-badge
              v-if="pendingProducts.length > 0"
              :value="pendingProducts.length"
              class="pending-badge"
            />
          </template>

          <el-table
            :data="pendingProducts"
            v-loading="loading"
            empty-text="暂无待审核商品"
            stripe
          >
            <el-table-column label="商品图片" width="110">
              <template #default="{ row }">
                <el-image
                  v-if="getImage(row)"
                  :src="getImage(row)"
                  class="product-image"
                  fit="cover"
                  :preview-src-list="[getImage(row)]"
                  preview-teleported
                />
                <div v-else class="no-image">暂无图片</div>
              </template>
            </el-table-column>

            <el-table-column prop="productName" label="商品名称" min-width="160" />
            <el-table-column prop="category" label="分类" width="110" />

            <el-table-column label="价格" width="110">
              <template #default="{ row }">
                <span class="price">¥{{ row.price }}</span>
              </template>
            </el-table-column>

            <el-table-column prop="stock" label="库存" width="90" />

            <el-table-column label="审核状态" width="120">
              <template #default>
                <el-tag type="warning">等待管理员审核</el-tag>
              </template>
            </el-table-column>

            <el-table-column label="商品状态" width="110">
              <template #default>
                <el-tag type="info">暂未上架</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 已售罄 -->
        <el-tab-pane label="已售罄" name="sold">
          <el-table
            :data="soldProducts"
            v-loading="loading"
            empty-text="暂无已售罄商品"
            stripe
          >
            <el-table-column label="商品图片" width="110">
              <template #default="{ row }">
                <el-image
                  v-if="getImage(row)"
                  :src="getImage(row)"
                  class="product-image"
                  fit="cover"
                  :preview-src-list="[getImage(row)]"
                  preview-teleported
                />
                <div v-else class="no-image">暂无图片</div>
              </template>
            </el-table-column>

            <el-table-column prop="productName" label="商品名称" min-width="160" />
            <el-table-column prop="category" label="分类" width="110" />

            <el-table-column label="价格" width="110">
              <template #default="{ row }">
                <span class="price">¥{{ row.price }}</span>
              </template>
            </el-table-column>

            <el-table-column prop="salesVolume" label="销量" width="90" />

            <el-table-column label="状态" width="100">
              <template #default>
                <el-tag type="warning">已售罄</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 已下架 -->
        <el-tab-pane label="已下架" name="offSale">
          <el-table
            :data="offSaleProducts"
            v-loading="loading"
            empty-text="暂无已下架商品"
            stripe
          >
            <el-table-column label="商品图片" width="110">
              <template #default="{ row }">
                <el-image
                  v-if="getImage(row)"
                  :src="getImage(row)"
                  class="product-image"
                  fit="cover"
                  :preview-src-list="[getImage(row)]"
                  preview-teleported
                />
                <div v-else class="no-image">暂无图片</div>
              </template>
            </el-table-column>

            <el-table-column prop="productName" label="商品名称" min-width="160" />
            <el-table-column prop="category" label="分类" width="110" />

            <el-table-column label="价格" width="110">
              <template #default="{ row }">
                <span class="price">¥{{ row.price }}</span>
              </template>
            </el-table-column>

            <el-table-column prop="stock" label="库存" width="90" />

            <el-table-column label="状态" width="120">
              <template #default="{ row }">
                <el-tag
                  :type="row.auditStatus === 'REJECTED' ? 'danger' : 'info'"
                >
                  {{ row.auditStatus === 'REJECTED' ? '审核未通过' : '已下架' }}
                </el-tag>
              </template>
            </el-table-column>

            <el-table-column label="操作" width="130" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="row.auditStatus === 'APPROVED'"
                  type="success"
                  link
                  :disabled="!row.stock || row.stock <= 0"
                  @click="handleOnSale(row)"
                >
                  重新上架
                </el-button>
                <span v-else class="muted-text">不可重新上架</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'

import {
  Refresh,
  Plus,
  Goods,
  Box,
  Remove,
  Clock
} from '@element-plus/icons-vue'

import {
  getMyMerchantProducts,
  takeOffProduct,
  putOnProduct
} from '../../api/product'

const router = useRouter()

const loading = ref(false)
const activeTab = ref('onSale')
const allProducts = ref([])

// 兼容不同的接口响应格式
function getResponseList(response) {
  let data = response?.data ?? response

  if (Array.isArray(data)) {
    return data
  }

  if (Array.isArray(data?.records)) {
    return data.records
  }

  if (Array.isArray(data?.list)) {
    return data.list
  }

  if (Array.isArray(data?.data)) {
    return data.data
  }

  return []
}

// 根据审核状态和商品状态分类
const onSaleProducts = computed(() => {
  return allProducts.value.filter(item =>
    item.auditStatus === 'APPROVED' &&
    item.productStatus === 'ON_SALE' &&
    Number(item.stock) > 0
  )
})

const pendingProducts = computed(() => {
  return allProducts.value.filter(item =>
    item.auditStatus === 'PENDING'
  )
})

const soldProducts = computed(() => {
  return allProducts.value.filter(item =>
    item.auditStatus === 'APPROVED' &&
    (
      item.productStatus === 'SOLD' ||
      item.productStatus === 'SOLD_OUT' ||
      Number(item.stock) <= 0
    )
  )
})

const offSaleProducts = computed(() => {
  return allProducts.value.filter(item =>
    item.auditStatus === 'REJECTED' ||
    (
      item.auditStatus === 'APPROVED' &&
      item.productStatus === 'OFF_SALE'
    )
  )
})

// 加载当前商家的全部商品
async function loadProducts() {
  loading.value = true

  try {
    const result = await getMyMerchantProducts()

    allProducts.value = getResponseList(result)

    console.log('商家全部商品：', allProducts.value)
    console.log('待审核商品：', pendingProducts.value)

  } catch (error) {
    console.error('加载商家商品失败：', error)

    ElMessage.error(
      error?.response?.data?.message ||
      error?.message ||
      '商品加载失败，请稍后重试'
    )
  } finally {
    loading.value = false
  }
}

// 获取商品第一张图片
function getImage(row) {
  if (!row.images || !Array.isArray(row.images) || row.images.length === 0) {
    return ''
  }

  return row.images[0]
}

// 下架商品
async function handleOffSale(row) {
  try {
    await ElMessageBox.confirm(
      `确定要下架商品“${row.productName}”吗？`,
      '下架确认',
      {
        confirmButtonText: '确定下架',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    await takeOffProduct(row.id)

    ElMessage.success('商品下架成功')
    await loadProducts()

  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      console.error('商品下架失败：', error)

      ElMessage.error(
        error?.response?.data?.message || '商品下架失败'
      )
    }
  }
}

// 重新上架商品
async function handleOnSale(row) {
  try {
    await ElMessageBox.confirm(
      `确定要重新上架商品“${row.productName}”吗？`,
      '上架确认',
      {
        confirmButtonText: '确定上架',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    await putOnProduct(row.id)

    ElMessage.success('商品重新上架成功')
    await loadProducts()

  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      console.error('商品上架失败：', error)

      ElMessage.error(
        error?.response?.data?.message || '商品上架失败'
      )
    }
  }
}

// 跳转发布商品页面
function goPublish() {
  router.push('/merchant/publish')
}

onMounted(() => {
  const token = localStorage.getItem('token')
  const role = localStorage.getItem('role')

  if (!token || role !== 'MERCHANT') {
    ElMessage.warning('请使用商家账号登录')
    router.replace('/login')
    return
  }

  loadProducts()
})
</script>

<style scoped>
.merchant-products {
  min-height: 100vh;
  padding: 28px;
  background: #f5f7fa;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  gap: 16px;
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

.header-actions {
  display: flex;
  gap: 12px;
}

.statistics {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 18px;
  margin-bottom: 22px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 22px;
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.03);
}

.stat-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 48px;
  height: 48px;
  border-radius: 10px;
  font-size: 24px;
}

.stat-icon.blue {
  color: #409eff;
  background: #ecf5ff;
}

.stat-icon.purple {
  color: #9254de;
  background: #f9f0ff;
}

.stat-icon.orange {
  color: #e6a23c;
  background: #fdf6ec;
}

.stat-icon.gray {
  color: #909399;
  background: #f4f4f5;
}

.stat-label {
  margin-bottom: 7px;
  color: #909399;
  font-size: 14px;
}

.stat-number {
  color: #303133;
  font-size: 25px;
  font-weight: 600;
}

.product-card {
  border-radius: 10px;
}

.product-image {
  width: 68px;
  height: 68px;
  border-radius: 6px;
}

.no-image {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 68px;
  height: 68px;
  color: #999;
  background: #f2f3f5;
  border-radius: 6px;
  font-size: 12px;
}

.price {
  color: #f56c6c;
  font-weight: 600;
}

.pending-badge {
  margin-left: 8px;
}

.muted-text {
  color: #c0c4cc;
  font-size: 12px;
}

@media (max-width: 1000px) {
  .statistics {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .merchant-products {
    padding: 15px;
  }

  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .statistics {
    grid-template-columns: 1fr;
    gap: 12px;
  }

  .header-actions {
    width: 100%;
  }
}
</style>
