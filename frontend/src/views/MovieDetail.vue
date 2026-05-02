<template>
  <div>
    <Header />
    
    <div class="page-container" v-loading="loading">
      <div v-if="movie.id" class="movie-detail-container">
        <div class="movie-main-content">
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
                <div v-if="trustRatingInfo.hasFiltered" class="trust-rating-badge">
                  <el-tooltip
                    :content="`经异常过滤后的可信评分: ${trustRatingInfo.trustRating}分，共${trustRatingInfo.trustRatingCount}人`"
                    placement="top"
                  >
                    <el-tag type="warning">
                      <el-icon><Shield /></el-icon>
                      可信评分
                    </el-tag>
                  </el-tooltip>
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
          
          <div class="sentiment-section" v-if="sentimentStats.total > 0">
            <h3>观众情绪分析</h3>
            <div class="sentiment-summary">
              <el-row :gutter="20">
                <el-col :span="6">
                  <div class="sentiment-card positive">
                    <div class="sentiment-value">{{ sentimentStats.positiveCount }}</div>
                    <div class="sentiment-label">正面评价</div>
                  </div>
                </el-col>
                <el-col :span="6">
                  <div class="sentiment-card neutral">
                    <div class="sentiment-value">{{ sentimentStats.neutralCount }}</div>
                    <div class="sentiment-label">中性评价</div>
                  </div>
                </el-col>
                <el-col :span="6">
                  <div class="sentiment-card negative">
                    <div class="sentiment-value">{{ sentimentStats.negativeCount }}</div>
                    <div class="sentiment-label">负面评价</div>
                  </div>
                </el-col>
                <el-col :span="6">
                  <div class="sentiment-card avg">
                    <div class="sentiment-value">{{ sentimentStats.avgSentiment?.toFixed(2) || '0.50' }}</div>
                    <div class="sentiment-label">平均情绪值</div>
                  </div>
                </el-col>
              </el-row>
            </div>
            
            <div class="sentiment-curve">
              <h4>情绪波动曲线</h4>
              <div ref="sentimentChartRef" class="chart-container-small"></div>
            </div>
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
              <div class="comment-form-header">
                <span>发表短评</span>
                <el-checkbox v-model="markAsSpoiler">
                  <el-icon><Warning /></el-icon>
                  标记为剧透
                </el-checkbox>
              </div>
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
                  <div class="comment-tags" v-if="comment.isSpoiler === 1 || comment.reportCount > 0">
                    <el-tag v-if="comment.isSpoiler === 1" type="warning" size="small" effect="dark">
                      <el-icon><Warning /></el-icon>
                      剧透
                    </el-tag>
                    <el-tag v-if="comment.reportCount > 0" type="danger" size="small" effect="light">
                      被举报{{ comment.reportCount }}次
                    </el-tag>
                  </div>
                </div>
                
                <div class="comment-content-wrapper" v-if="comment.isSpoiler === 1 && !comment.expanded">
                  <div class="spoiler-warning">
                    <el-icon><Warning /></el-icon>
                    <span>此短评含剧透，点击展开查看</span>
                    <el-button type="primary" link size="small" @click="toggleSpoiler(comment)">
                      展开
                    </el-button>
                  </div>
                </div>
                
                <div class="comment-content" v-else>
                  {{ comment.content }}
                </div>
                
                <div class="comment-footer">
                  <el-button
                    type="text"
                    size="small"
                    @click="handleLikeComment(comment)"
                  >
                    <el-icon><GoodFilled /></el-icon>
                    {{ comment.likes || 0 }}
                  </el-button>
                  
                  <el-dropdown trigger="click" v-if="userStore.isLoggedIn">
                    <span class="more-actions">
                      <el-icon><MoreFilled /></el-icon>
                    </span>
                    <template #dropdown>
                      <el-dropdown-menu>
                        <el-dropdown-item v-if="comment.userId === userStore.userInfo.id" @click="toggleOwnSpoiler(comment)">
                          {{ comment.isSpoiler === 1 ? '取消剧透标记' : '标记为剧透' }}
                        </el-dropdown-item>
                        <el-dropdown-item v-if="comment.userId !== userStore.userInfo.id" @click="showReportDialog(comment)">
                          举报剧透
                        </el-dropdown-item>
                      </el-dropdown-menu>
                    </template>
                  </el-dropdown>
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
        
        <div class="movie-sidebar">
          <div class="sidebar-section celebrity-section" v-if="celebrities.length > 0">
            <h4 class="sidebar-title">
              <el-icon><Trophy /></el-icon>
              主创影响力
            </h4>
            <div class="celebrity-list">
              <div
                v-for="celeb in celebrities"
                :key="celeb.name + celeb.type"
                class="celebrity-item"
              >
                <div class="celebrity-header">
                  <span class="celebrity-name">{{ celeb.name }}</span>
                  <el-tag size="small" :type="celeb.type === 'DIRECTOR' ? 'primary' : 'success'">
                    {{ celeb.type === 'DIRECTOR' ? '导演' : '演员' }}
                  </el-tag>
                </div>
                <div class="celebrity-stats">
                  <div class="stat-item">
                    <span class="stat-value">{{ celeb.avgRating || 'N/A' }}</span>
                    <span class="stat-label">平均评分</span>
                  </div>
                  <div class="stat-item">
                    <span class="stat-value">{{ celeb.movieCount || 0 }}</span>
                    <span class="stat-label">参与作品</span>
                  </div>
                  <div class="stat-item">
                    <span class="stat-value">{{ celeb.influenceScore?.toFixed(2) || '0.00' }}</span>
                    <span class="stat-label">影响力</span>
                  </div>
                </div>
                <el-progress
                  :percentage="Math.round((celeb.influenceScore || 0) * 100)"
                  :stroke-width="4"
                  :color="getInfluenceColor(celeb.influenceScore)"
                />
              </div>
            </div>
          </div>
          
          <div class="sidebar-section trust-rating-section">
            <h4 class="sidebar-title">
              <el-icon><Shield /></el-icon>
              可信评分
            </h4>
            <div class="trust-rating-info">
              <div class="trust-rating-value">
                <span class="value">{{ trustRatingInfo.trustRating || movie.avgRating || '暂无' }}</span>
                <span class="unit">分</span>
              </div>
              <div class="trust-rating-desc">
                基于 {{ trustRatingInfo.trustRatingCount || movie.ratingCount || 0 }} 条可信评价
              </div>
              <div v-if="trustRatingInfo.hasFiltered" class="filter-info">
                <el-tag type="warning" effect="light" size="small">
                  已过滤 {{ trustRatingInfo.anomalyCount || 0 }} 条异常评分
                </el-tag>
              </div>
              <div class="rating-comparison" v-if="trustRatingInfo.diff && Math.abs(trustRatingInfo.diff) > 0">
                <span class="comparison-label">与原始评分差异：</span>
                <el-tag :type="trustRatingInfo.diff > 0 ? 'success' : 'danger'" size="small">
                  {{ trustRatingInfo.diff > 0 ? '+' : '' }}{{ trustRatingInfo.diff }}
                </el-tag>
              </div>
            </div>
          </div>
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
    
    <el-dialog
      v-model="showReport"
      title="举报剧透"
      width="400px"
    >
      <el-form :model="reportForm" label-width="80px">
        <el-form-item label="举报原因" required>
          <el-radio-group v-model="reportForm.reason">
            <el-radio label="恶意剧透">恶意剧透</el-radio>
            <el-radio label="不当内容">不当内容</el-radio>
            <el-radio label="其他">其他</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="详细说明">
          <el-input
            v-model="reportForm.description"
            type="textarea"
            :rows="3"
            placeholder="请详细说明举报理由（可选）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showReport = false">取消</el-button>
        <el-button type="primary" @click="submitReport" :loading="reportSubmitting">
          提交举报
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
import { addComment, getCommentsByMovie, likeComment, toggleLike } from '@/api/comment'
import { toggleFavorite, checkFavorite } from '@/api/user'
import { markAsSpoiler, unmarkAsSpoiler, reportComment } from '@/api/spoiler'
import { getTrustRatingInfo } from '@/api/trustRating'
import { getMovieCelebrities } from '@/api/celebrity'
import { getMovieSentimentCurve, getMovieSentimentStats } from '@/api/sentiment'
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
const markAsSpoiler = ref(false)

