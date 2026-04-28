<template>
  <div>
    <Header />
    
    <div class="page-container">
      <div class="profile-container">
        <div class="profile-sidebar">
          <div class="user-info-card">
            <div class="user-avatar">
              <el-avatar :size="80">
                <el-icon v-if="!userStore.userInfo.avatar" :size="40"><UserFilled /></el-icon>
                <img v-else :src="userStore.userInfo.avatar" />
              </el-avatar>
            </div>
            <div class="user-name">{{ userStore.userInfo.nickname || userStore.userInfo.username }}</div>
            <div class="user-username">@{{ userStore.userInfo.username }}</div>
          </div>
          
          <div class="stats-overview">
            <el-row :gutter="20">
              <el-col :span="8">
                <div class="stat-item">
                  <div class="stat-value">{{ stats.ratingCount || 0 }}</div>
                  <div class="stat-label">评分</div>
                </div>
              </el-col>
              <el-col :span="8">
                <div class="stat-item">
                  <div class="stat-value">{{ stats.commentCount || 0 }}</div>
                  <div class="stat-label">短评</div>
                </div>
              </el-col>
              <el-col :span="8">
                <div class="stat-item">
                  <div class="stat-value">{{ stats.favoriteCount || 0 }}</div>
                  <div class="stat-label">收藏</div>
                </div>
              </el-col>
            </el-row>
          </div>
        </div>
        
        <div class="profile-main">
          <el-tabs v-model="activeTab">
            <el-tab-pane label="基本信息" name="info">
              <el-form
                ref="profileFormRef"
                :model="profileForm"
                :rules="rules"
                label-width="80px"
                class="profile-form"
              >
                <el-form-item label="头像">
                  <el-upload
                    class="avatar-uploader"
                    :action="uploadAction"
                    :headers="uploadHeaders"
                    :show-file-list="false"
                    :on-success="handleAvatarSuccess"
                    :before-upload="beforeAvatarUpload"
                  >
                    <img v-if="profileForm.avatar" :src="profileForm.avatar" class="avatar" />
                    <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
                  </el-upload>
                </el-form-item>
                
                <el-form-item label="昵称" prop="nickname">
                  <el-input v-model="profileForm.nickname" placeholder="请输入昵称" />
                </el-form-item>
                
                <el-form-item label="邮箱" prop="email">
                  <el-input v-model="profileForm.email" placeholder="请输入邮箱" />
                </el-form-item>
                
                <el-form-item>
                  <el-button type="primary" @click="handleUpdateProfile" :loading="updating">
                    保存修改
                  </el-button>
                </el-form-item>
              </el-form>
            </el-tab-pane>
            
            <el-tab-pane label="评分历史" name="ratings">
              <div v-if="ratingsLoading" class="loading-container">
                <el-icon class="is-loading" :size="30"><Loading /></el-icon>
              </div>
              
              <div v-else-if="myRatings.length === 0" class="empty-state">
                暂无评分记录
              </div>
              
              <div v-else class="ratings-list">
                <div
                  v-for="rating in myRatings"
                  :key="rating.id"
                  class="rating-item"
                >
                  <div class="rating-header">
                    <div class="movie-info" @click="goToMovie(rating.movieId)">
                      <div class="movie-title">{{ rating.movieTitle || '电影' + rating.movieId }}</div>
                    </div>
                    <div class="rating-score">
                      <el-rate v-model="rating.score" :max="10" disabled show-text />
                    </div>
                  </div>
                  <div class="rating-time">
                    评分时间：{{ formatTime(rating.createTime) }}
                  </div>
                </div>
              </div>
              
              <el-pagination
                v-if="ratingsTotal > 0"
                class="pagination-center"
                background
                layout="prev, pager, next"
                :page-size="ratingsPageSize"
                :current-page="ratingsPageNum"
                :total="ratingsTotal"
                @current-change="handleRatingsPageChange"
              />
            </el-tab-pane>
            
            <el-tab-pane label="我的短评" name="comments">
              <div v-if="commentsLoading" class="loading-container">
                <el-icon class="is-loading" :size="30"><Loading /></el-icon>
              </div>
              
              <div v-else-if="myComments.length === 0" class="empty-state">
                暂无短评记录
              </div>
              
              <div v-else class="comments-list">
                <div
                  v-for="comment in myComments"
                  :key="comment.id"
                  class="comment-item"
                  @click="goToMovie(comment.movieId)"
                >
                  <div class="comment-header">
                    <div class="movie-title">{{ comment.movieTitle || '电影' + comment.movieId }}</div>
                    <div class="comment-time">{{ formatTime(comment.createTime) }}</div>
                  </div>
                  <div class="comment-content">{{ comment.content }}</div>
                  <div class="comment-footer">
                    <span class="likes">
                      <el-icon><GoodFilled /></el-icon>
                      {{ comment.likes || 0 }}
                    </span>
                  </div>
                </div>
              </div>
              
              <el-pagination
                v-if="commentsTotal > 0"
                class="pagination-center"
                background
                layout="prev, pager, next"
                :page-size="commentsPageSize"
                :current-page="commentsPageNum"
                :total="commentsTotal"
                @current-change="handleCommentsPageChange"
              />
            </el-tab-pane>
          </el-tabs>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { getUserStats } from '@/api/user'
