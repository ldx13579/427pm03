<template>
  <div class="my-reviews">
    <el-card>
      <template #header>
        <h2>我的评论</h2>
      </template>
      
      <div v-if="reviews.length === 0">
        <el-empty description="暂无评论">
          <el-button type="primary" @click="goToMovies">去评价电影</el-button>
        </el-empty>
      </div>
      
      <div class="reviews-list" v-else>
        <div class="review-item" v-for="review in reviews" :key="review.id">
          <div class="review-movie" @click="goToMovie(review.movie.id)">
            <div class="movie-poster">
              <img :src="review.movie.poster || defaultPoster" :alt="review.movie.title" />
            </div>
            <div class="movie-info">
              <h3 class="movie-title">{{ review.movie.title }}</h3>
              <p class="movie-genre">{{ review.movie.genre || '未知类型' }}</p>
            </div>
          </div>
          <div class="review-content">
            <div class="review-header">
              <div class="review-rating">
                <el-rate v-model="review.rating" disabled :max="10" show-score text-color="#ff9900" />
              </div>
              <div class="review-time">{{ review.createdAt }}</div>
            </div>
            <div class="review-text" v-if="review.comment">
              {{ review.comment }}
            </div>
            <div class="review-actions">
              <el-button text type="primary" @click="editReview(review)">编辑</el-button>
              <el-button text type="danger" @click="deleteReview(review)">删除</el-button>
            </div>
          </div>
        </div>
      </div>
    </el-card>

    <el-dialog 
      title="编辑评论" 
      v-model="editDialogVisible"
      width="500px"
    >
      <el-form :model="editForm" label-width="80px">
        <el-form-item label="评分">
          <el-rate v-model="editForm.rating" :max="10" show-score text-color="#ff9900" />
        </el-form-item>
        <el-form-item label="评论">
          <el-input 
            v-model="editForm.comment" 
            type="textarea" 
            :rows="4" 
            placeholder="写下你的评价..."
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitEdit" :loading="submitting">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'

const router = useRouter()

const reviews = ref([])
const editDialogVisible = ref(false)
const editingReview = ref(null)
const submitting = ref(false)

const defaultPoster = 'https://picsum.photos/120/180'

const editForm = reactive({
  rating: 5,
  comment: ''
})

const fetchReviews = async () => {
  try {
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    if (user.id) {
      const data = await api.get(`/reviews/user/${user.id}`)
      reviews.value = data
    }
  } catch (error) {
    console.error('获取评论失败:', error)
  }
}

const goToMovie = (id) => {
  router.push(`/movies/${id}`)
}

const goToMovies = () => {
  router.push('/movies')
}

const editReview = (review) => {
  editingReview.value = review
  editForm.rating = review.rating
  editForm.comment = review.comment || ''
  editDialogVisible.value = true
}

const submitEdit = async () => {
  if (!editingReview.value) return

  submitting.value = true
  try {
    await api.put(`/reviews/${editingReview.value.id}`, editForm)
    ElMessage.success('评论更新成功')
    editDialogVisible.value = false
    fetchReviews()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '更新失败')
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
    fetchReviews()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

onMounted(() => {
  fetchReviews()
})
</script>

<style scoped>
.my-reviews {
  padding: 20px 0;
}

.reviews-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.review-item {
  display: flex;
  gap: 20px;
  padding: 20px;
  background: #f5f7fa;
  border-radius: 4px;
}

.review-movie {
  display: flex;
  gap: 15px;
  cursor: pointer;
  flex-shrink: 0;
}

.movie-poster {
  width: 80px;
  height: 120px;
  overflow: hidden;
  border-radius: 4px;
}

.movie-poster img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.movie-info {
  display: flex;
  flex-direction: column;
}

.movie-title {
  font-size: 16px;
  font-weight: 500;
  color: #303133;
  margin: 0 0 5px 0;
}

.movie-genre {
  font-size: 12px;
  color: #909399;
  margin: 0;
}

.review-content {
  flex: 1;
}

.review-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.review-time {
  font-size: 12px;
  color: #909399;
}

.review-text {
  color: #606266;
  line-height: 1.6;
  margin-bottom: 10px;
}

.review-actions {
  display: flex;
  gap: 10px;
}
</style>
