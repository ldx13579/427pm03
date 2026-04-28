<template>
  <div>
    <Header />
    
    <div class="page-container" v-loading="loading">
      <div v-if="movie.id" class="movie-detail-container">
        <div class="movie-header">
          <div class="movie-poster-large">
            <img
              :src="movie.poster || 'https://picsum.photos/300/420'"
              :alt="movie.title"
            />
          </div>
          
          <div class="movie-info-main">
            <h1 class="movie-title-large">{{ movie.title }}</h1>
            
            <div class="movie-rating-section">
              <div class="rating-display">
                <span class="rating-value">{{ movie.avgRating || '暂无' }}</span>
                <span class="rating-label">平均评分</span>
              </div>
              <div class="rating-count">
                {{ movie.ratingCount || 0 }} 人评价
              </div>
            </div>
            
            <div class="movie-meta">
              <div class="meta-item" v-if="movie.director">
                <span class="meta-label">导演：</span>
                <span class="meta-value">{{ movie.director }}</span>
              </div>
              <div class="meta-item" v-if="movie.actors">
                <span class="meta-label">主演：</span>
                <span class="meta-value">{{ movie.actors }}</span>
              </div>
              <div class="meta-item" v-if="movie.genre">
                <span class="meta-label">类型：</span>
                <span class="meta-value">{{ movie.genre }}</span>
              </div>
              <div class="meta-item" v-if="movie.region">
                <span class="meta-label">地区：</span>
                <span class="meta-value">{{ movie.region }}</span>
              </div>
              <div class="meta-item" v-if="movie.duration">
                <span class="meta-label">时长：</span>
                <span class="meta-value">{{ movie.duration }} 分钟</span>
              </div>
              <div class="meta-item" v-if="movie.releaseDate">
                <span class="meta-label">上映日期：</span>
                <span class="meta-value">{{ movie.releaseDate }}</span>
              </div>
            </div>
            
            <div class="movie-actions">
              <el-button
                :type="isFavorite ? 'danger' : 'primary'"
                :icon="isFavorite ? 'StarFilled' : 'Star'"
                @click="toggleFavorite"
                :disabled="!userStore.isLoggedIn"
              >
                {{ isFavorite ? '已收藏' : '收藏' }}
              </el-button>
              <el-button
                v-if="userStore.isLoggedIn"
                @click="showRatingDialog = true"
              >
                评分
              </el-button>
            </div>
          </div>
        </div>
        
        <div class="movie-description" v-if="movie.description">
          <h3>剧情简介</h3>
          <p>{{ movie.description }}</p>
        </div>
        
        <div class="movie-rating-chart" v-if="ratingDistribution.length > 0">
          <h3>评分分布</h3>
          <div ref="ratingChartRef" class="chart-container"></div>
        </div>
        
        <div class="my-rating" v-if="myRating">
          <h3>我的评分</h3>
          <div class="my-rating-info">
            <div class="rating-score">
              <el-rate
                v-model="myRating.score"
                :max="10"
                disabled
                show-text
                :texts="['1', '2', '3', '4', '5', '6', '7', '8', '9', '10']"
              />
            </div>
            <div class="rating-actions">
              <el-button type="primary" size="small" @click="showRatingDialog = true">
                修改评分
              </el-button>
              <el-button
                type="danger"
                size="small"
                @click="handleDeleteRating"
              >
                删除评分
              </el-button>
            </div>
          </div>
        </div>
        
        <div class="comments-section">
          <div class="section-header">
            <h3>短评</h3>
            <span class="comment-count">({{ commentsTotal }} 条)</span>
          </div>
          
          <div class="comment-form" v-if="userStore.isLoggedIn">
            <el-input
              v-model="newComment"
              type="textarea"
              :rows="3"
              placeholder="写下你的短评..."
              maxlength="500"
              show-word-limit
            />
            <div class="comment-form-actions">
              <el-button type="primary" @click="handleAddComment" :loading="commentSubmitting">
                发布
              </el-button>
            </div>
          </div>
          
          <div class="comment-login-tip" v-else>
            <el-text>请先</el-text>
            <router-link to="/login" class="login-link">登录</router-link>
            <el-text>后发表短评</el-text>
          </div>
          
          <div class="comment-list">
            <div
              v-for="comment in comments"
              :key="comment.id"
              class="comment-item"
            >
              <div class="comment-user">
                <el-avatar :size="36">
                  <el-icon><UserFilled /></el-icon>
                </el-avatar>
                <div class="user-info">
                  <span class="username">用户{{ comment.userId }}</span>
                  <span class="comment-time">{{ formatTime(comment.createTime) }}</span>
                </div>
              </div>
              <div class="comment-content">{{ comment.content }}</div>
              <div class="comment-footer">
                <el-button
                  type="text"
                  size="small"
                  @click="handleLikeComment(comment)"
                >
                  <el-icon><GoodFilled /></el-icon>
                  {{ comment.likes || 0 }}
                </el-button>
              </div>
            </div>
            
            <div v-if="comments.length === 0 && !commentsLoading" class="empty-state">
              暂无短评，快来发表第一条吧~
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
        </div>
      </div>
      
      <div v-else-if="!loading" class="empty-state">
        <el-icon :size="60" color="#c0c4cc"><Box /></el-icon>
        <p style="margin-top: 15px; font-size: 16px">电影不存在</p>
      </div>
    </div>
    
    <el-dialog
      v-model="showRatingDialog"
      title="评分"
      width="400px"
    >
      <div class="rating-dialog-content">
        <el-rate
          v-model="ratingForm.score"
          :max="10"
          show-text
          :texts="['1', '2', '3', '4', '5', '6', '7', '8', '9', '10']"
        />
      </div>
      <template #footer>
        <el-button @click="showRatingDialog = false">取消</el-button>
        <el-button type="primary" @click="handleSubmitRating" :loading="ratingSubmitting">
          确认
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as echarts from 'echarts'
import { useUserStore } from '@/store/user'
import { getMovieDetail, getRatingDistribution } from '@/api/movie'
import { submitRating, deleteRating, getMyRatingByMovie } from '@/api/rating'
import { addComment, getCommentsByMovie, likeComment } from '@/api/comment'
import { toggleFavorite, checkFavorite } from '@/api/user'
import Header from '@/components/Header.vue'