import { getMyRatings } from '@/api/rating'
import { getMyComments } from '@/api/comment'
import { updateProfile } from '@/api/user'
import { uploadFile } from '@/api/file'
import Header from '@/components/Header.vue'

const router = useRouter()
const userStore = useUserStore()

const activeTab = ref('info')
const updating = ref(false)
const profileFormRef = ref(null)

const profileForm = reactive({
  nickname: '',
  email: '',
  avatar: ''
})

const rules = {
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
  ]
}

const stats = reactive({
  ratingCount: 0,
  commentCount: 0,
  favoriteCount: 0
})

const ratingsLoading = ref(false)
const myRatings = ref([])
const ratingsTotal = ref(0)
const ratingsPageNum = ref(1)
const ratingsPageSize = ref(10)

const commentsLoading = ref(false)
const myComments = ref([])
const commentsTotal = ref(0)
const commentsPageNum = ref(1)
const commentsPageSize = ref(10)

const uploadAction = computed(() => '/api/files/upload')
const uploadHeaders = computed(() => ({
  'Authorization': `Bearer ${localStorage.getItem('token')}`
}))

const formatTime = (time) => {
  if (!time) return ''
  return new Date(time).toLocaleString('zh-CN')
}

const fetchStats = async () => {
  try {
    const res = await getUserStats()
    if (res.code === 200) {
      Object.assign(stats, res.data)
    }
  } catch (error) {
    console.error('获取用户统计失败:', error)
  }
}

const fetchMyRatings = async () => {
  ratingsLoading.value = true
  try {
    const res = await getMyRatings({
      pageNum: ratingsPageNum.value,
      pageSize: ratingsPageSize.value
    })
    if (res.code === 200) {
      myRatings.value = res.data.records || []
      ratingsTotal.value = res.data.total || 0
    }
  } catch (error) {
    console.error('获取我的评分失败:', error)
  } finally {
    ratingsLoading.value = false
  }
}

const fetchMyComments = async () => {
  commentsLoading.value = true
  try {
    const res = await getMyComments({
      pageNum: commentsPageNum.value,
      pageSize: commentsPageSize.value
    })
    if (res.code === 200) {
      myComments.value = res.data.records || []
      commentsTotal.value = res.data.total || 0
    }
  } catch (error) {
    console.error('获取我的短评失败:', error)
  } finally {
    commentsLoading.value = false
  }
}

