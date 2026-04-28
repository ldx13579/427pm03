<template>
  <div class="statistics-container">
    <div class="page-header">
      <h2>统计看板</h2>
    </div>
    
    <div class="stats-cards">
      <el-row :gutter="20">
        <el-col :span="6">
          <el-card class="stats-card card-hover">
            <div class="stats-icon movie-icon">
              <el-icon><VideoCamera /></el-icon>
            </div>
            <div class="stats-content">
              <div class="stats-value">{{ overview.movieCount || 0 }}</div>
              <div class="stats-label">电影总数</div>
            </div>
          </el-card>
        </el-col>
        
        <el-col :span="6">
          <el-card class="stats-card card-hover">
            <div class="stats-icon rating-icon">
              <el-icon><Star /></el-icon>
            </div>
            <div class="stats-content">
              <div class="stats-value">{{ overview.ratingCount || 0 }}</div>
              <div class="stats-label">评分总数</div>
            </div>
          </el-card>
        </el-col>
        
        <el-col :span="6">
          <el-card class="stats-card card-hover">
            <div class="stats-icon comment-icon">
              <el-icon><ChatDotRound /></el-icon>
            </div>
            <div class="stats-content">
              <div class="stats-value">{{ overview.commentCount || 0 }}</div>
              <div class="stats-label">短评总数</div>
            </div>
          </el-card>
        </el-col>
        
        <el-col :span="6">
          <el-card class="stats-card card-hover">
            <div class="stats-icon user-icon">
              <el-icon><UserFilled /></el-icon>
            </div>
            <div class="stats-content">
              <div class="stats-value">{{ overview.userCount || 0 }}</div>
              <div class="stats-label">用户总数</div>
            </div>
          </el-card>
        </el-col>
      </el-row>
      
      <el-row :gutter="20" style="margin-top: 20px">
        <el-col :span="12">
          <el-card>
            <template #header>
              <div class="card-header">
                <span>平均评分</span>
              </div>
            </template>
            <div class="avg-rating-display">
              <span class="rating-value">{{ overview.overallAvgRating || '0.0' }}</span>
              <span class="rating-unit">分</span>
            </div>
          </el-card>
        </el-col>
        
        <el-col :span="12">
          <el-card>
            <template #header>
              <div class="card-header">
                <span>热门电影 TOP 10</span>
              </div>
            </template>
            <div class="top-movies-list">
              <div
                v-for="(movie, index) in topMovies"
                :key="movie.id"
                class="top-movie-item"
              >
                <span class="rank" :class="{ 'top-three': index < 3 }">{{ index + 1 }}</span>
                <img :src="movie.poster || 'https://picsum.photos/40/56'" class="mini-poster" />
                <div class="movie-info">
                  <div class="movie-title">{{ movie.title }}</div>
                  <div class="movie-rating">
                    <el-icon><Star /></el-icon>
                    {{ movie.avgRating || '暂无' }} ({{ movie.ratingCount || 0 }}人评价)
                  </div>
                </div>
              </div>
              
              <div v-if="topMovies.length === 0" class="empty-state">
                暂无数据
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </div>
    
    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>评分分布</span>
            </div>
          </template>
          <div ref="ratingChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
      
      <el-col :span="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>类型分布</span>
            </div>
          </template>
          <div ref="genreChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>
    
    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>地区分布</span>
            </div>
          </template>
          <div ref="regionChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getOverview, getRatingDistribution, getTopMovies, getGenreStats, getRegionStats } from '@/api/statistics'

const overview = ref({})
const topMovies = ref([])
const ratingDistribution = ref([])
const genreStats = ref([])
const regionStats = ref([])

const ratingChartRef = ref(null)
const genreChartRef = ref(null)
const regionChartRef = ref(null)

let ratingChart = null
let genreChart = null
let regionChart = null

const fetchData = async () => {
  try {
    const [overviewRes, ratingRes, topMoviesRes, genreRes, regionRes] = await Promise.all([
      getOverview(),
      getRatingDistribution(),
      getTopMovies(10),
      getGenreStats(),
      getRegionStats()
    ])
    
    if (overviewRes.code === 200) {
      overview.value = overviewRes.data
    }
    
    if (ratingRes.code === 200) {
      ratingDistribution.value = ratingRes.data
    }
    
    if (topMoviesRes.code === 200) {
      topMovies.value = topMoviesRes.data
    }
    
    if (genreRes.code === 200) {
      genreStats.value = genreRes.data
    }
    
    if (regionRes.code === 200) {
      regionStats.value = regionRes.data
    }
    
    nextTick(() => {
      renderCharts()
    })
  } catch (error) {
    console.error('获取统计数据失败:', error)
  }
}