const showRatingDialog = ref(false)
const ratingSubmitting = ref(false)
const ratingForm = reactive({
  score: 5
})

const showReport = ref(false)
const reportSubmitting = ref(false)
const currentReportComment = ref(null)
const reportForm = reactive({
  reason: '',
  description: ''
})

const trustRatingInfo = ref({
  trustRating: null,
  trustRatingCount: 0,
  originalAvgRating: null,
  originalRatingCount: 0,
  anomalyCount: 0,
  hasFiltered: false,
  diff: null
})

const celebrities = ref([])

const sentimentStats = ref({
  total: 0,
  avgSentiment: 0.5,
  positiveCount: 0,
  neutralCount: 0,
  negativeCount: 0
})
const sentimentCurve = ref([])

const ratingChartRef = ref(null)
const sentimentChartRef = ref(null)
let ratingChart = null
let sentimentChart = null

const movieId = computed(() => route.params.id)

const formatTime = (time) => {
  if (!time) return ''
  return new Date(time).toLocaleString('zh-CN')
}

const getInfluenceColor = (score) => {
  if (score >= 0.7) return '#67c23a'
  if (score >= 0.5) return '#409eff'
  if (score >= 0.3) return '#e6a23c'
  return '#909399'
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

const fetchTrustRating = async () => {
  try {
    const res = await getTrustRatingInfo(movieId.value)
    if (res.code === 200) {
      trustRatingInfo.value = res.data
    }
  } catch (error) {
    console.error('获取可信评分失败:', error)
  }
}

const fetchCelebrities = async () => {
  if (!movie.value.director && !movie.value.actors) return
  
  try {
    const res = await getMovieCelebrities(movie.value.director, movie.value.actors)
    if (res.code === 200) {
      celebrities.value = res.data.slice(0, 5)
    }
  } catch (error) {
    console.error('获取主创影响力失败:', error)
  }
}

const fetchSentimentData = async () => {
  try {
    const [statsRes, curveRes] = await Promise.all([
      getMovieSentimentStats(movieId.value),
      getMovieSentimentCurve(movieId.value)
    ])
    
    if (statsRes.code === 200) {
      sentimentStats.value = statsRes.data
    }
    
    if (curveRes.code === 200) {
      sentimentCurve.value = curveRes.data
      nextTick(() => {
        renderSentimentChart()
      })
    }
  } catch (error) {
    console.error('获取情绪数据失败:', error)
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
      const commentList = res.data.records || []
      comments.value = commentList.map(c => ({
        ...c,
        expanded: false
      }))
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

const renderSentimentChart = () => {
  if (!sentimentChartRef.value || sentimentCurve.value.length === 0) return
  
  if (sentimentChart) {
    sentimentChart.dispose()
  }
  
  sentimentChart = echarts.init(sentimentChartRef.value)
  
  const data = sentimentCurve.value.map((item, index) => ({
    index: item.index || index + 1,
    sentiment: item.sentiment
  }))
  
  const option = {
    tooltip: {
      trigger: 'axis',
      formatter: (params) => {
        const p = params[0]
        const sentiment = p.value
        let label = '中性'
        if (sentiment >= 0.55) label = '正面'
        else if (sentiment <= 0.45) label = '负面'
        return `第${p.dataIndex + 1}条评价<br/>情绪值: ${sentiment.toFixed(2)} (${label})`
      }
    },
    xAxis: {
      type: 'category',
      data: data.map((_, i) => i + 1),
      name: '评价序号'
    },
    yAxis: {
      type: 'value',
      min: 0,
      max: 1,
      name: '情绪值',
      splitLine: {
        lineStyle: {
          type: 'dashed'
        }
      },
      axisLabel: {
        formatter: '{value}'
      }
    },
    visualMap: {
      show: false,
      dimension: 1,
      pieces: [
        { gt: 0.55, color: '#67c23a' },
        { lte: 0.55, gt: 0.45, color: '#e6a23c' },
        { lte: 0.45, color: '#f56c6c' }
      ]
    },
    markLine: {
      data: [
        { yAxis: 0.55, name: '正面阈值' },
        { yAxis: 0.45, name: '负面阈值' }
      ]
    },
    series: [
      {
        data: data.map(d => [d.index, d.sentiment]),
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 8,
        lineStyle: {
          width: 2
        },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(102, 194, 58, 0.3)' },
            { offset: 1, color: 'rgba(245, 108, 108, 0.3)' }
          ])
        }
      }
    ]
  }
  
  sentimentChart.setOption(option)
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
      fetchTrustRating()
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
      fetchTrustRating()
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
    
    if (res.code === 200 && markAsSpoiler.value) {
      await markAsSpoiler(res.data.id)
    }
    
    if (res.code === 200) {
      ElMessage.success('发布成功')
      newComment.value = ''
      markAsSpoiler.value = false
      commentsPageNum.value = 1
      fetchComments()
      fetchSentimentData()
    }
  } catch (error) {
    console.error('发布短评失败:', error)
  } finally {
    commentSubmitting.value = false
  }
}

