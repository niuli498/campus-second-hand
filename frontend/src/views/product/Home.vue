
<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  Search,
  ShoppingCart,
  User,
  Refresh,
  Shop
} from '@element-plus/icons-vue'
import { getOnSaleProducts, searchProducts } from '../../api/product'

const router = useRouter()

const products = ref([])
const keyword = ref('')
const sortType = ref('')
const loading = ref(false)

const isLoggedIn = ref(false)
const isMerchant = ref(false)

// 检查登录状态
function checkLoginStatus() {
  isLoggedIn.value = !!localStorage.getItem('token')
  isMerchant.value =
    isLoggedIn.value &&
    localStorage.getItem('role') === 'MERCHANT'
}

// 点击个人中心
function handleUserCenter() {
  if (isLoggedIn.value) {
    router.push('/user-center')
  } else {
    router.push('/login')
  }
}

// 进入商家工作台
function goMerchant() {
  if (!localStorage.getItem('token')) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }

  if (localStorage.getItem('role') !== 'MERCHANT') {
    ElMessage.error('当前账号没有商家权限')
    return
  }

  router.push('/merchant')
}

// 兼容常见的后端列表返回结构
function extractProducts(response) {
  if (Array.isArray(response)) return response

  const data = response?.data ?? response?.result ?? response

  if (Array.isArray(data)) return data
  if (Array.isArray(data?.records)) return data.records
  if (Array.isArray(data?.list)) return data.list
  if (Array.isArray(data?.products)) return data.products

  return []
}

// 获取在售商品
async function loadProducts() {
  loading.value = true

  try {
    const response = await getOnSaleProducts()
    products.value = extractProducts(response)
  } catch (error) {
    console.error('获取商品失败：', error)
    ElMessage.error('商品加载失败，请检查后端服务')
  } finally {
    loading.value = false
  }
}

// 搜索商品和排序
async function handleSearch() {
  loading.value = true

  try {
    const response = await searchProducts({
      keyword: keyword.value,
      sort: sortType.value
    })

    products.value = extractProducts(response)
  } catch (error) {
    console.error('搜索商品失败：', error)
    ElMessage.error('商品搜索失败')
  } finally {
    loading.value = false
  }
}

// 查看商品详情
function openDetail(product) {
  const id = product.id ?? product.productId

  if (!id) {
    ElMessage.warning('商品编号不存在')
    return
  }

  router.push(`/product/${id}`)
}

// 获取商品图片
function getProductImage(product) {
  const images = product.images ?? product.imageList ?? product.productImages

  if (Array.isArray(images) && images.length > 0) {
    const first = images[0]
    return typeof first === 'string'
      ? first
      : first.imageUrl ?? first.url ?? first.image
  }

  return product.imageUrl ?? product.mainImage ?? ''
}

onMounted(() => {
  checkLoginStatus()
  loadProducts()
})
</script>

<template>
  <div class="page">
    <header class="topbar">
      <div class="brand" @click="router.push('/')">
        <span class="brand-icon">校</span>
        <span>校园二手交易平台</span>
      </div>

      <nav class="nav">
        <span class="active" @click="router.push('/')">首页</span>

        <span @click="router.push('/cart')">
          <el-icon><ShoppingCart /></el-icon>
          购物车
        </span>

        <span @click="router.push('/orders')">我的订单</span>

        <span @click="handleUserCenter">
          <el-icon><User /></el-icon>
          {{ isLoggedIn ? '个人中心' : '登录' }}
        </span>

        <span
          v-if="isMerchant"
          class="merchant-entry"
          @click="goMerchant"
        >
          <el-icon><Shop /></el-icon>
          商家工作台
        </span>
      </nav>
    </header>

    <main class="main">
      <section class="banner">
        <div>
          <p class="banner-tag">CAMPUS SECOND-HAND</p>
          <h1>让闲置物品找到新主人</h1>
          <p class="banner-desc">
            校园闲置交易，方便、实惠、环保
          </p>
        </div>

        <div class="banner-decoration">二手好物</div>
      </section>

      <section class="search-section">
        <el-input
          v-model="keyword"
          placeholder="搜索你想要的商品"
          size="large"
          clearable
          @keyup.enter="handleSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>

          <template #append>
            <el-button type="primary" @click="handleSearch">
              搜索
            </el-button>
          </template>
        </el-input>

        <el-select
          v-model="sortType"
          placeholder="默认排序"
          clearable
          size="large"
          @change="handleSearch"
        >
          <el-option label="默认排序" value="" />
          <el-option label="价格从低到高" value="price_asc" />
          <el-option label="价格从高到低" value="price_desc" />
          <el-option label="销量优先" value="sales_desc" />
          <el-option label="好评率优先" value="rating_desc" />
        </el-select>
      </section>

      <section class="product-section">
        <div class="section-heading">
          <div>
            <h2>精选在售商品</h2>
            <p>发现校园里的优质闲置好物</p>
          </div>

          <el-button text @click="loadProducts">
            <el-icon><Refresh /></el-icon>
            刷新
          </el-button>
        </div>

        <div v-loading="loading" class="product-grid">
          <div
            v-for="product in products"
            :key="product.id ?? product.productId"
            class="product-card"
            @click="openDetail(product)"
          >
            <div class="product-image">
              <img
                v-if="getProductImage(product)"
                :src="getProductImage(product)"
                :alt="product.productName"
              />
              <div v-else class="no-image">暂无图片</div>
            </div>

            <div class="product-info">
              <h3>
                {{ product.productName ?? product.name ?? '未命名商品' }}
              </h3>

              <div class="price">
                ¥{{ product.price ?? '0.00' }}
              </div>

              <div class="product-meta">
                <span>销量：{{ product.salesVolume ?? 0 }}</span>
                <span>{{ product.stock > 0 ? '有货' : '暂缺' }}</span>
              </div>
            </div>
          </div>
        </div>

        <el-empty
          v-if="!loading && products.length === 0"
          description="暂时没有找到商品"
        />
      </section>
    </main>

    <footer class="footer">
      校园二手交易平台 · 让闲置物品循环利用
    </footer>
  </div>
