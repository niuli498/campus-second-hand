
<template>
  <div class="users-page">
    <div class="page-header">
      <div>
        <h2>用户管理</h2>
        <p>管理平台普通用户、商家及账号状态</p>
      </div>
      <el-button type="primary" @click="loadUsers">
        <el-icon><Refresh /></el-icon>
        刷新列表
      </el-button>
    </div>

    <!-- 搜索与筛选 -->
    <el-card shadow="never" class="filter-card">
      <div class="filter-row">
        <el-input
          v-model="keyword"
          placeholder="搜索用户名或手机号"
          clearable
          style="width: 260px"
          @keyup.enter="handleSearch"
        />
        <el-select
          v-model="roleFilter"
          placeholder="选择角色"
          clearable
          style="width: 150px"
          @change="handleSearch"
        >
          <el-option label="普通用户" value="USER" />
          <el-option label="商家" value="MERCHANT" />
          <el-option label="管理员" value="ADMIN" />
        </el-select>
        <el-select
          v-model="auditFilter"
          placeholder="审核状态"
          clearable
          style="width: 150px"
          @change="handleSearch"
        >
          <el-option label="待审核" value="PENDING" />
          <el-option label="审核通过" value="APPROVED" />
          <el-option label="审核拒绝" value="REJECTED" />
        </el-select>
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button @click="resetSearch">重置</el-button>
      </div>
    </el-card>

    <!-- 用户列表 -->
    <el-card shadow="never">
      <el-table
        v-loading="loading"
        :data="filteredUsers"
        border
        stripe
        style="width: 100%"
        empty-text="暂无用户数据"
      >
        <el-table-column prop="id" label="ID" width="75" />

        <el-table-column prop="username" label="用户名" min-width="110" />

        <el-table-column prop="phone" label="手机号" min-width="140" />

        <el-table-column prop="email" label="邮箱" min-width="170" />

        <el-table-column label="角色" width="110">
          <template #default="{ row }">
            <el-tag :type="roleTagType(row.role)">
              {{ roleText(row.role) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="审核状态" width="110">
          <template #default="{ row }">
            <el-tag :type="auditTagType(row.auditStatus)">
              {{ auditText(row.auditStatus) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="账号状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 0 ? 'danger' : 'success'">
              {{ row.status === 0 ? '已禁用' : '正常' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="注册时间" min-width="170">
          <template #default="{ row }">
            {{ formatTime(row.createTime) }}
          </template>
        </el-table-column>

        <el-table-column label="操作" min-width="390" fixed="right">
          <template #default="{ row }">
            <!-- 审核操作：仅待审核用户显示 -->
            <template v-if="row.auditStatus === 'PENDING'">
              <el-button
                link
                type="success"
                :loading="reviewLoadingId === row.id && reviewAction === 'approve'"
                :disabled="reviewLoadingId !== null && reviewLoadingId !== row.id"
                @click="reviewUser(row, 'approve')"
              >
                审核通过
              </el-button>

              <el-button
                link
                type="danger"
                :loading="reviewLoadingId === row.id && reviewAction === 'reject'"
                :disabled="reviewLoadingId !== null && reviewLoadingId !== row.id"
                @click="reviewUser(row, 'reject')"
              >
                审核拒绝
              </el-button>
            </template>

            <el-button
              link
              type="primary"
              @click="showDetail(row)"
            >
              详情
            </el-button>

            <el-button
              v-if="row.role !== 'ADMIN'"
              link
              type="success"
              @click="openRecharge(row)"
            >
              钱包充值
            </el-button>

            <el-button
              link
              type="primary"
              @click="openEdit(row)"
              :disabled="row.role === 'ADMIN'"
            >
              编辑
            </el-button>

            <el-button
              link
              type="danger"
              @click="deleteUser(row)"
              :disabled="row.role === 'ADMIN'"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          @current-change="loadUsers"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <!-- 用户详情 -->
    <el-dialog v-model="detailVisible" title="用户详情" width="520px">
      <el-descriptions
        v-if="currentUser"
        :column="1"
        border
      >
        <el-descriptions-item label="用户ID">
          {{ currentUser.id }}
        </el-descriptions-item>
        <el-descriptions-item label="用户名">
          {{ currentUser.username || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="手机号">
          {{ currentUser.phone || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="邮箱">
          {{ currentUser.email || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="城市">
          {{ currentUser.city || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="性别">
          {{ currentUser.gender || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="角色">
          {{ roleText(currentUser.role) }}
        </el-descriptions-item>
        <el-descriptions-item label="审核状态">
          {{ auditText(currentUser.auditStatus) }}
        </el-descriptions-item>
        <el-descriptions-item label="账号状态">
          {{ currentUser.status === 0 ? '已禁用' : '正常' }}
        </el-descriptions-item>
        <el-descriptions-item label="商家等级">
          {{ currentUser.merchantLevel ?? '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="注册时间">
          {{ formatTime(currentUser.createTime) }}
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- 钱包充值 -->
    <el-dialog
      v-model="rechargeVisible"
      title="用户钱包充值"
      width="460px"
      :close-on-click-modal="false"
    >
      <div v-if="rechargeUser" class="recharge-user-info">
        <div>
          <span class="info-label">充值对象：</span>
          <strong>{{ rechargeUser.username || '-' }}</strong>
        </div>
        <div>
          <span class="info-label">用户手机号：</span>
          {{ rechargeUser.phone || '-' }}
        </div>
        <div>
          <span class="info-label">用户角色：</span>
          {{ roleText(rechargeUser.role) }}
        </div>
        <div>
          <span class="info-label">用户ID：</span>
          {{ rechargeUser.id }}
        </div>
      </div>

      <el-form label-width="100px">
        <el-form-item label="充值金额">
          <el-input-number
            v-model="rechargeAmount"
            :min="0.01"
            :max="99999999"
            :precision="2"
            :step="10"
            controls-position="right"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item>
          <span class="recharge-tip">
            充值金额必须大于0，最多保留两位小数。
          </span>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="rechargeVisible = false">
          取消
        </el-button>
        <el-button
          type="success"
          :loading="recharging"
          @click="submitRecharge"
        >
          确认充值
        </el-button>
      </template>
    </el-dialog>

    <!-- 编辑用户 -->
    <el-dialog v-model="editVisible" title="编辑用户信息" width="520px">
      <el-form
        ref="editFormRef"
        :model="editForm"
        label-width="100px"
      >
        <el-form-item label="用户名">
          <el-input v-model="editForm.username" />
        </el-form-item>

        <el-form-item label="手机号">
          <el-input v-model="editForm.phone" />
        </el-form-item>

        <el-form-item label="邮箱">
          <el-input v-model="editForm.email" />
        </el-form-item>

        <el-form-item label="城市">
          <el-input v-model="editForm.city" />
        </el-form-item>

        <el-form-item label="性别">
          <el-select v-model="editForm.gender" clearable style="width: 100%">
            <el-option label="男" value="男" />
            <el-option label="女" value="女" />
            <el-option label="保密" value="保密" />
          </el-select>
        </el-form-item>

        <el-form-item label="用户角色">
          <el-select v-model="editForm.role" style="width: 100%">
            <el-option label="普通用户" value="USER" />
            <el-option label="商家" value="MERCHANT" />
          </el-select>
        </el-form-item>

        <el-form-item label="账号状态">
          <el-switch
            v-model="editForm.enabled"
            active-text="正常"
            inactive-text="禁用"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveUser">
          保存修改
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import request from '../../api/request'

const loading = ref(false)
const saving = ref(false)
const recharging = ref(false)

// 审核按钮加载状态
const reviewLoadingId = ref(null)
const reviewAction = ref('')

const users = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)

const keyword = ref('')
const searchKeyword = ref('')
const roleFilter = ref('')
const auditFilter = ref('')

const detailVisible = ref(false)
const editVisible = ref(false)
const rechargeVisible = ref(false)

const currentUser = ref(null)
const rechargeUser = ref(null)
const rechargeAmount = ref(100)

const editForm = ref({
  id: null,
  username: '',
  phone: '',
  email: '',
  city: '',
  gender: '',
  role: 'USER',
  enabled: true
})

const filteredUsers = computed(() => {
  if (!searchKeyword.value) {
    return users.value
  }

  const text = searchKeyword.value.toLowerCase()

  return users.value.filter(user =>
    String(user.username || '').toLowerCase().includes(text) ||
    String(user.phone || '').includes(text)
  )
})

async function loadUsers() {
  loading.value = true

  try {
    const res = await request.get('/user/admin/list', {
      params: {
        page: page.value,
        size: size.value,
        role: roleFilter.value || undefined,
        auditStatus: auditFilter.value || undefined
      }
    })

    users.value = res.records || []
    total.value = res.total || 0
  } catch (error) {
    ElMessage.error(
      error.response?.data?.message || '获取用户列表失败'
    )
  } finally {
    loading.value = false
  }
}

// 审核用户
async function reviewUser(row, action) {
  const isApprove = action === 'approve'

  try {
    await ElMessageBox.confirm(
      isApprove
        ? `确定审核通过用户「${row.username}」吗？`
        : `确定拒绝用户「${row.username}」的注册申请吗？`,
      isApprove ? '审核确认' : '拒绝确认',
      {
        confirmButtonText: isApprove ? '确认通过' : '确认拒绝',
        cancelButtonText: '取消',
        type: isApprove ? 'success' : 'warning'
      }
    )
  } catch {
    return
  }

  reviewLoadingId.value = row.id
  reviewAction.value = action

  try {
    const url = isApprove
      ? `/user/admin/${row.id}/approve`
      : `/user/admin/${row.id}/reject`

    await request.put(url)

    ElMessage.success(
      isApprove ? '用户审核通过' : '已拒绝用户注册申请'
    )

    // 审核成功后刷新列表和状态
    await loadUsers()
  } catch (error) {
    ElMessage.error(
      error.response?.data?.message ||
      (isApprove ? '审核通过失败' : '审核拒绝失败')
    )
  } finally {
    reviewLoadingId.value = null
    reviewAction.value = ''
  }
}

function handleSearch() {
  searchKeyword.value = keyword.value.trim()
  page.value = 1
  loadUsers()
}

function resetSearch() {
  keyword.value = ''
  searchKeyword.value = ''
  roleFilter.value = ''
  auditFilter.value = ''
  page.value = 1
  loadUsers()
}

function handleSizeChange() {
  page.value = 1
  loadUsers()
}

function roleText(role) {
  return {
    USER: '普通用户',
    MERCHANT: '商家',
    ADMIN: '管理员'
  }[role] || role || '-'
}

function roleTagType(role) {
  return {
    USER: '',
    MERCHANT: 'success',
    ADMIN: 'danger'
  }[role] || 'info'
}

function auditText(status) {
  return {
    PENDING: '待审核',
    APPROVED: '审核通过',
    REJECTED: '审核拒绝'
  }[status] || status || '-'
}

function auditTagType(status) {
  return {
    PENDING: 'warning',
    APPROVED: 'success',
    REJECTED: 'danger'
  }[status] || 'info'
}

function formatTime(time) {
  if (!time) return '-'
  return String(time).replace('T', ' ').substring(0, 19)
}

function showDetail(row) {
  currentUser.value = { ...row }
  detailVisible.value = true
}

function openRecharge(row) {
  if (!row || row.role === 'ADMIN') {
    ElMessage.warning('不能给管理员账号充值')
    return
  }

  rechargeUser.value = { ...row }
  rechargeAmount.value = 100
  rechargeVisible.value = true
}

async function submitRecharge() {
  if (!rechargeUser.value) {
    ElMessage.warning('请先选择充值用户')
    return
  }

  const amount = Number(rechargeAmount.value)

  if (!Number.isFinite(amount) || amount <= 0) {
    ElMessage.warning('请输入大于0的充值金额')
    return
  }

  if (Math.round(amount * 100) !== amount * 100) {
    ElMessage.warning('充值金额最多保留两位小数')
    return
  }

  try {
    await ElMessageBox.confirm(
      `确定给用户「${rechargeUser.value.username}」充值 ¥${amount.toFixed(2)} 吗？`,
      '确认充值',
      {
        confirmButtonText: '确认充值',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
  } catch {
    return
  }

  recharging.value = true

  try {
    await request.post('/wallet/recharge', {
      userId: rechargeUser.value.id,
      amount: amount
    })

    ElMessage.success('充值成功')

    rechargeVisible.value = false
    rechargeUser.value = null

    await loadUsers()
  } catch (error) {
    ElMessage.error(
      error.response?.data?.message || '充值失败，请稍后重试'
    )
  } finally {
    recharging.value = false
  }
}

function openEdit(row) {
  editForm.value = {
    id: row.id,
    username: row.username || '',
    phone: row.phone || '',
    email: row.email || '',
    city: row.city || '',
    gender: row.gender || '',
    role: row.role || 'USER',
    enabled: row.status !== 0
  }

  editVisible.value = true
}

async function saveUser() {
  if (!editForm.value.username || !editForm.value.phone) {
    ElMessage.warning('用户名和手机号不能为空')
    return
  }

  saving.value = true

  try {
    await request.put(`/user/admin/${editForm.value.id}`, {
      username: editForm.value.username,
      phone: editForm.value.phone,
      email: editForm.value.email,
      city: editForm.value.city,
      gender: editForm.value.gender,
      role: editForm.value.role,
      status: editForm.value.enabled ? 1 : 0
    })

    ElMessage.success('用户信息修改成功')
    editVisible.value = false
    await loadUsers()
  } catch (error) {
    ElMessage.error(
      error.response?.data?.message || '修改用户信息失败'
    )
  } finally {
    saving.value = false
  }
}

async function deleteUser(row) {
  try {
    await ElMessageBox.confirm(
      `确定要删除用户「${row.username}」吗？删除后该账号将被禁用。`,
      '删除确认',
      {
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    await request.delete(`/user/admin/${row.id}`)

    ElMessage.success('用户已禁用')
    await loadUsers()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(
        error.response?.data?.message || '删除用户失败'
      )
    }
  }
}

onMounted(() => {
  loadUsers()
})
</script>

<style scoped>
.users-page {
  padding: 4px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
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
  font-size: 14px;
}

.filter-card {
  margin-bottom: 18px;
}

.filter-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}

.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}

.recharge-user-info {
  padding: 14px 16px;
  margin-bottom: 22px;
  background: #f5f7fa;
  border-radius: 6px;
  line-height: 2.2;
  color: #606266;
}

.info-label {
  color: #909399;
}

.recharge-tip {
  color: #909399;
  font-size: 12px;
}
</style>
