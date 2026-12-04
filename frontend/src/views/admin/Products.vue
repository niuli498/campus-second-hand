
<template>
  <div class="products-page">
    <div class="page-header">
      <div>
        <h2>商品管理</h2>
        <p>管理平台全部商品，查看审核状态并处理商品下架</p>
      </div>
      <el-button
        type="primary"
        :icon="Refresh"
        @click="loadProducts"
        :loading="loading"
      >
        刷新列表
      </el-button>
    </div>

    <!-- 商品数量统计 -->
    <el-row :gutter="15" class="statistics">
      <el-col :xs="12" :sm="6">
        <el-card shadow="hover">
          <div class="stat-title">全部商品</div>
          <div class="stat-number">{{ products.length }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card shadow="hover">
          <div class="stat-title">待审核</div>
          <div class="stat-number warning">{{ pendingCount }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card shadow="hover">
          <div class="stat-title">审核通过</div>
          <div class="stat-number success">{{ approvedCount }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card shadow="hover">
          <div class="stat-title">审核拒绝</div>
          <div class="stat-number danger">{{ rejectedCount }}</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 筛选区域 -->
    <div class="toolbar">
      <el-input
        v-model="keyword"
        placeholder="搜索商品名称或商品分类"
        clearable
        class="search-input"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>

      <el-select
        v-model="statusFilter"
        placeholder="选择审核状态"
        class="status-select"
      >
        <el-option label="全部商品" value="ALL" />
        <el-option label="待审核" value="PENDING" />
        <el-option label="审核通过" value="APPROVED" />
        <el-option label="审核拒绝" value="REJECTED" />
      </el-select>

      <el-select
        v-model="productStatusFilter"
        placeholder="选择商品状态"
        class="status-select"
      >
        <el-option label="全部状态" value="ALL" />
        <el-option label="在售" value="ON_SALE" />
        <el-option label="已下架" value="OFF_SALE" />
        <el-option label="已售罄" value="SOLD" />
      </el-select>
    </div>

    <!-- 商品列表 -->
    <el-table
      :data="filteredProducts"
      v-loading="loading"
      border
      stripe
      style="width: 100%"
      empty-text="暂无符合条件的商品"
    >
      <el-table-column prop="id" label="商品ID" width="85" align="center" />

      <el-table-column label="商品图片" width="110" align="center">
        <template #default="{ row }">
          <el-image
            v-if="getFirstImage(row)"
            :src="getFirstImage(row)"
            :preview-src-list="getImageList(row)"
            preview-teleported
            fit="cover"
            class="product-image"
          />
          <span v-else class="no-image">暂无图片</span>
        </template>
      </el-table-column>

      <el-table-column
        prop="productName"
        label="商品名称"
        min-width="150"
        show-overflow-tooltip
      />

      <el-table-column prop="category" label="分类" width="110" />

      <el-table-column label="价格" width="100" align="center">
        <template #default="{ row }">
          <span class="price">¥{{ row.price }}</span>
        </template>
      </el-table-column>

      <el-table-column prop="stock" label="库存" width="75" align="center" />
      <el-table-column prop="sellerId" label="商家ID" width="95" align="center" />
      <el-table-column prop="conditionLevel" label="商品成色" width="100" align="center" />

      <el-table-column label="审核状态" width="110" align="center">
        <template #default="{ row }">
          <el-tag :type="getAuditTagType(row.auditStatus)">
            {{ getAuditLabel(row.auditStatus) }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column label="商品状态" width="110" align="center">
        <template #default="{ row }">
          <el-tag :type="getProductStatusTagType(row.productStatus)">
            {{ getProductStatusLabel(row.productStatus) }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column
        label="操作"
        width="270"
        fixed="right"
        align="center"
      >
        <template #default="{ row }">
          <el-button type="primary" link @click="showDetail(row)">
            查看
          </el-button>

          <template v-if="row.auditStatus === 'PENDING'">
            <el-button
              type="success"
              link
              @click="approveProduct(row)"
            >
              通过
            </el-button>
            <el-button
              type="danger"
              link
              @click="rejectProduct(row)"
            >
              拒绝
            </el-button>
          </template>

          <el-button
            v-if="row.auditStatus === 'APPROVED' && row.productStatus === 'ON_SALE'"
            type="danger"
            link
            :loading="takingOffId === row.id"
            @click="adminTakeOffSale(row)"
          >
            下架商品
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 商品详情 -->
    <el-dialog
      v-model="detailVisible"
      title="商品详情"
      width="680px"
      destroy-on-close
    >
      <div v-if="currentProduct" class="detail-content">
        <div
          class="detail-images"
          v-if="getImageList(currentProduct).length"
        >
          <el-image
            v-for="(url, index) in getImageList(currentProduct)"
            :key="index"
            :src="url"
            :preview-src-list="getImageList(currentProduct)"
            :initial-index="index"
            preview-teleported
            fit="cover"
            class="detail-image"
          />
        </div>

        <el-empty v-else description="暂无商品图片" />

        <el-descriptions :column="2" border>
          <el-descriptions-item label="商品ID">
            {{ currentProduct.id }}
          </el-descriptions-item>
          <el-descriptions-item label="商家ID">
            {{ currentProduct.sellerId }}
          </el-descriptions-item>
          <el-descriptions-item label="商品名称">
            {{ currentProduct.productName }}
          </el-descriptions-item>
          <el-descriptions-item label="商品分类">
            {{ currentProduct.category }}
          </el-descriptions-item>
          <el-descriptions-item label="商品价格">
            <span class="price">¥{{ currentProduct.price }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="原价">
            ¥{{ currentProduct.originalPrice }}
          </el-descriptions-item>
          <el-descriptions-item label="库存">
            {{ currentProduct.stock }}
          </el-descriptions-item>
          <el-descriptions-item label="商品成色">
            {{ currentProduct.conditionLevel }}
          </el-descriptions-item>
          <el-descriptions-item label="是否可议价">
            {{ currentProduct.bargaining === 1 ? '支持议价' : '不支持议价' }}
          </el-descriptions-item>
          <el-descriptions-item label="审核状态">
            <el-tag :type="getAuditTagType(currentProduct.auditStatus)">
              {{ getAuditLabel(currentProduct.auditStatus) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="商品状态">
            <el-tag :type="getProductStatusTagType(currentProduct.productStatus)">
              {{ getProductStatusLabel(currentProduct.productStatus) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="商品描述" :span="2">
            {{ currentProduct.description || '暂无描述' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <template #footer>
        <el-button @click="detailVisible = false">
          关闭
        </el-button>

        <template v-if="currentProduct?.auditStatus === 'PENDING'">
          <el-button
            type="success"
            @click="approveProduct(currentProduct)"
          >
            审核通过
          </el-button>
          <el-button
            type="danger"
            @click="rejectProduct(currentProduct)"
          >
            审核拒绝
          </el-button>
        </template>

        <el-button
          v-if="currentProduct?.auditStatus === 'APPROVED' && currentProduct?.productStatus === 'ON_SALE'"
          type="danger"
          :loading="takingOffId === currentProduct?.id"
          @click="adminTakeOffSale(currentProduct)"
        >
          下架商品
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh } from '@element-plus/icons-vue'
import request from '../../api/request'

const loading = ref(false)
const takingOffId = ref(null)

const products = ref([])
const keyword = ref('')
const statusFilter = ref('ALL')
const productStatusFilter = ref('ALL')

const detailVisible = ref(false)
const currentProduct = ref(null)

const pendingCount = computed(() =>
  products.value.filter(item => item.auditStatus === 'PENDING').length
)

const approvedCount = computed(() =>
  products.value.filter(item => item.auditStatus === 'APPROVED').length
)

const rejectedCount = computed(() =>
  products.value.filter(item => item.auditStatus === 'REJECTED').length
)

// 获取全部商品
const loadProducts = async () => {
  loading.value = true

  try {
    const res = await request.get('/product/admin/all')
    let data = res?.data ?? res

    if (data?.data) {
      data = data.data
    }

    products.value = Array.isArray(data)
      ? data
      : Array.isArray(data?.records)
        ? data.records
        : Array.isArray(data?.list)
          ? data.list
          : []
  } catch (error) {
    console.error('加载全部商品失败：', error)
    ElMessage.error(
      error.response?.data?.message || '加载全部商品失败'
    )
  } finally {
    loading.value = false
  }
}

// 搜索和筛选
const filteredProducts = computed(() => {
  let result = products.value

  if (statusFilter.value !== 'ALL') {
    result = result.filter(
      item => item.auditStatus === statusFilter.value
    )
  }

  if (productStatusFilter.value !== 'ALL') {
    result = result.filter(
      item => item.productStatus === productStatusFilter.value
    )
  }

  const text = keyword.value.trim().toLowerCase()

  if (text) {
    result = result.filter(item =>
      String(item.productName || '').toLowerCase().includes(text) ||
      String(item.category || '').toLowerCase().includes(text)
    )
  }

  return result
})

const getAuditLabel = (status) => {
  const labels = {
    PENDING: '待审核',
    APPROVED: '审核通过',
    REJECTED: '审核拒绝'
  }
  return labels[status] || status || '未知'
}

const getAuditTagType = (status) => {
  const types = {
    PENDING: 'warning',
    APPROVED: 'success',
    REJECTED: 'danger'
  }
  return types[status] || 'info'
}

const getProductStatusLabel = (status) => {
  const labels = {
    PENDING: '待审核',
    ON_SALE: '在售',
    OFF_SALE: '已下架',
    SOLD: '已售罄'
  }
  return labels[status] || status || '未知'
}

const getProductStatusTagType = (status) => {
  const types = {
    PENDING: 'warning',
    ON_SALE: 'success',
    OFF_SALE: 'info',
    SOLD: 'danger'
  }
  return types[status] || 'info'
}

// 获取商品图片
const getImageList = (product) => {
  if (!product) return []

  let images = product.images || []

  if (typeof images === 'string') {
    try {
      images = JSON.parse(images)
    } catch {
      images = images ? [images] : []
    }
  }

  if (!Array.isArray(images)) return []

  return images
    .filter(item => typeof item === 'string' && item.trim())
    .map(item => getImageUrl(item))
}

const getImageUrl = (url) => {
  if (!url) return ''

  if (
    url.startsWith('http://') ||
    url.startsWith('https://') ||
    url.startsWith('data:')
  ) {
    return url
  }

  return url.startsWith('/') ? url : `/${url}`
}

const getFirstImage = (product) => {
  return getImageList(product)[0] || ''
}

const showDetail = (row) => {
  currentProduct.value = row
  detailVisible.value = true
}

// 审核通过
const approveProduct = async (row) => {
  if (!row?.id || row.auditStatus !== 'PENDING') return

  try {
    await ElMessageBox.confirm(
      `确定通过商品“${row.productName}”的审核吗？`,
      '审核确认',
      {
        confirmButtonText: '确认通过',
        cancelButtonText: '取消',
        type: 'success'
      }
    )

    await request.put(`/product/admin/approve/${row.id}`)

    ElMessage.success('商品审核通过')
    detailVisible.value = false
    await loadProducts()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return

    console.error('审核商品失败：', error)
    ElMessage.error(
      error.response?.data?.message || '审核失败'
    )
  }
}

// 审核拒绝
const rejectProduct = async (row) => {
  if (!row?.id || row.auditStatus !== 'PENDING') return

  try {
    await ElMessageBox.confirm(
      `确定拒绝商品“${row.productName}”的审核吗？`,
      '审核确认',
      {
        confirmButtonText: '确认拒绝',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    await request.put(`/product/admin/reject/${row.id}`)

    ElMessage.success('已拒绝该商品')
    detailVisible.value = false
    await loadProducts()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return

    console.error('拒绝商品失败：', error)
    ElMessage.error(
      error.response?.data?.message || '审核拒绝失败'
    )
  }
}

// 管理员下架商品
const adminTakeOffSale = async (row) => {
  if (!row?.id) return

  if (
    row.auditStatus !== 'APPROVED' ||
    row.productStatus !== 'ON_SALE'
  ) {
    ElMessage.warning('该商品当前不能下架')
    return
  }

  try {
    await ElMessageBox.confirm(
      `确定要下架商品“${row.productName}”吗？下架后该商品将不再出现在商城在售列表中。`,
      '管理员下架确认',
      {
        confirmButtonText: '确认下架',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    takingOffId.value = row.id

    await request.put(`/product/admin/off-sale/${row.id}`)

    ElMessage.success('商品已成功下架')
    detailVisible.value = false
    await loadProducts()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return

    console.error('管理员下架商品失败：', error)
    ElMessage.error(
      error.response?.data?.message || '商品下架失败'
    )
  } finally {
    takingOffId.value = null
  }
}

onMounted(() => {
  loadProducts()
})
</script>

<style scoped>
.products-page {
  padding: 24px;
  background: #fff;
  border-radius: 10px;
  min-height: 600px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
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

.statistics {
  margin-bottom: 22px;
}

.stat-title {
  color: #909399;
  font-size: 14px;
}

.stat-number {
  font-size: 28px;
  font-weight: bold;
  color: #303133;
  margin-top: 12px;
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

.toolbar {
  display: flex;
  align-items: center;
  gap: 15px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.search-input {
  width: 280px;
}

.status-select {
  width: 150px;
}

.product-image {
  width: 65px;
  height: 65px;
  border-radius: 6px;
}

.no-image {
  color: #c0c4cc;
  font-size: 12px;
}

.price {
  color: #f56c6c;
  font-weight: bold;
}

.detail-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.detail-images {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.detail-image {
  width: 110px;
  height: 110px;
  border-radius: 8px;
  border: 1px solid #eee;
}

@media (max-width: 768px) {
  .products-page {
    padding: 12px;
  }

  .page-header {
    align-items: flex-start;
    gap: 12px;
  }

  .toolbar {
    flex-wrap: wrap;
  }

  .search-input {
    width: 100%;
  }
}
</style>
