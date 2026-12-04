
<template>
  <div class="admin-layout">
    <aside class="sidebar">
      <div class="logo">校园二手交易平台</div>
      <div class="admin-label">管理员后台</div>

      <el-menu
        :default-active="activeMenu"
        background-color="#263445"
        text-color="#cbd5e1"
        active-text-color="#ffffff"
        @select="handleMenuSelect"
      >
        <el-menu-item index="dashboard">
          <el-icon><DataLine /></el-icon>
          <span>工作台</span>
        </el-menu-item>

        <el-menu-item index="users">
          <el-icon><User /></el-icon>
          <span>用户管理</span>
        </el-menu-item>

        <el-menu-item index="merchants">
          <el-icon><Shop /></el-icon>
          <span>商家管理</span>
        </el-menu-item>

        <el-menu-item index="products">
          <el-icon><Goods /></el-icon>
          <span>商品审核</span>
        </el-menu-item>

        <el-menu-item index="orders">
          <el-icon><Tickets /></el-icon>
          <span>订单管理</span>
        </el-menu-item>

        <el-menu-item index="finance">
          <el-icon><Money /></el-icon>
          <span>资金管理</span>
        </el-menu-item>
      </el-menu>

      <div class="sidebar-bottom">
        <el-button type="danger" plain @click="logout" style="width: 100%">
          <el-icon><SwitchButton /></el-icon>
          退出登录
        </el-button>
      </div>
    </aside>

    <main class="main-content">
      <header class="top-header">
        <div class="breadcrumb">管理后台 / {{ pageTitle }}</div>
        <div class="admin-info">
          <el-tag type="danger">管理员</el-tag>
        </div>
      </header>

      <div class="content-area">
        <!-- 工作台 -->
        <div v-if="activeMenu === 'dashboard'" class="dashboard">
          <h2>工作台</h2>
          <p class="welcome">欢迎进入校园二手交易平台管理后台</p>

          <el-row :gutter="20" class="statistics">
            <el-col :xs="12" :sm="12" :md="6">
              <el-card shadow="hover">
                <div class="stat-title">普通用户</div>
                <div class="stat-value">{{ statistics.userCount }}</div>
              </el-card>
            </el-col>

            <el-col :xs="12" :sm="12" :md="6">
              <el-card shadow="hover">
                <div class="stat-title">商家数量</div>
                <div class="stat-value">{{ statistics.merchantCount }}</div>
              </el-card>
            </el-col>

            <el-col :xs="12" :sm="12" :md="6">
              <el-card shadow="hover">
                <div class="stat-title">商品总数</div>
                <div class="stat-value">{{ statistics.productCount }}</div>
              </el-card>
            </el-col>

            <el-col :xs="12" :sm="12" :md="6">
              <el-card shadow="hover">
                <div class="stat-title">订单总数</div>
                <div class="stat-value">{{ statistics.orderCount }}</div>
              </el-card>
            </el-col>
          </el-row>
        </div>

        <!-- 用户管理 -->
        <Users v-else-if="activeMenu === 'users'" />

        <!-- 商家管理 -->
        <Merchants v-else-if="activeMenu === 'merchants'" />

        <!-- 商品审核 -->
        <Products v-else-if="activeMenu === 'products'" />

        <!-- 订单管理 -->
        <Orders v-else-if="activeMenu === 'orders'" />

        <!-- 资金管理 -->
        <Funds v-else-if="activeMenu === 'finance'" />
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

import {
  DataLine,
  User,
  Shop,
  Goods,
  Tickets,
  Money,
  SwitchButton
} from '@element-plus/icons-vue'

import request from '../../api/request'
import Users from './Users.vue'
import Merchants from './Merchants.vue'
import Products from './Products.vue'
import Orders from './Orders.vue'
import Funds from './Funds.vue'

const router = useRouter()

const activeMenu = ref('dashboard')

const statistics = ref({
  userCount: '--',
  merchantCount: '--',
  productCount: '--',
  orderCount: '--'
})

const pageTitle = computed(() => {
  const titles = {
    dashboard: '工作台',
    users: '用户管理',
    merchants: '商家管理',
    products: '商品审核',
    orders: '订单管理',
    finance: '资金管理'
  }

  return titles[activeMenu.value] || '管理后台'
})

const handleMenuSelect = (index) => {
  activeMenu.value = index
}

const loadStatistics = async () => {
  try {
    const response = await request.get('/admin/dashboard/statistics')

    let data = response?.data ?? response

    if (data?.data) {
      data = data.data
    }

    if (
      !data ||
      typeof data !== 'object' ||
      Array.isArray(data) ||
      !('userCount' in data)
    ) {
      throw new Error('统计接口返回的数据格式不正确')
    }

    statistics.value = {
      userCount: data.userCount ?? 0,
      merchantCount: data.merchantCount ?? 0,
      productCount: data.productCount ?? 0,
      orderCount: data.orderCount ?? 0
    }

    console.log('工作台统计数据加载成功：', statistics.value)
  } catch (error) {
    console.error('获取工作台统计数据失败：', error)
    ElMessage.error(
      error.response?.data?.message ||
      error.message ||
      '工作台统计数据加载失败'
    )
  }
}

// 退出登录
const logout = () => {
  localStorage.removeItem('token')
  localStorage.removeItem('role')
  localStorage.removeItem('userId')
  localStorage.removeItem('username')

  ElMessage.success('已退出登录')
  router.push('/login')
}

onMounted(() => {
  loadStatistics()
})
</script>

<style scoped>
.admin-layout {
  display: flex;
  min-height: 100vh;
  background: #f5f7fa;
}

.sidebar {
  width: 220px;
  min-width: 220px;
  background: #263445;
  display: flex;
  flex-direction: column;
}

.logo {
  height: 65px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 17px;
  font-weight: bold;
  border-bottom: 1px solid #3b4b5e;
}

.admin-label {
  padding: 20px 22px 10px;
  color: #8fa2b8;
  font-size: 13px;
}

.sidebar :deep(.el-menu) {
  border-right: none;
  flex: 1;
}

.sidebar :deep(.el-menu-item) {
  height: 52px;
}

.sidebar :deep(.el-menu-item.is-active) {
  background: #409eff !important;
}

.sidebar-bottom {
  padding: 18px;
}

.main-content {
  flex: 1;
  min-width: 0;
}

.top-header {
  height: 65px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  border-bottom: 1px solid #ebeef5;
}

.breadcrumb {
  color: #606266;
  font-size: 14px;
}

.admin-info {
  display: flex;
  align-items: center;
}

.content-area {
  padding: 25px;
}

.dashboard h2 {
  margin: 0 0 10px;
  color: #303133;
}

.welcome {
  color: #909399;
  margin-bottom: 25px;
}

.statistics {
  margin-bottom: 25px;
}

.stat-title {
  color: #909399;
  font-size: 14px;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #303133;
  margin-top: 15px;
}

@media (max-width: 768px) {
  .sidebar {
    width: 150px;
    min-width: 150px;
  }

  .logo {
    font-size: 13px;
  }

  .content-area {
    padding: 12px;
  }

  .top-header {
    padding: 0 12px;
  }
}
</style>
