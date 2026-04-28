<template>
  <div class="stats-dashboard">
    <div class="page-header">
      <h2>数据统计看板</h2>
    </div>

    <el-row :gutter="20">
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background: linear-gradient(135deg, #667eea 0%, #764ba2 100%)">
              <el-icon size="28"><Film /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ overallStats.movieCount || 0 }}</div>
              <div class="stat-label">电影总数</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%)">
              <el-icon size="28"><ChatDotRound /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ overallStats.reviewCount || 0 }}</div>
              <div class="stat-label">评论总数</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)">
              <el-icon size="28"><Star /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ overallStats.avgRating || 0 }}</div>
              <div class="stat-label">平均评分</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)">
              <el-icon size="28"><View /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ overallStats.totalViews || 0 }}</div>
              <div class="stat-label">总浏览量</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="12">
        <el-card>
          <template #header>
            <h3>热门电影排行 (按评分)</h3>
          </template>
          <div ref="topRatedChart" class="chart-container"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header>
            <h3>热门电影排行 (按浏览量)</h3>
          </template>
          <div ref="mostViewedChart" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="24">
        <el-card>
          <template #header>
            <div style="display: flex; justify-content: space-between; align-items: center">
              <h3>电影评分分布</h3>
              <el-select 
                v-model="selectedMovieId" 
                placeholder="选择电影" 
                clearable
                style="width: 200px"
                @change="loadMovieStats"
              >
                <el-option 
                  v-for="movie in movieList" 
                  :key="movie.id" 
                  :label="movie.title" 
                  :value="movie.id"
                />
              </el-select>
            </div>
          </template>
          <div ref="ratingDistributionChart" class="chart-container" style="height: 350px"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick, computed } from 'vue'
import * as echarts from 'echarts'
import { Film, ChatDotRound, Star, View } from '@element-plus/icons-vue'
import api from '../../api'

const topRatedChart = ref(null)
const mostViewedChart = ref(null)
const ratingDistributionChart = ref(null)

const overallStats = ref({
  movieCount: 0,
  reviewCount: 0,
  avgRating: 0,
  totalViews: 0
})

const movieList = ref([])
const selectedMovieId = ref(null)

const topRatedMovies = ref([])
const mostViewedMovies = ref([])
const ratingDistribution = ref({})

let topRatedChartInstance = null
let mostViewedChartInstance = null
let ratingDistributionChartInstance = null

const fetchOverallStats = async () => {
  try {
    const movies = await api.get('/movies', { params: { size: 1000 } })
    if (movies.content) {
      overallStats.value.movieCount = movies.totalElements || 0
      overallStats.value.totalViews = movies.content.reduce((sum, m) => sum + (m.viewCount || 0), 0)
      overallStats.value.reviewCount = movies.content.reduce((sum, m) => sum + (m.ratingCount || 0), 0)
      
      const ratedMovies = movies.content.filter(m => m.averageRating > 0)
      if (ratedMovies.length > 0) {
        const totalRating = ratedMovies.reduce((sum, m) => sum + m.averageRating, 0)
        overallStats.value.avgRating = (totalRating / ratedMovies.length).toFixed(1)
      }

      movieList.value = movies.content
    }
  } catch (error) {
    console.error('获取统计数据失败:', error)
  }
}

const fetchTopMovies = async () => {
  try {
    const topRated = await api.get('/movies/top-rated')
    const mostViewed = await api.get('/movies/most-viewed')
    
    topRatedMovies.value = topRated.slice(0, 10)
    mostViewedMovies.value = mostViewed.slice(0, 10)
  } catch (error) {
    console.error('获取热门电影失败:', error)
  }
}

const loadMovieStats = async () => {
  if (!selectedMovieId.value) {
    ratingDistribution.value = {}
    renderRatingDistributionChart()
    return
  }

  try {
    const data = await api.get(`/stats/movie/${selectedMovieId.value}`)
    ratingDistribution.value = data.ratingDistribution || {}
    renderRatingDistributionChart()
  } catch (error) {
    console.error('获取电影统计失败:', error)
  }
}

const renderTopRatedChart = () => {
  if (!topRatedChart.value) return
  
  if (topRatedChartInstance) {
    topRatedChartInstance.dispose()
  }

  topRatedChartInstance = echarts.init(topRatedChart.value)

  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'value',
      name: '评分',
      max: 10
    },
    yAxis: {
      type: 'category',
      data: topRatedMovies.value.map(m => m.title).reverse(),
      axisLabel: {
        interval: 0,
        rotate: 0
      }
    },
    series: [
      {
        name: '评分',
        type: 'bar',
        data: topRatedMovies.value.map(m => m.averageRating).reverse(),
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#667eea' },
            { offset: 1, color: '#764ba2' }
          ])
        }
      }
    ]
  }

  topRatedChartInstance.setOption(option)
}

const renderMostViewedChart = () => {
  if (!mostViewedChart.value) return
  
  if (mostViewedChartInstance) {
    mostViewedChartInstance.dispose()
  }

  mostViewedChartInstance = echarts.init(mostViewedChart.value)

  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'value',
      name: '浏览量'
    },
    yAxis: {
      type: 'category',
      data: mostViewedMovies.value.map(m => m.title).reverse(),
      axisLabel: {
        interval: 0,
        rotate: 0
      }
    },
    series: [
      {
        name: '浏览量',
        type: 'bar',
        data: mostViewedMovies.value.map(m => m.viewCount).reverse(),
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#43e97b' },
            { offset: 1, color: '#38f9d7' }
          ])
        }
      }
    ]
  }

  mostViewedChartInstance.setOption(option)
}

const renderRatingDistributionChart = () => {
  if (!ratingDistributionChart.value) return
  
  if (ratingDistributionChartInstance) {
    ratingDistributionChartInstance.dispose()
  }

  ratingDistributionChartInstance = echarts.init(ratingDistributionChart.value)

  const ratings = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10]
  const counts = ratings.map(r => ratingDistribution.value[r] || 0)

  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      top: '10%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: ratings.map(r => r + '分'),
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
        name: '评分人数',
        type: 'bar',
        data: counts,
        itemStyle: {
          color: function(params) {
            const colors = ['#ff6b6b', '#ff8787', '#ffa8a8', '#ffc9c9', '#ffd8a8',
              '#ffe066', '#a9e34b', '#69db7c', '#51cf66', '#40c057']
            return colors[params.dataIndex]
          }
        },
        label: {
          show: true,
          position: 'top',
          color: '#606266'
        }
      }
    ]
  }

  ratingDistributionChartInstance.setOption(option)
}

const handleResize = () => {
  topRatedChartInstance?.resize()
  mostViewedChartInstance?.resize()
  ratingDistributionChartInstance?.resize()
}

onMounted(async () => {
  await fetchOverallStats()
  await fetchTopMovies()
  
  await nextTick()
  renderTopRatedChart()
  renderMostViewedChart()
  renderRatingDistributionChart()

  window.addEventListener('resize', handleResize)
})
</script>

<style scoped>
.stats-dashboard {
  padding: 20px 0;
}

.page-header {
  margin-bottom: 20px;
}

.page-header h2 {
  margin: 0;
  font-size: 20px;
}

.stat-card {
  margin-bottom: 20px;
}

.stat-content {
  display: flex;
  align-items: center;
  gap: 15px;
}

.stat-icon {
  width: 60px;
  height: 60px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
}

.stat-info {
  flex: 1;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #303133;
}

.stat-label {
  font-size: 14px;
  color: #909399;
}

.chart-container {
  width: 100%;
  height: 300px;
}
</style>