const handleLikeComment = async (comment) => {
  try {
    const res = await toggleLike(comment.id)
    if (res.code === 200) {
      const { liked, likeCount } = res.data
      comment.likes = likeCount
      comment.isLiked = liked
      ElMessage.success(liked ? '点赞成功' : '已取消点赞')
    }
  } catch (error) {
    console.error('点赞失败:', error)
    ElMessage.error('操作失败，请稍后重试')
  }
}

const toggleSpoiler = (comment) => {
  comment.expanded = !comment.expanded
}

const toggleOwnSpoiler = async (comment) => {
  try {
    let res
    if (comment.isSpoiler === 1) {
      res = await unmarkAsSpoiler(comment.id)
      if (res.code === 200) {
        comment.isSpoiler = 0
        ElMessage.success('已取消剧透标记')
      }
    } else {
      res = await markAsSpoiler(comment.id)
      if (res.code === 200) {
        comment.isSpoiler = 1
        ElMessage.success('已标记为剧透')
      }
    }
  } catch (error) {
    console.error('操作失败:', error)
  }
}

const showReportDialog = (comment) => {
  currentReportComment.value = comment
  reportForm.reason = ''
  reportForm.description = ''
  showReport.value = true
}

const submitReport = async () => {
  if (!reportForm.reason) {
    ElMessage.warning('请选择举报原因')
    return
  }
  
  reportSubmitting.value = true
  try {
    const res = await reportComment(
      currentReportComment.value.id,
      reportForm.reason,
      reportForm.description
    )
    if (res.code === 200) {
      ElMessage.success('举报已提交，感谢您的反馈')
      showReport.value = false
      currentReportComment.value.reportCount = (currentReportComment.value.reportCount || 0) + 1
    } else {
      const data = res.data || {}
      if (data.cooldown) {
        ElMessage.warning(`${res.message}，剩余冷却时间：${data.cooldownMinutes || 60}分钟`)
      } else {
        ElMessage.warning(res.message || '举报失败')
      }
    }
  } catch (error) {
    console.error('举报失败:', error)
    if (error.response && error.response.data) {
      const data = error.response.data
      if (data.data && data.data.cooldown) {
        ElMessage.warning(`${data.message}，剩余冷却时间：${data.data.cooldownMinutes || 60}分钟`)
      } else {
        ElMessage.error(data.message || '举报失败')
      }
    } else {
      ElMessage.error('举报失败，请稍后重试')
    }
  } finally {
    reportSubmitting.value = false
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
  if (sentimentChart) {
    sentimentChart.resize()
  }
}

onMounted(() => {
  fetchMovieDetail().then(() => {
    fetchCelebrities()
  })
  fetchRatingDistribution()
  fetchMyRating()
  fetchIsFavorite()
  fetchComments()
  fetchTrustRating()
  fetchSentimentData()
  
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  if (ratingChart) {
    ratingChart.dispose()
  }
  if (sentimentChart) {
    sentimentChart.dispose()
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
  display: flex;
  gap: 30px;
}

.movie-main-content {
  flex: 1;
  min-width: 0;
}

.movie-sidebar {
  width: 280px;
  flex-shrink: 0;
}

.sidebar-section {
  background: #f5f7fa;
  border-radius: 8px;
  padding: 20px;
  margin-bottom: 20px;
}

.sidebar-title {
  font-size: 14px;
  font-weight: 600;
  color: #333;
  margin: 0 0 15px 0;
  display: flex;
  align-items: center;
  gap: 5px;
}

.celebrity-list {
  .celebrity-item {
    padding: 15px;
    background: #fff;
    border-radius: 6px;
    margin-bottom: 10px;
    
    &:last-child {
      margin-bottom: 0;
    }
  }
  
  .celebrity-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 10px;
    
    .celebrity-name {
      font-size: 14px;
      font-weight: 600;
      color: #333;
    }
  }
  
  .celebrity-stats {
    display: flex;
    gap: 15px;
    margin-bottom: 10px;
    
    .stat-item {
      display: flex;
      flex-direction: column;
      align-items: center;
      
      .stat-value {
        font-size: 14px;
        font-weight: 600;
        color: #409eff;
      }
      
      .stat-label {
        font-size: 11px;
        color: #909399;
        margin-top: 2px;
      }
    }
  }
}

.trust-rating-info {
  .trust-rating-value {
    text-align: center;
    margin-bottom: 10px;
    
    .value {
      font-size: 32px;
      font-weight: 700;
      color: #f56c6c;
    }
    
    .unit {
      font-size: 14px;
      color: #909399;
    }
  }
  
  .trust-rating-desc {
    text-align: center;
    font-size: 12px;
    color: #909399;
    margin-bottom: 10px;
  }
  
  .filter-info {
    text-align: center;
    margin-bottom: 10px;
  }
  
  .rating-comparison {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 5px;
    
    .comparison-label {
      font-size: 12px;
      color: #909399;
    }
  }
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
  flex-wrap: wrap;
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

.trust-rating-badge {
  margin-left: auto;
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

.sentiment-section {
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

.sentiment-summary {
  margin-bottom: 30px;
}

.sentiment-card {
  text-align: center;
  padding: 15px;
  border-radius: 8px;
  
  &.positive {
    background: linear-gradient(135deg, #67c23a 0%, #85ce61 100%);
  }
  
  &.neutral {
    background: linear-gradient(135deg, #e6a23c 0%, #ebb563 100%);
  }
  
  &.negative {
    background: linear-gradient(135deg, #f56c6c 0%, #f78989 100%);
  }
  
  &.avg {
    background: linear-gradient(135deg, #409eff 0%, #66b1ff 100%);
  }
  
  .sentiment-value {
    font-size: 24px;
    font-weight: 700;
    color: #fff;
  }
  
  .sentiment-label {
    font-size: 12px;
    color: rgba(255, 255, 255, 0.9);
    margin-top: 5px;
  }
}

.sentiment-curve {
  h4 {
    font-size: 14px;
    font-weight: 600;
    color: #333;
    margin: 0 0 15px 0;
  }
}

.chart-container {
  width: 100%;
  height: 300px;
}

.chart-container-small {
  width: 100%;
  height: 250px;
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
  
  .comment-form-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 10px;
    font-size: 14px;
    font-weight: 500;
    color: #333;
  }
  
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
    flex-wrap: wrap;
    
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
  
  .comment-tags {
    margin-left: auto;
    display: flex;
    gap: 8px;
  }
  
  .comment-content-wrapper {
    .spoiler-warning {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 15px;
      background: #fff6e6;
      border-radius: 4px;
      color: #e6a23c;
      font-size: 14px;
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
  
  .more-actions {
    color: #909399;
    cursor: pointer;
    
    &:hover {
      color: #409eff;
    }
  }
}

.rating-dialog-content {
  display: flex;
  justify-content: center;
  padding: 20px 0;
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
  color: #909399;
}

.pagination-center {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}
</style>