const route = useRoute()
const userStore = useUserStore()

const loading = ref(false)
const movie = ref({})
const ratingDistribution = ref([])
const myRating = ref(null)
const isFavorite = ref(false)

const comments = ref([])
const commentsTotal = ref(0)
const commentsPageNum = ref(1)
const commentsPageSize = ref(10)
const commentsLoading = ref(false)
const newComment = ref('')
const commentSubmitting = ref(false)

const showRatingDialog = ref(false)
const ratingSubmitting = ref(false)
const ratingForm = reactive({
  score: 5
})

const ratingChartRef = ref(null)
let ratingChart = null

const movieId = computed(() => route.params.id)

const formatTime = (time) => {
  if (!time) return ''
  return new Date(time).toLocaleString('zh-CN')
}

const fetchMovieDetail = async () => {
  loading.value = true
  try {
    const res = await getMovieDetail(movieId.value)
    if (res.code === 200) {
      movie.value = res.data
    }
  } catch (error) {
    console.error('获取电影详情失败:', error)
  } finally {
    loading.value = false
  }
}

const fetchRatingDistribution = async () => {
  try {
    const res = await getRatingDistribution(movieId.value)
    if (res.code === 200) {
      ratingDistribution.value = res.data
      nextTick(() => {
        renderRatingChart()
      })
    }
  } catch (error) {
    console.error('获取评分分布失败:', error)
  }
}

const fetchMyRating = async () => {
  if (!userStore.isLoggedIn) return
  
  try {
    const res = await getMyRatingByMovie(movieId.value)
    if (res.code === 200 && res.data) {
      myRating.value = res.data
      ratingForm.score = res.data.score
    }
  } catch (error) {
    console.error('获取我的评分失败:', error)
  }
}