const handleUpdateProfile = async () => {
  const valid = await profileFormRef.value.validate().catch(() => false)
  if (!valid) return
  
  updating.value = true
  try {
    const res = await updateProfile({
      nickname: profileForm.nickname,
      email: profileForm.email,
      avatar: profileForm.avatar
    })
    if (res.code === 200) {
      ElMessage.success('更新成功')
      userStore.setUserInfo(res.data)
    }
  } catch (error) {
    console.error('更新个人信息失败:', error)
  } finally {
    updating.value = false
  }
}

const handleAvatarSuccess = (response) => {
  if (response.code === 200) {
    profileForm.avatar = response.data.url
  }
}

const beforeAvatarUpload = (file) => {
  const isJPG = file.type === 'image/jpeg' || file.type === 'image/png'
  const isLt2M = file.size / 1024 / 1024 < 2

  if (!isJPG) {
    ElMessage.error('上传图片只能是 JPG/PNG 格式!')
  }
  if (!isLt2M) {
    ElMessage.error('上传图片大小不能超过 2MB!')
  }
  return isJPG && isLt2M
}

const goToMovie = (movieId) => {
  router.push(`/movies/${movieId}`)
}

const handleRatingsPageChange = (page) => {
  ratingsPageNum.value = page
  fetchMyRatings()
}

const handleCommentsPageChange = (page) => {
  commentsPageNum.value = page
  fetchMyComments()
}

watch(
  activeTab,
  (newTab) => {
    if (newTab === 'ratings') {
      fetchMyRatings()
    } else if (newTab === 'comments') {
      fetchMyComments()
    }
  }
)

onMounted(() => {
  profileForm.nickname = userStore.userInfo.nickname || ''
  profileForm.email = userStore.userInfo.email || ''
  profileForm.avatar = userStore.userInfo.avatar || ''
  
  fetchStats()
})
</script>

<style scoped>
.profile-container {
  display: flex;
  gap: 30px;
}

.profile-sidebar {
  width: 300px;
  flex-shrink: 0;
}

.user-info-card {
  background: #fff;
  border-radius: 8px;
  padding: 30px 20px;
  text-align: center;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.user-avatar {
  margin-bottom: 15px;
}

.user-name {
  font-size: 18px;
  font-weight: 600;
  color: #333;
  margin-bottom: 5px;
}

.user-username {
  font-size: 14px;
  color: #909399;
}

.stats-overview {
  margin-top: 20px;
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.stat-item {
  text-align: center;
}

.stat-value {
  font-size: 24px;
  font-weight: 700;
  color: #409eff;
}

.stat-label {
  font-size: 12px;
  color: #909399;
  margin-top: 5px;
}

.profile-main {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.profile-form {
  max-width: 500px;
}

.ratings-list {
  .rating-item {
    padding: 20px 0;
    border-bottom: 1px solid #e4e7ed;
    
    &:last-child {
      border-bottom: none;
    }
  }
  
  .rating-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 10px;
  }
  
  .movie-info {
    cursor: pointer;
    
    &:hover {
      .movie-title {
        color: #409eff;
      }
    }
  }
  
  .movie-title {
    font-size: 16px;
    font-weight: 500;
    color: #333;
    transition: color 0.3s;
  }
  
  .rating-time {
    font-size: 12px;
    color: #909399;
  }
}

.comments-list {
  .comment-item {
    padding: 20px 0;
    border-bottom: 1px solid #e4e7ed;
    cursor: pointer;
    
    &:last-child {
      border-bottom: none;
    }
    
    &:hover {
      .movie-title {
        color: #409eff;
      }
    }
  }
  
  .comment-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 10px;
  }
  
  .movie-title {
    font-size: 16px;
    font-weight: 500;
    color: #333;
    transition: color 0.3s;
  }
  
  .comment-time {
    font-size: 12px;
    color: #909399;
  }
  
  .comment-content {
    font-size: 14px;
    color: #606266;
    line-height: 1.6;
    margin-bottom: 10px;
  }
  
  .comment-footer {
    display: flex;
    align-items: center;
  }
  
  .likes {
    display: flex;
    align-items: center;
    gap: 5px;
    font-size: 12px;
    color: #909399;
  }
}
</style>