const renderCharts = () => {
  renderRatingChart()
  renderGenreChart()
  renderRegionChart()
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
        },
        barWidth: '60%'
      }
    ]
  }
  
  ratingChart.setOption(option)
}

const renderGenreChart = () => {
  if (!genreChartRef.value) return
  
  if (genreChart) {
    genreChart.dispose()
  }
  
  genreChart = echarts.init(genreChartRef.value)
  
  const data = genreStats.value.slice(0, 10)
  
  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c} ({d}%)'
    },
    legend: {
      orient: 'vertical',
      left: 'left',
      top: 'center'
    },
    series: [
      {
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['60%', '50%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: false
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 14,
            fontWeight: 'bold'
          }
        },
        labelLine: {
          show: false
        },
        data: data.map(d => ({
          value: d.count,
          name: d.genre
        }))
      }
    ]
  }
  
  genreChart.setOption(option)
}

const renderRegionChart = () => {
  if (!regionChartRef.value) return
  
  if (regionChart) {
    regionChart.dispose()
  }
  
  regionChart = echarts.init(regionChartRef.value)
  
  const data = regionStats.value.slice(0, 10)
  
  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      }
    },
    xAxis: {
      type: 'value',
      name: '数量'
    },
    yAxis: {
      type: 'category',
      data: data.map(d => d.region),
      axisLabel: {
        interval: 0
      }
    },
    series: [
      {
        type: 'bar',
        data: data.map(d => d.count),
        itemStyle: {
          color: function(params) {
            const colors = ['#409eff', '#67c23a', '#e6a23c', '#f56c6c', '#909399', '#06c', '#38b2ac', '#9ca3af', '#f97316', '#ec4899']
            return colors[params.dataIndex % colors.length]
          }
        },
        barWidth: '60%'
      }
    ]
  }
  
  regionChart.setOption(option)
}

const handleResize = () => {
  if (ratingChart) ratingChart.resize()
  if (genreChart) genreChart.resize()
  if (regionChart) regionChart.resize()
}

onMounted(() => {
  fetchData()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  if (ratingChart) ratingChart.dispose()
  if (genreChart) genreChart.dispose()
  if (regionChart) regionChart.dispose()
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
.statistics-container {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
}

.page-header {
  margin-bottom: 20px;
  
  h2 {
    font-size: 18px;
    font-weight: 600;
    color: #333;
    margin: 0;
  }
}

.card-header {
  font-weight: 600;
  color: #333;
}

.stats-cards {
  margin-bottom: 20px;
}

.stats-card {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 20px;
}

.stats-icon {
  width: 60px;
  height: 60px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  color: #fff;
  
  &.movie-icon {
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  }
  
  &.rating-icon {
    background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
  }
  
  &.comment-icon {
    background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
  }
  
  &.user-icon {
    background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%);
  }
}

.stats-content {
  .stats-value {
    font-size: 28px;
    font-weight: 700;
    color: #333;
  }
  
  .stats-label {
    font-size: 14px;
    color: #909399;
    margin-top: 5px;
  }
}

.avg-rating-display {
  text-align: center;
  padding: 20px 0;
  
  .rating-value {
    font-size: 48px;
    font-weight: 700;
    color: #f56c6c;
  }
  
  .rating-unit {
    font-size: 20px;
    color: #909399;
    margin-left: 5px;
  }
}

.top-movies-list {
  .top-movie-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 10px 0;
    border-bottom: 1px solid #e4e7ed;
    
    &:last-child {
      border-bottom: none;
    }
  }
  
  .rank {
    width: 24px;
    height: 24px;
    border-radius: 50%;
    background: #e4e7ed;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 12px;
    font-weight: 600;
    color: #909399;
    flex-shrink: 0;
    
    &.top-three {
      background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
      color: #fff;
    }
  }
  
  .mini-poster {
    width: 40px;
    height: 56px;
    object-fit: cover;
    border-radius: 4px;
    flex-shrink: 0;
  }
  
  .movie-info {
    flex: 1;
    min-width: 0;
  }
  
  .movie-title {
    font-size: 14px;
    font-weight: 500;
    color: #333;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    margin-bottom: 3px;
  }
  
  .movie-rating {
    font-size: 12px;
    color: #f56c6c;
    display: flex;
    align-items: center;
    gap: 3px;
  }
}

.chart-container {
  width: 100%;
  height: 350px;
}
</style>
