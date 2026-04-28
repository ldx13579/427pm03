<template>
  <div class="movie-detail" v-if="movie">
    <el-row :gutter="40">
      <el-col :span="8">
        <el-card class="poster-card">
          <div class="movie-poster">
            <img :src="movie.poster || defaultPoster" :alt="movie.title" />
          </div>
        </el-card>
      </el-col>
      <el-col :span="16">
        <el-card class="info-card">
          <div class="movie-header">
            <h1 class="movie-title">{{ movie.title }}</h1>
            <div class="movie-actions">
              <el-button 
                type="primary" 
                :icon="isFavorite ? 'Star' : 'StarFilled'"
                @click="toggleFavorite"
                v-if="isLoggedIn"
              >
                {{ isFavorite ? '已收藏' : '收藏' }}
              </el-button>
              <el-button type="warning" @click="openReviewDialog" v-if="isLoggedIn">
                写评论
              </el-button>
            </div>
          </div>
          
          <div class="movie-rating-section">
            <div class="rating-display">
              <span class="rating-value">{{ movie.averageRating || '暂无' }}</span>
              <span class="rating-label">平均评分</span>
            </div>
            <div class="rating-info">
              <el-rate v-model="movie.averageRating" disabled :max="10" show-score text-color="#ff9900" />
              <p>{{ movie.ratingCount }}人评价 | {{ movie.viewCount }}人看过</p>
            </div>
          </div>

          <div class="movie-meta">
            <div class="meta-item">
              <span class="meta-label">导演：</span>
              <span class="meta-value">{{ movie.director || '未知' }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-label">主演：</span>
              <span class="meta-value">{{ movie.actors || '未知' }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-label">类型：</span>
              <span class="meta-value">{{ movie.genre || '未知' }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-label">地区：</span>
              <span class="meta-value">{{ movie.region || '未知' }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-label">上映日期：</span>
              <span class="meta-value">{{ movie.releaseDate || '未知' }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-label">片长：</span>
              <span class="meta-value">{{ movie.duration ? movie.duration + '分钟' : '未知' }}</span>
            </div>
          </div>

          <div class="movie-description">
            <h3>剧情简介</h3>
            <p>{{ movie.description || '暂无简介' }}</p>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <div class="reviews-section">
      <el-card>
        <template #header>
          <div class="reviews-header">
            <h3>短评 ({{ reviews.length }})</h3>
          </div>
        </template>
        
        <div class="reviews-list">
          <el-empty v-if="reviews.length === 0" description="暂无短评" />
          
          <div class="review-item" v-for="review in reviews" :key="review.id">
            <div class="review-header">
              <div class="review-user">
                <el-avatar :size="40">
                  <el-icon><User /></el-icon>
                </el-avatar>
                <div class="user-info">
                  <span class="username">{{ review.user?.username || '匿名用户' }}</span>
                  <span class="review-time">{{ review.createdAt }}</span>
                </div>
              </div>
              <div class="review-actions" v-if="isMyReview(review)">
                <el-button text type="primary" @click="editReview(review)">编辑</el-button>
                <el-button text type="danger" @click="deleteReview(review)">删除</el-button>
              </div>
            </div>
            <div class="review-rating">
              <el-rate v-model="review.rating" disabled :max="10" />
            </div>
            <div class="review-content" v-if="review.comment">
              {{ review.comment }}
            </div>
          </div>
        </div>
      </el-card>
    </div>

    <el-dialog 
      :title="editingReview ? '编辑评论' : '写评论'" 
      v-model="reviewDialogVisible"
      width="500px"
    >
      <el-form :model="reviewForm" label-width="80px">
        <el-form-item label="评分">
          <el-rate v-model="reviewForm.rating" :max="10" show-score text-color="#ff9900" />
        </el-form-item>
        <el-form-item label="评论">
          <el-input 
            v-model="reviewForm.comment" 
            type="textarea" 
            :rows="4" 
            placeholder="写下你的评价..."
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReview" :loading="submitting">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { User } from '@element-plus/icons-vue'
import api from '../api'

const route = useRoute()
const router = useRouter()

const movie = ref(null)
const reviews = ref([])
const isFavorite = ref(false)
const reviewDialogVisible = ref(false)
const editingReview = ref(null)
const submitting = ref(false)

const defaultPoster = 'https://picsum.photos/300/450'

const isLoggedIn = computed(() => !!localStorage.getItem('token'))
const currentUser = computed(() => {
  const user = localStorage.getItem('user')
  return user ? JSON.parse(user) : null
})

const reviewForm = reactive({
  rating: 5,
  comment: ''
})

const fetchMovie = async () => {
  const movieId = route.params.id
  try {
    const data = await api.get(`/movies/${movieId}`)
    movie.value = data
  } catch (error) {
    ElMessage.error('电影不存在')
    router.push('/movies')
  }
}

const fetchReviews = async () => {
  const movieId = route.params.id
  try {
    const data = await api.get(`/reviews/movie/${movieId}`)
    reviews.value = data
  } catch (error) {
    console.error('获取评论失败:', error)
  }
}

const checkFavorite = async () => {
  if (!isLoggedIn.value) return
  
  const movieId = route.params.id
  try {
    const data = await api.get(`/favorites/check/${movieId}`)
    isFavorite.value = data.isFavorite
  } catch (error) {
    console.error('检查收藏状态失败:', error)
  }
}

const toggleFavorite = async () => {
  if (!isLoggedIn.value) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }

  const movieId = route.params.id
  try {
    if (isFavorite.value) {
      await api.delete(`/favorites/movie/${movieId}`)
      isFavorite.value = false
      ElMessage.success('已取消收藏')
    } else {
      await api.post(`/favorites/movie/${movieId}`)
      isFavorite.value = true
      ElMessage.success('收藏成功')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '操作失败')
  }
}

const openReviewDialog = () => {
  editingReview.value = null
  reviewForm.rating = 5
  reviewForm.comment = ''
  reviewDialogVisible.value = true
}

const editReview = (review) => {
  editingReview.value = review
  reviewForm.rating = review.rating
  reviewForm.comment = review.comment || ''
  reviewDialogVisible.value = true
}

const isMyReview = (review) => {
  if (!currentUser.value) return false
  return review.user?.id === currentUser.value.id
}

const submitReview = async () => {
  const movieId = route.params.id
  
  submitting.value = true
  try {
    if (editingReview.value) {
      await api.put(`/reviews/${editingReview.value.id}`, reviewForm)
      ElMessage.success('评论更新成功')
    } else {
      await api.post(`/reviews/movie/${movieId}`, reviewForm)
      ElMessage.success('评论提交成功')
    }
    reviewDialogVisible.value = false
    fetchMovie()
    fetchReviews()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '提交失败')
  } finally {
    submitting.value = false
  }
}

const deleteReview = async (review) => {
  try {
    await ElMessageBox.confirm('确定要删除这条评论吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    await api.delete(`/reviews/${review.id}`)
    ElMessage.success('删除成功')
    fetchMovie()
    fetchReviews()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

onMounted(() => {
  fetchMovie()
  fetchReviews()
  checkFavorite()
})
</script>

<style scoped>
.movie-detail {
  padding: 20px 0;
}

.poster-card {
  height: 100%;
}

.movie-poster {
  height: 450px;
  overflow: hidden;
}

.movie-poster img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.info-card {
  height: 100%;
}

.movie-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 20px;
}

.movie-title {
  font-size: 28px;
  color: #303133;
  margin: 0;
}

.movie-actions {
  display: flex;
  gap: 10px;
}

.movie-rating-section {
  display: flex;
  align-items: center;
  background: #f5f7fa;
  padding: 20px;
  border-radius: 4px;
  margin-bottom: 20px;
}

.rating-display {
  margin-right: 40px;
  text-align: center;
}

.rating-value {
  font-size: 48px;
  font-weight: bold;
  color: #ff9900;
}

.rating-label {
  display: block;
  color: #909399;
  font-size: 14px;
}

.rating-info p {
  margin: 10px 0 0 0;
  color: #606266;
  font-size: 14px;
}

.movie-meta {
  margin-bottom: 20px;
}

.meta-item {
  margin-bottom: 8px;
  font-size: 14px;
}

.meta-label {
  color: #909399;
}

.meta-value {
  color: #303133;
}

.movie-description h3 {
  font-size: 16px;
  color: #303133;
  margin-bottom: 10px;
}

.movie-description p {
  color: #606266;
  line-height: 1.8;
}

.reviews-section {
  margin-top: 30px;
}

.reviews-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.reviews-header h3 {
  margin: 0;
  font-size: 18px;
  color: #303133;
}

.review-item {
  padding: 20px 0;
  border-bottom: 1px solid #ebeef5;
}

.review-item:last-child {
  border-bottom: none;
}

.review-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.review-user {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-info {
  display: flex;
  flex-direction: column;
}

.username {
  font-weight: 500;
  color: #303133;
}

.review-time {
  font-size: 12px;
  color: #909399;
}

.review-actions {
  display: flex;
  gap: 10px;
}

.review-rating {
  margin-bottom: 10px;
}

.review-content {
  color: #606266;
  line-height: 1.6;
}
</style>