const fetchIsFavorite = async () => {
  if (!userStore.isLoggedIn) return
  
  try {
    const res = await checkFavorite(movieId.value)
    if (res.code === 200) {
      isFavorite.value = res.data.isFavorite
    }
  } catch (error) {
    console.error('检查收藏状态失败:', error)
  }
}

const fetchComments = async () => {
  commentsLoading.value = true
  try {
    const res = await getCommentsByMovie(movieId.value, {
      pageNum: commentsPageNum.value,
      pageSize: commentsPageSize.value
    })
    if (res.code === 200) {
      comments.value = res.data.records || []
      commentsTotal.value = res.data.total || 0
    }
  } catch (error) {
    console.error('获取短评列表失败:', error)
  } finally {
    commentsLoading.value = false
  }
}

const renderRatingChart = () => {
  if (!ratingChartRef.value) return
  
  if (ratingChart) {
    ratingChart.dispose()
  }
  
  ratingChart = echarts.init(ratingChartRef.value)
  
  const data = ratingDistribution.value.map(item => ({
    score: item.score,
    count: item.count
  }))
  
  const option = {
    tooltip: {
      trigger: 'axis',
      formatter: '{b}分: {c}人'
    },
    xAxis: {
      type: 'category',
      data: data.map(d => d.score + '分'),
      axisLabel: {
        interval: 0
      }
    },
    yAxis: {
      type: 'value',
      name: '人数'
    },
    series: [
      {
        data: data.map(d => d.count),
        type: 'bar',
        itemStyle: {
          color: '#409eff'
        }
      }
    ]
  }
  
  ratingChart.setOption(option)
}

const toggleFavorite = async () => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  
  try {
    const res = await toggleFavorite(movieId.value)
    if (res.code === 200) {
      isFavorite.value = res.data.isFavorite
      ElMessage.success(isFavorite.value ? '已收藏' : '已取消收藏')
    }
  } catch (error) {
    console.error('切换收藏状态失败:', error)
  }
}

const handleSubmitRating = async () => {
  ratingSubmitting.value = true
  try {
    const res = await submitRating({
      movieId: movieId.value,
      score: ratingForm.score
    })
    if (res.code === 200) {
      ElMessage.success('评分成功')
      showRatingDialog.value = false
      fetchMyRating()
      fetchMovieDetail()
      fetchRatingDistribution()
    }
  } catch (error) {
    console.error('提交评分失败:', error)
  } finally {
    ratingSubmitting.value = false
  }
}

const handleDeleteRating = async () => {
  try {
    await ElMessageBox.confirm('确定要删除该评分吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    const res = await deleteRating(myRating.value.id)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      myRating.value = null
      ratingForm.score = 5
      fetchMovieDetail()
      fetchRatingDistribution()
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除评分失败:', error)
    }
  }
}

const handleAddComment = async () => {
  if (!newComment.value.trim()) {
    ElMessage.warning('请输入短评内容')
    return
  }
  
  commentSubmitting.value = true
  try {
    const res = await addComment({
      movieId: movieId.value,
      content: newComment.value.trim()
    })
    if (res.code === 200) {
      ElMessage.success('发布成功')
      newComment.value = ''
      commentsPageNum.value = 1
      fetchComments()
    }
  } catch (error) {
    console.error('发布短评失败:', error)
  } finally {
    commentSubmitting.value = false
  }
}

const handleLikeComment = async (comment) => {
  try {
    const res = await likeComment(comment.id)
    if (res.code === 200) {
      comment.likes = (comment.likes || 0) + 1
    }
  } catch (error) {
    console.error('点赞失败:', error)
  }
}

const handleCommentsPageChange = (page) => {
  commentsPageNum.value = page
  fetchComments()
}

const handleResize = () => {
  if (ratingChart) {
    ratingChart.resize()
  }
}

