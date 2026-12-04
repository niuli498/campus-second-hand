
<template>
  <div class="publish-page">
    <div class="page-header">
      <div>
        <h2>发布商品</h2>
        <p>填写商品信息并上传图片，提交后等待管理员审核</p>
      </div>
      <el-button @click="goBack">返回商家中心</el-button>
    </div>

    <el-card shadow="never" class="publish-card">
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="110px"
        class="publish-form"
      >
        <el-form-item label="商品名称" prop="productName">
          <el-input
            v-model="form.productName"
            maxlength="100"
            show-word-limit
            placeholder="请输入商品名称"
          />
        </el-form-item>

        <el-form-item label="商品分类" prop="category">
          <el-select
            v-model="form.category"
            placeholder="请选择商品分类"
            style="width: 100%"
          >
            <el-option
              v-for="item in categories"
              :key="item"
              :label="item"
              :value="item"
            />
          </el-select>
        </el-form-item>

        <el-row :gutter="20">
          <el-col :xs="24" :sm="12">
            <el-form-item label="商品原价" prop="originalPrice">
              <el-input-number
                v-model="form.originalPrice"
                :min="0.01"
                :precision="2"
                :step="10"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>

          <el-col :xs="24" :sm="12">
            <el-form-item label="商品售价" prop="price">
              <el-input-number
                v-model="form.price"
                :min="0.01"
                :precision="2"
                :step="10"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="商品规格" prop="sizeInfo">
          <el-input
            v-model="form.sizeInfo"
            placeholder="例如：颜色、尺寸、型号等（选填）"
          />
        </el-form-item>

        <el-form-item label="商品库存" prop="stock">
          <el-input-number
            v-model="form.stock"
            :min="1"
            :precision="0"
            controls-position="right"
          />
        </el-form-item>

        <el-form-item label="商品成色" prop="conditionLevel">
          <el-select
            v-model="form.conditionLevel"
            placeholder="请选择商品成色"
            style="width: 100%"
          >
            <el-option label="全新" value="全新" />
            <el-option label="九成新" value="九成新" />
            <el-option label="八成新" value="八成新" />
            <el-option label="七成新" value="七成新" />
            <el-option label="六成新及以下" value="六成新及以下" />
          </el-select>
        </el-form-item>

        <el-form-item label="允许议价" prop="bargaining">
          <el-radio-group v-model="form.bargaining">
            <el-radio :value="1">允许议价</el-radio>
            <el-radio :value="0">不允许议价</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="商品描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="5"
            maxlength="2000"
            show-word-limit
            placeholder="请详细介绍商品的新旧程度、功能、使用情况等"
          />
        </el-form-item>

        <el-form-item label="商品图片" required>
          <div class="upload-area">
            <el-upload
              v-model:file-list="fileList"
              action="#"
              list-type="picture-card"
              :auto-upload="false"
              :limit="9"
              accept="image/jpeg,image/png,image/webp"
              :on-change="handleFileChange"
              :on-remove="handleFileRemove"
              :on-exceed="handleExceed"
            >
              <el-icon><Plus /></el-icon>
            </el-upload>

            <div class="upload-tip">
              <p>最多上传 9 张图片，支持 JPG、PNG、WEBP 格式</p>
              <p>建议上传清晰的商品实物照片</p>
            </div>
          </div>
        </el-form-item>

        <el-form-item>
          <el-button
            type="primary"
            size="large"
            :loading="submitting"
            @click="submitForm"
          >
            提交商品
          </el-button>

          <el-button size="large" @click="resetForm">
            重置
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import request from '../../api/request'

const router = useRouter()
const formRef = ref(null)

const submitting = ref(false)
const fileList = ref([])

const categories = [
  '数码电子',
  '图书教材',
  '生活用品',
  '服装鞋帽',
  '运动户外',
  '美妆护肤',
  '家居用品',
  '其他'
]

const form = reactive({
  productName: '',
  category: '',
  originalPrice: 0.01,
  price: 0.01,
  sizeInfo: '',
  description: '',
  bargaining: 1,
  stock: 1,
  conditionLevel: ''
})

