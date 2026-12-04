
<template>
  <div class="merchant-management">
    <div class="page-header">
      <div>
        <h2>商家管理</h2>
        <p>管理平台全部商家，并根据交易额和评价动态推荐商家等级</p>
      </div>
      <el-button type="primary" @click="refreshAll">刷新列表</el-button>
    </div>

    <!-- 等级规则 -->
    <el-card shadow="never" class="level-rule-card">
      <template #header>
        <div class="card-header">
          <span>商家等级及手续费标准</span>
          <el-tag type="info">五级制度</el-tag>
        </div>
      </template>

      <el-table :data="levelRules" border stripe>
        <el-table-column prop="level" label="商家等级" width="110">
          <template #default="{ row }">
            <el-tag :type="row.level >= 4 ? 'success' : 'info'">
              {{ row.level }}级
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="rate" label="手续费率" width="120" />
        <el-table-column prop="amount" label="累计已结算交易额要求" min-width="220" />
        <el-table-column prop="positiveRate" label="好评率要求" width="140" />
        <el-table-column prop="remark" label="备注" min-width="140" />
      </el-table>
      <p class="rule-tip">
        等级2至5级必须同时满足交易额和好评率条件。无评价或未达到条件时，不自动升级。
        系统只提供推荐，最终由管理员确认。
      </p>
    </el-card>

    <!-- 动态等级推荐 -->
    <el-card shadow="never" class="recommend-card">
      <template #header>
        <div class="card-header">
          <div>
            <span>商家动态等级推荐</span>
            <p class="card-subtitle">根据已结算交易额和买家评价动态计算建议等级</p>
          </div>
          <el-button
            type="primary"
            plain
            :loading="suggestionLoading"
            @click="loadSuggestions"
          >
            刷新推荐
          </el-button>
        </div>
      </template>

      <el-table
        v-loading="suggestionLoading"
        :data="suggestions"
        border
        stripe
        empty-text="暂无等级推荐数据"
      >
        <el-table-column prop="merchantId" label="商家ID" width="85" />
        <el-table-column prop="merchantName" label="商家名称" min-width="120" />

        <el-table-column label="当前等级" width="105">
          <template #default="{ row }">
            <el-tag type="info">{{ row.currentLevel || 1 }}级</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="建议等级" width="110">
          <template #default="{ row }">
            <el-tag :type="getSuggestionTag(row)">
              {{ row.suggestedLevel || 1 }}级
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="累计已结算交易额" min-width="145">
          <template #default="{ row }">
            ¥{{ formatMoney(row.totalTradeAmount) }}
          </template>
        </el-table-column>

        <el-table-column prop="totalReviews" label="评价总数" width="95" />

        <el-table-column prop="positiveReviews" label="好评数" width="85" />

        <el-table-column label="好评率" width="110">
          <template #default="{ row }">
            <span :class="{ 'positive-rate': Number(row.positiveRate) >= 80 }">
              {{ formatRate(row.positiveRate) }}
            </span>
          </template>
        </el-table-column>

        <el-table-column label="调整情况" width="120">
          <template #default="{ row }">
            <el-tag v-if="row.needAdjustment" type="warning">
              待调整
            </el-tag>
            <el-tag v-else type="success">
              符合当前等级
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="125" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.needAdjustment"
              link
              type="primary"
              :loading="applyingId === row.merchantId"
              @click="applySuggestion(row)"
            >
              采纳推荐
            </el-button>
            <span v-else class="muted-text">无需调整</span>
          </template>
        </el-table-column>
      </el-table>

      <div class="recommend-summary">
        <span>推荐商家数：{{ suggestions.length }}</span>
        <span>待调整商家数：{{ pendingSuggestionCount }}</span>
      </div>
    </el-card>

    <!-- 搜索和筛选 -->
    <el-card shadow="never" class="filter-card">
      <el-form :inline="true">
        <el-form-item label="关键词">
          <el-input
            v-model="keyword"
            placeholder="商家名称或手机号"
            clearable
            style="width: 220px"
          />
        </el-form-item>

        <el-form-item label="审核状态">
          <el-select
            v-model="auditFilter"
            placeholder="全部状态"
            clearable
            style="width: 150px"
          >
            <el-option label="待审核" value="PENDING" />
            <el-option label="审核通过" value="APPROVED" />
            <el-option label="审核拒绝" value="REJECTED" />
          </el-select>
        </el-form-item>

        <el-form-item label="账号状态">
          <el-select
            v-model="statusFilter"
            placeholder="全部状态"
            clearable
            style="width: 150px"
          >
            <el-option label="正常" :value="1" />
            <el-option label="已禁用" :value="0" />
          </el-select>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="resetSearch">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 商家列表 -->
    <el-card shadow="never">
      <el-table
        v-loading="loading"
        :data="filteredMerchants"
        border
        stripe
        style="width: 100%"
        empty-text="暂无商家数据"
      >
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="商家名称" min-width="130" />
        <el-table-column prop="phone" label="手机号" min-width="130" />
        <el-table-column prop="email" label="邮箱" min-width="170" />
        <el-table-column prop="city" label="所在城市" min-width="110" />

        <el-table-column prop="merchantLevel" label="商家等级" width="100">
          <template #default="{ row }">
            {{ row.merchantLevel || 1 }}级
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
            <el-tag :type="Number(row.status) === 0 ? 'danger' : 'success'">
              {{ Number(row.status) === 0 ? '已禁用' : '正常' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="createTime" label="注册时间" min-width="170" />

        <el-table-column label="操作" width="300" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="showDetail(row)">
              查看
            </el-button>

            <el-button link type="primary" @click="openEdit(row)">
              编辑
            </el-button>

            <el-button
              v-if="row.auditStatus === 'PENDING'"
              link
              type="success"
              @click="approveMerchant(row)"
            >
              通过
            </el-button>

            <el-button
              v-if="row.auditStatus === 'PENDING'"
              link
              type="danger"
              @click="rejectMerchant(row)"
            >
              拒绝
            </el-button>

            <el-button
              link
              :type="Number(row.status) === 0 ? 'success' : 'danger'"
              @click="toggleStatus(row)"
            >
              {{ Number(row.status) === 0 ? '启用' : '禁用' }}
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
          @size-change="loadMerchants"
          @current-change="loadMerchants"
        />
      </div>
    </el-card>

    <!-- 商家详情 -->
    <el-dialog
      v-model="detailVisible"
      title="商家详情"
      width="650px"
      @closed="clearDocumentUrls"
    >
      <el-descriptions
        v-if="currentMerchant"
        :column="2"
        border
      >
        <el-descriptions-item label="商家ID">
          {{ currentMerchant.id }}
        </el-descriptions-item>
        <el-descriptions-item label="商家名称">
          {{ currentMerchant.username }}
        </el-descriptions-item>
        <el-descriptions-item label="手机号">
          {{ currentMerchant.phone }}
        </el-descriptions-item>
        <el-descriptions-item label="邮箱">
          {{ currentMerchant.email || '未填写' }}
        </el-descriptions-item>
        <el-descriptions-item label="城市">
          {{ currentMerchant.city || '未填写' }}
        </el-descriptions-item>
        <el-descriptions-item label="商家等级">
          {{ currentMerchant.merchantLevel || 1 }}级
        </el-descriptions-item>
        <el-descriptions-item label="审核状态">
          {{ auditText(currentMerchant.auditStatus) }}
        </el-descriptions-item>
        <el-descriptions-item label="账号状态">
          {{ Number(currentMerchant.status) === 0 ? '已禁用' : '正常' }}
        </el-descriptions-item>
        <el-descriptions-item label="注册时间" :span="2">
          {{ currentMerchant.createTime || '未知' }}
        </el-descriptions-item>
      </el-descriptions>

      <el-divider content-position="left">商家证件</el-divider>

      <div v-loading="documentLoading" class="documents">
        <div class="document-item">
          <p>营业执照</p>
          <el-image
            v-if="businessLicenseUrl"
            :src="businessLicenseUrl"
            :preview-src-list="[businessLicenseUrl]"
            fit="contain"
            style="width: 220px; height: 160px"
          />
          <el-empty v-else description="暂无营业执照图片" />
        </div>

        <div class="document-item">
          <p>身份证</p>
          <el-image
            v-if="idCardUrl"
            :src="idCardUrl"
            :preview-src-list="[idCardUrl]"
            fit="contain"
            style="width: 220px; height: 160px"
          />
          <el-empty v-else description="暂无身份证图片" />
        </div>
      </div>

      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 编辑商家 -->
    <el-dialog
      v-model="editVisible"
      title="编辑商家信息"
      width="520px"
    >
      <el-form
        ref="editFormRef"
        :model="editForm"
        label-width="100px"
      >
        <el-form-item label="商家名称">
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
          <el-select v-model="editForm.gender" placeholder="请选择" clearable>
            <el-option label="男" value="男" />
            <el-option label="女" value="女" />
            <el-option label="其他" value="其他" />
          </el-select>
        </el-form-item>

        <el-form-item label="商家等级">
          <el-input-number
            v-model="editForm.merchantLevel"
            :min="1"
            :max="5"
          />
          <span class="form-tip">等级1至5级，修改后将影响手续费率</span>
        </el-form-item>

        <el-form-item label="账号状态">
          <el-radio-group v-model="editForm.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="saving"
          @click="saveMerchant"
        >
          保存修改
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '../../api/request'

const loading = ref(false)
const saving = ref(false)
const documentLoading = ref(false)
const suggestionLoading = ref(false)
const applyingId = ref(null)

const merchants = ref([])
const suggestions = ref([])
const total = ref(0)

const page = ref(1)
const size = ref(10)

const keyword = ref('')
const searchKeyword = ref('')
const auditFilter = ref('')
const statusFilter = ref('')

const detailVisible = ref(false)
const editVisible = ref(false)

const currentMerchant = ref(null)
const editForm = ref({})

const businessLicenseUrl = ref('')
const idCardUrl = ref('')

const levelRules = [
  {
    level: 1,
    rate: '0.1%',
    amount: '无要求',
    positiveRate: '无要求',
    remark: '默认等级'
  },
  {
    level: 2,
    rate: '0.2%',
    amount: '≥ 1,000元',
    positiveRate: '≥ 80%',
    remark: '交易和评价同时达标'
  },
  {
    level: 3,
    rate: '0.5%',
    amount: '≥ 5,000元',
    positiveRate: '≥ 85%',
    remark: '交易和评价同时达标'
  },
  {
    level: 4,
    rate: '0.75%',
    amount: '≥ 20,000元',
    positiveRate: '≥ 90%',
    remark: '交易和评价同时达标'
  },
  {
    level: 5,
    rate: '1%',
    amount: '≥ 50,000元',
    positiveRate: '≥ 95%',
    remark: '交易和评价同时达标'
  }
]

const filteredMerchants = computed(() => {
  return merchants.value.filter(item => {
    const text = searchKeyword.value.trim().toLowerCase()

    const matchesKeyword = !text ||
      String(item.username || '').toLowerCase().includes(text) ||
      String(item.phone || '').toLowerCase().includes(text)

    const matchesAudit = !auditFilter.value ||
      item.auditStatus === auditFilter.value

    const matchesStatus = statusFilter.value === '' ||
      Number(item.status) === Number(statusFilter.value)

    return matchesKeyword && matchesAudit && matchesStatus
  })
})

const pendingSuggestionCount = computed(() => {
  return suggestions.value.filter(item => item.needAdjustment).length
})

function unwrapResponse(res) {
  let result = res?.data ?? res

  if (result?.data !== undefined) {
    result = result.data
  }

  return result
}

function auditText(status) {
  const map = {
    PENDING: '待审核',
    APPROVED: '审核通过',
    REJECTED: '审核拒绝'
  }
  return map[status] || '未知'
}

function auditTagType(status) {
  const map = {
    PENDING: 'warning',
    APPROVED: 'success',
    REJECTED: 'danger'
  }
  return map[status] || 'info'
}

function formatMoney(value) {
  return Number(value || 0).toFixed(2)
}

function formatRate(value) {
  const rate = Number(value || 0)
  return `${rate.toFixed(2)}%`
}

function getSuggestionTag(row) {
  const current = Number(row.currentLevel || 1)
  const suggested = Number(row.suggestedLevel || 1)

  if (suggested > current) return 'success'
  if (suggested < current) return 'danger'
  return 'info'
}

function handleSearch() {
  searchKeyword.value = keyword.value
  page.value = 1
  loadMerchants()
}

function resetSearch() {
  keyword.value = ''
  searchKeyword.value = ''
  auditFilter.value = ''
  statusFilter.value = ''
  page.value = 1
  loadMerchants()
}

async function refreshAll() {
  await Promise.all([
    loadMerchants(),
    loadSuggestions()
  ])
}

async function loadMerchants() {
  loading.value = true

  try {
    const res = await request.get('/user/admin/list', {
      params: {
        page: page.value,
        size: size.value,
        role: 'MERCHANT'
      }
    })

    const result = unwrapResponse(res)

    merchants.value = (result.records || []).filter(
      item => item.role === 'MERCHANT'
    )

    total.value = Number(result.total || 0)
  } catch (error) {
    console.error('加载商家列表失败：', error)
    ElMessage.error(
      error.response?.data?.message || '加载商家列表失败'
    )
  } finally {
    loading.value = false
  }
}

/**
 * 获取动态等级推荐
 * 后端接口：GET /api/admin/merchant-level/suggestions
 */
async function loadSuggestions() {
  suggestionLoading.value = true

  try {
    const res = await request.get('/admin/merchant-level/suggestions')
    const result = unwrapResponse(res)

    const list = Array.isArray(result)
      ? result
      : (result.records || result.list || result.suggestions || [])

    suggestions.value = list
  } catch (error) {
    console.error('加载等级推荐失败：', error)
    ElMessage.error(
      error.response?.data?.message || '加载等级推荐失败'
    )
  } finally {
    suggestionLoading.value = false
  }
}

/**
 * 管理员确认采纳系统推荐
 * 后端会重新计算等级并保存
 */
async function applySuggestion(row) {
  if (!row.needAdjustment) {
    ElMessage.info('该商家当前无需调整等级')
    return
  }

  try {
    await ElMessageBox.confirm(
      `确定将商家“${row.merchantName || row.merchantId}”的等级由${row.currentLevel}级调整为${row.suggestedLevel}级吗？`,
      '确认采纳等级推荐',
      {
        type: 'warning',
        confirmButtonText: '确认调整',
        cancelButtonText: '取消'
      }
    )

    applyingId.value = row.merchantId

    await request.put(
      `/admin/merchant-level/${row.merchantId}/apply-suggestion`
    )

    ElMessage.success('商家等级调整成功')

    await Promise.all([
      loadSuggestions(),
      loadMerchants()
    ])
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      console.error('采纳等级推荐失败：', error)
      ElMessage.error(
        error.response?.data?.message || '采纳等级推荐失败'
      )
    }
  } finally {
    applyingId.value = null
  }
}

async function showDetail(row) {
  currentMerchant.value = { ...row }
  detailVisible.value = true
  await loadDocuments(row.id)
}

async function loadDocuments(id) {
  clearDocumentUrls()
  documentLoading.value = true

  try {
    const [licenseResult, idCardResult] = await Promise.allSettled([
      request.get(`/user/admin/${id}/documents/business-license`, {
        responseType: 'blob'
      }),
      request.get(`/user/admin/${id}/documents/id-card`, {
        responseType: 'blob'
      })
    ])

    if (
      licenseResult.status === 'fulfilled' &&
      licenseResult.value?.size > 0
    ) {
      businessLicenseUrl.value = URL.createObjectURL(licenseResult.value)
    }

    if (
      idCardResult.status === 'fulfilled' &&
      idCardResult.value?.size > 0
    ) {
      idCardUrl.value = URL.createObjectURL(idCardResult.value)
    }
  } catch (error) {
    console.error('加载商家证件失败：', error)
    ElMessage.warning('部分证件图片加载失败')
  } finally {
    documentLoading.value = false
  }
}

function clearDocumentUrls() {
  if (businessLicenseUrl.value) {
    URL.revokeObjectURL(businessLicenseUrl.value)
    businessLicenseUrl.value = ''
  }

  if (idCardUrl.value) {
    URL.revokeObjectURL(idCardUrl.value)
    idCardUrl.value = ''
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
    merchantLevel: Math.min(5, Math.max(1, Number(row.merchantLevel || 1))),
    status: Number(row.status) === 0 ? 0 : 1
  }

  editVisible.value = true
}

async function saveMerchant() {
  if (!editForm.value.username || !editForm.value.phone) {
    ElMessage.warning('商家名称和手机号不能为空')
    return
  }

  if (
    Number(editForm.value.merchantLevel) < 1 ||
    Number(editForm.value.merchantLevel) > 5
  ) {
    ElMessage.warning('商家等级只能设置为1至5级')
    return
  }

  saving.value = true

  try {
    await request.put(
      `/user/admin/${editForm.value.id}`,
      {
        username: editForm.value.username,
        phone: editForm.value.phone,
        email: editForm.value.email,
        city: editForm.value.city,
        gender: editForm.value.gender,
        merchantLevel: editForm.value.merchantLevel,
        status: editForm.value.status
      }
    )

    ElMessage.success('商家信息修改成功')
    editVisible.value = false

    await Promise.all([
      loadMerchants(),
      loadSuggestions()
    ])
  } catch (error) {
    console.error('修改商家信息失败：', error)
    ElMessage.error(
      error.response?.data?.message || '修改商家信息失败'
    )
  } finally {
    saving.value = false
  }
}

async function approveMerchant(row) {
  try {
    await ElMessageBox.confirm(
      `确定通过商家“${row.username}”的审核吗？`,
      '审核确认',
      { type: 'warning' }
    )

    await request.put(`/user/admin/${row.id}/approve`)

    ElMessage.success('商家审核通过')
    await loadMerchants()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(
        error.response?.data?.message || '审核操作失败'
      )
    }
  }
}