onMounted(() => {
  fetchMovieDetail()
  fetchRatingDistribution()
  fetchMyRating()
  fetchIsFavorite()
  fetchComments()
  
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  if (ratingChart) {
    ratingChart.dispose()
  }
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
.movie-detail-container {
  background: #fff;
  border-radius: 8px;
  padding: 30px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.movie-header {
  display: flex;
  gap: 40px;
}

.movie-poster-large {
  width: 300px;
  flex-shrink: 0;
  
  img {
    width: 100%;
    height: 420px;
    object-fit: cover;
    border-radius: 8px;
    box-shadow: 0 4px 20px rgba(0, 0, 0, 0.15);
  }
}

.movie-info-main {
  flex: 1;
}

.movie-title-large {
  font-size: 28px;
  font-weight: 700;
  color: #333;
  margin: 0 0 20px 0;
}

.movie-rating-section {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 25px;
  padding: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 8px;
}

.rating-display {
  display: flex;
  flex-direction: column;
  align-items: center;
  
  .rating-value {
    font-size: 36px;
    font-weight: 700;
    color: #fff;
  }
  
  .rating-label {
    font-size: 14px;
    color: rgba(255, 255, 255, 0.8);
    margin-top: 5px;
  }
}

.rating-count {
  font-size: 16px;
  color: rgba(255, 255, 255, 0.9);
}

.movie-meta {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 25px;
}

.meta-item {
  display: flex;
  gap: 8px;
}

.meta-label {
  font-size: 14px;
  color: #909399;
  width: 60px;
  flex-shrink: 0;
}

.meta-value {
  font-size: 14px;
  color: #333;
  flex: 1;
}

.movie-actions {
  display: flex;
  gap: 12px;
}

.movie-description {
  margin-top: 40px;
  padding-top: 30px;
  border-top: 1px solid #e4e7ed;
  
  h3 {
    font-size: 18px;
    font-weight: 600;
    color: #333;
    margin: 0 0 15px 0;
  }
  
  p {
    font-size: 14px;
    color: #606266;
    line-height: 1.8;
    margin: 0;
  }
}

.movie-rating-chart {
  margin-top: 40px;
  padding-top: 30px;
  border-top: 1px solid #e4e7ed;
  
  h3 {
    font-size: 18px;
    font-weight: 600;
    color: #333;
    margin: 0 0 20px 0;
  }
}

.my-rating {
  margin-top: 40px;
  padding-top: 30px;
  border-top: 1px solid #e4e7ed;
  
  h3 {
    font-size: 18px;
    font-weight: 600;
    color: #333;
    margin: 0 0 15px 0;
  }
}

.my-rating-info {
  display: flex;
  align-items: center;
  gap: 20px;
}

.rating-actions {
  display: flex;
  gap: 10px;
}

.comments-section {
  margin-top: 40px;
  padding-top: 30px;
  border-top: 1px solid #e4e7ed;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 20px;
  
  h3 {
    font-size: 18px;
    font-weight: 600;
    color: #333;
    margin: 0;
  }
  
  .comment-count {
    font-size: 14px;
    color: #909399;
  }
}

.comment-form {
  margin-bottom: 30px;
  
  .comment-form-actions {
    display: flex;
    justify-content: flex-end;
    margin-top: 15px;
  }
}

.comment-login-tip {
  margin-bottom: 30px;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 4px;
  text-align: center;
  font-size: 14px;
  
  .login-link {
    color: #409eff;
    margin: 0 5px;
    
    &:hover {
      text-decoration: underline;
    }
  }
}

.comment-list {
  .comment-item {
    padding: 20px 0;
    border-bottom: 1px solid #e4e7ed;
    
    &:last-child {
      border-bottom: none;
    }
  }
  
  .comment-user {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 10px;
    
    .user-info {
      display: flex;
      flex-direction: column;
      gap: 3px;
      
      .username {
        font-size: 14px;
        font-weight: 500;
        color: #333;
      }
      
      .comment-time {
        font-size: 12px;
        color: #909399;
      }
    }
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
    gap: 10px;
  }
}

.rating-dialog-content {
  display: flex;
  justify-content: center;
  padding: 20px 0;
}
</style>