const rules = {
  productName: [
    { required: true, message: '请输入商品名称', trigger: 'blur' },
    { max: 100, message: '商品名称不能超过100个字符', trigger: 'blur' }
  ],
  category: [
    { required: true, message: '请选择商品分类', trigger: 'change' }
  ],
  originalPrice: [
    { required: true, message: '请输入商品原价', trigger: 'blur' }
  ],
  price: [
    { required: true, message: '请输入商品售价', trigger: 'blur' }
  ],
  description: [
    { required: true, message: '请输入商品描述', trigger: 'blur' },
    { max: 2000, message: '商品描述不能超过2000个字符', trigger: 'blur' }
  ],
  bargaining: [
    { required: true, message: '请选择是否允许议价', trigger: 'change' }
  ],
  stock: [
    { required: true, message: '请输入商品库存', trigger: 'blur' }
  ],
  conditionLevel: [
    { required: true, message: '请选择商品成色', trigger: 'change' }
  ]
}

// 检查图片格式和大小
function handleFileChange(uploadFile, uploadFiles) {
  const rawFile = uploadFile.raw

  if (!rawFile) return

  const allowedTypes = [
    'image/jpeg',
    'image/png',
    'image/webp'
  ]

  if (!allowedTypes.includes(rawFile.type)) {
    ElMessage.error('只允许上传 JPG、PNG 或 WEBP 图片')
    fileList.value = uploadFiles.filter(item => item.uid !== uploadFile.uid)
    return
  }

  if (rawFile.size > 5 * 1024 * 1024) {
    ElMessage.error('单张图片不能超过5MB')
    fileList.value = uploadFiles.filter(item => item.uid !== uploadFile.uid)
    return
  }

  fileList.value = uploadFiles
}

function handleFileRemove(uploadFile, uploadFiles) {
  fileList.value = uploadFiles
}

function handleExceed() {
  ElMessage.warning('最多只能上传9张图片')
}

// 提交商品
async function submitForm() {
  if (!formRef.value) return

  try {
    await formRef.value.validate()

    if (Number(form.price) > Number(form.originalPrice)) {
      ElMessage.warning('商品售价不能高于商品原价')
      return
    }

    const images = fileList.value
      .map(item => item.raw)
      .filter(Boolean)

    if (images.length === 0) {
      ElMessage.warning('请至少上传一张商品图片')
      return
    }

    if (images.length > 9) {
      ElMessage.warning('商品图片最多上传9张')
      return
    }

    const formData = new FormData()

    formData.append('productName', form.productName.trim())
    formData.append('category', form.category)
    formData.append('originalPrice', form.originalPrice)
    formData.append('price', form.price)
    formData.append('sizeInfo', form.sizeInfo || '')
    formData.append('description', form.description.trim())
    formData.append('bargaining', form.bargaining)
    formData.append('stock', form.stock)
    formData.append('conditionLevel', form.conditionLevel)

    images.forEach(image => {
      formData.append('images', image)
    })

    submitting.value = true

    await request({
      url: '/product/publish-with-images',
      method: 'post',
      data: formData
    })

    ElMessage.success('商品发布成功，已提交管理员审核')

    router.push('/merchant/products')
  } catch (error) {
    if (error?.response) {
      ElMessage.error(
        error.response.data?.message || '商品发布失败'
      )
    } else if (error !== false) {
      console.error('商品发布失败：', error)
    }
  } finally {
    submitting.value = false
  }
}

// 重置表单
function resetForm() {
  formRef.value?.resetFields()
  fileList.value = []
}

function goBack() {
  router.push('/merchant')
}

onBeforeUnmount(() => {
  // 页面离开时不保留上传文件列表
  fileList.value = []
})
</script>

<style scoped>
.publish-page {
  min-height: 100vh;
  padding: 28px;
  background: #f5f7fa;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 24px;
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

.publish-card {
  max-width: 1000px;
  border-radius: 10px;
}

.publish-form {
  max-width: 800px;
  padding: 20px 10px;
}

.upload-area {
  width: 100%;
}

.upload-tip {
  margin-top: 10px;
  color: #909399;
  font-size: 12px;
  line-height: 1.8;
}

.upload-tip p {
  margin: 0;
}

@media (max-width: 768px) {
  .publish-page {
    padding: 15px;
  }

  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .publish-form {
    padding: 10px 0;
  }
}
</style>