async function rejectMerchant(row) {
  try {
    await ElMessageBox.confirm(
      `确定拒绝商家“${row.username}”的审核吗？`,
      '审核确认',
      { type: 'warning' }
    )

    await request.put(`/user/admin/${row.id}/reject`)

    ElMessage.success('已拒绝该商家')
    await loadMerchants()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(
        error.response?.data?.message || '审核操作失败'
      )
    }
  }
}

async function toggleStatus(row) {
  const disabled = Number(row.status) !== 0

  try {
    await ElMessageBox.confirm(
      `确定${disabled ? '禁用' : '启用'}商家“${row.username}”吗？`,
      '账号状态确认',
      { type: 'warning' }
    )

    await request.put(`/user/admin/${row.id}`, {
      username: row.username,
      phone: row.phone,
      email: row.email,
      city: row.city,
      gender: row.gender,
      merchantLevel: row.merchantLevel,
      status: disabled ? 0 : 1
    })

    ElMessage.success(disabled ? '商家已禁用' : '商家已启用')
    await loadMerchants()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(
        error.response?.data?.message || '修改账号状态失败'
      )
    }
  }
}

onMounted(() => {
  refreshAll()
})

onBeforeUnmount(() => {
  clearDocumentUrls()
})
</script>

<style scoped>
.merchant-management {
  padding: 20px;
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
}

