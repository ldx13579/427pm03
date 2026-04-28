<template>
  <div class="profile">
    <el-row :gutter="20">
      <el-col :span="8">
        <el-card class="info-card">
          <template #header>
            <h3>个人信息</h3>
          </template>
          <div class="avatar-section">
            <el-avatar :size="100" :src="user.avatar">
              <el-icon size="40"><User /></el-icon>
            </el-avatar>
            <el-button type="primary" size="small" style="margin-top: 15px">更换头像</el-button>
          </div>
          <div class="info-list">
            <div class="info-item">
              <span class="label">用户名：</span>
              <span class="value">{{ user.username }}</span>
            </div>
            <div class="info-item">
              <span class="label">邮箱：</span>
              <span class="value">{{ user.email }}</span>
            </div>
            <div class="info-item">
              <span class="label">角色：</span>
              <el-tag :type="user.role === 'ADMIN' ? 'danger' : 'primary'">
                {{ user.role === 'ADMIN' ? '管理员' : '普通用户' }}
              </el-tag>
            </div>
            <div class="info-item">
              <span class="label">注册时间：</span>
              <span class="value">{{ user.createdAt }}</span>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="16">
        <el-card class="edit-card">
          <template #header>
            <h3>修改个人信息</h3>
          </template>
          <el-form :model="editForm" :rules="editRules" ref="editFormRef" label-width="100px">
            <el-form-item label="用户名" prop="username">
              <el-input v-model="editForm.username" placeholder="请输入用户名" />
            </el-form-item>
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="editForm.email" placeholder="请输入邮箱" />
            </el-form-item>
            <el-form-item label="新密码">
              <el-input 
                v-model="editForm.newPassword" 
                type="password" 
                placeholder="不修改请留空" 
                show-password
              />
            </el-form-item>
            <el-form-item label="确认密码">
              <el-input 
                v-model="editForm.confirmPassword" 
                type="password" 
                placeholder="不修改请留空" 
                show-password
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="handleUpdate" :loading="loading">保存修改</el-button>
            </el-form-item>
          </el-form>
        </el-card>

        <el-card class="stats-card" style="margin-top: 20px">
          <template #header>
            <h3>我的统计</h3>
          </template>
          <el-row :gutter="20">
            <el-col :span="8">
              <div class="stat-item">
                <div class="stat-value">{{ stats.reviewCount }}</div>
                <div class="stat-label">评论数量</div>
              </div>
            </el-col>
            <el-col :span="8">
              <div class="stat-item">
                <div class="stat-value">{{ stats.favoriteCount }}</div>
                <div class="stat-label">收藏数量</div>
              </div>
            </el-col>
            <el-col :span="8">
              <div class="stat-item">
                <div class="stat-value">{{ stats.averageRating }}</div>
                <div class="stat-label">平均评分</div>
              </div>
            </el-col>
          </el-row>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { User } from '@element-plus/icons-vue'
import api from '../api'

const editFormRef = ref(null)
const loading = ref(false)

const user = ref({
  id: null,
  username: '',
  email: '',
  role: '',
  createdAt: '',
  avatar: ''
})

const stats = ref({
  reviewCount: 0,
  favoriteCount: 0,
  averageRating: 0
})

const editForm = reactive({
  username: '',
  email: '',
  newPassword: '',
  confirmPassword: ''
})

const validateConfirmPassword = (rule, value, callback) => {
  if (editForm.newPassword && value !== editForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const editRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ],
  confirmPassword: [
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

const currentUser = computed(() => {
  const userStr = localStorage.getItem('user')
  return userStr ? JSON.parse(userStr) : null
})

const fetchUserInfo = async () => {
  try {
    const data = await api.get('/users/me')
    user.value = data
    editForm.username = data.username
    editForm.email = data.email
    
    const reviews = await api.get(`/reviews/user/${data.id}`)
    stats.value.reviewCount = reviews.length
    
    if (reviews.length > 0) {
      const totalRating = reviews.reduce((sum, r) => sum + r.rating, 0)
      stats.value.averageRating = (totalRating / reviews.length).toFixed(1)
    }
  } catch (error) {
    console.error('获取用户信息失败:', error)
  }
}

const fetchFavorites = async () => {
  try {
    const data = await api.get('/favorites')
    stats.value.favoriteCount = data.length
  } catch (error) {
    console.error('获取收藏失败:', error)
  }
}

const handleUpdate = async () => {
  const valid = await editFormRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const updateData = {
      username: editForm.username,
      email: editForm.email
    }
    
    if (editForm.newPassword) {
      updateData.password = editForm.newPassword
    }

    await api.put('/users/me', updateData)
    
    const updatedUser = { ...currentUser.value }
    updatedUser.username = editForm.username
    localStorage.setItem('user', JSON.stringify(updatedUser))
    
    ElMessage.success('修改成功')
    fetchUserInfo()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '修改失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchUserInfo()
  fetchFavorites()
})
</script>

<style scoped>
.profile {
  padding: 20px 0;
}

.avatar-section {
  text-align: center;
  padding: 20px 0;
  border-bottom: 1px solid #ebeef5;
}

.info-list {
  padding: 20px 0;
}

.info-item {
  margin-bottom: 15px;
  font-size: 14px;
}

.info-item .label {
  color: #909399;
  margin-right: 10px;
}

.info-item .value {
  color: #303133;
}

.stats-card .stat-item {
  text-align: center;
  padding: 20px;
}

.stats-card .stat-value {
  font-size: 36px;
  font-weight: bold;
  color: #409eff;
}

.stats-card .stat-label {
  font-size: 14px;
  color: #909399;
  margin-top: 5px;
}
</style>