</template>

<style scoped>
.page {
  min-height: 100vh;
  background: #f5f7fa;
  color: #303133;
}

.topbar {
  min-height: 68px;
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
  color: #303133;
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

.nav {
  display: flex;
  align-items: center;
  gap: 25px;
}

.nav span {
  display: flex;
  align-items: center;
  gap: 5px;
  cursor: pointer;
  color: #606266;
  white-space: nowrap;
}

.nav span:hover,
.nav .active {
  color: #409eff;
}

.nav .merchant-entry {
  color: #67c23a;
  font-weight: 600;
}

.nav .merchant-entry:hover {
  color: #529b2e;
}

.main {
  max-width: 1200px;
  margin: 28px auto;
  padding: 0 20px;
}

.banner {
  min-height: 190px;
  padding: 35px 50px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-radius: 16px;
  background: linear-gradient(110deg, #e8f3ff, #d9eaff);
}

.banner-tag {
  color: #409eff;
  font-size: 12px;
  letter-spacing: 2px;
}

.banner h1 {
  margin: 12px 0;
  font-size: 30px;
}

.banner-desc {
  color: #606266;
}

.banner-decoration {
  font-size: 40px;
  font-weight: 800;
  color: rgba(64, 158, 255, 0.35);
}

.search-section {
  display: flex;
  gap: 16px;
  margin: 28px 0;
}

.search-section .el-input {
  max-width: 650px;
}

.search-section .el-select {
  width: 180px;
}

.product-section {
  min-height: 300px;
}

.section-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 22px;
}

.section-heading h2 {
  margin: 0 0 8px;
  font-size: 22px;
}

.section-heading p {
  margin: 0;
  color: #909399;
  font-size: 13px;
}

.product-grid {
  min-height: 220px;
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
}

.product-card {
  overflow: hidden;
  background: white;
  border-radius: 12px;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}

.product-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.08);
}

.product-image {
  height: 190px;
  background: #f0f2f5;
}

.product-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.no-image {
  height: 100%;
  display: grid;
  place-items: center;
  color: #909399;
}

.product-info {
  padding: 14px;
}

.product-info h3 {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 15px;
  font-weight: 500;
}

.price {
  margin: 12px 0;
  color: #f56c6c;
  font-size: 21px;
  font-weight: 700;
}

.product-meta {
  display: flex;
  justify-content: space-between;
  color: #909399;
  font-size: 12px;
}

.footer {
  padding: 30px;
  text-align: center;
  color: #909399;
}

@media (max-width: 900px) {
  .topbar {
    padding: 12px 15px;
    gap: 15px;
    flex-wrap: wrap;
  }

  .nav {
    gap: 15px;
    flex-wrap: wrap;
  }
}

@media (max-width: 768px) {
  .brand {
    font-size: 15px;
  }

  .nav {
    gap: 12px;
    font-size: 12px;
  }

  .banner {
    padding: 25px;
  }

  .banner h1 {
    font-size: 22px;
  }

  .banner-decoration {
    display: none;
  }

  .product-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 12px;
  }

  .product-image {
    height: 140px;
  }

  .search-section {
    flex-wrap: wrap;
  }
}
</style>