.page-header p {
  margin: 0;
  color: #909399;
  font-size: 14px;
}

.level-rule-card,
.recommend-card,
.filter-card {
  margin-bottom: 18px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-subtitle {
  margin: 6px 0 0;
  color: #909399;
  font-size: 13px;
}

.rule-tip {
  margin: 14px 0 0;
  color: #909399;
  font-size: 13px;
  line-height: 1.7;
}

.recommend-summary {
  display: flex;
  justify-content: flex-end;
  gap: 25px;
  margin-top: 16px;
  color: #606266;
  font-size: 14px;
}

.positive-rate {
  color: #67c23a;
  font-weight: 600;
}

.muted-text {
  color: #909399;
  font-size: 12px;
}

.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}

.documents {
  display: flex;
  flex-wrap: wrap;
  gap: 30px;
}

.document-item {
  min-width: 220px;
  text-align: center;
}

.document-item p {
  margin-bottom: 12px;
  font-weight: 600;
}

.form-tip {
  margin-left: 12px;
  color: #909399;
  font-size: 12px;
}

@media (max-width: 768px) {
  .merchant-management {
    padding: 10px;
  }

  .page-header {
    align-items: flex-start;
    gap: 12px;
  }

  .recommend-summary {
    justify-content: flex-start;
    flex-wrap: wrap;
  }
}
</style>
