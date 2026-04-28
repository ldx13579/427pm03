<template>
  <div class="movie-management">
    <div class="page-header">
      <h2>电影管理</h2>
      <el-button type="primary" @click="openAddDialog">
        <el-icon><Plus /></el-icon>
        添加电影
      </el-button>
    </div>

    <el-card>
      <el-table :data="movies" style="width: 100%" v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column label="海报" width="120">
          <template #default="{ row }">
            <el-image 
              :src="row.poster || defaultPoster" 
              style="width: 80px; height: 100px"
              fit="cover"
            />
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="150" />
        <el-table-column prop="genre" label="类型" width="100" />
        <el-table-column prop="region" label="地区" width="100" />
        <el-table-column prop="releaseDate" label="上映日期" width="120" />
        <el-table-column prop="averageRating" label="评分" width="100">
          <template #default="{ row }">
            <el-rate v-model="row.averageRating" disabled :max="10" size="small" show-score />
          </template>
        </el-table-column>
        <el-table-column prop="isActive" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.isActive ? 'success' : 'danger'">
              {{ row.isActive ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="editMovie(row)">编辑</el-button>
            <el-button 
              :type="row.isActive ? 'warning' : 'success'" 
              size="small" 
              @click="toggleStatus(row)"
            >
              {{ row.isActive ? '下架' : '上架' }}
            </el-button>
            <el-button type="danger" size="small" @click="deleteMovie(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>

    <el-dialog 
      :title="isEdit ? '编辑电影' : '添加电影'" 
      v-model="dialogVisible"
      width="700px"
      :close-on-click-modal="false"
    >
      <el-form :model="movieForm" :rules="movieRules" ref="movieFormRef" label-width="100px">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="电影标题" prop="title">
              <el-input v-model="movieForm.title" placeholder="请输入电影标题" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="导演">
              <el-input v-model="movieForm.director" placeholder="请输入导演" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="类型">
              <el-input v-model="movieForm.genre" placeholder="请输入类型，如：动作、喜剧" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="地区">
              <el-input v-model="movieForm.region" placeholder="请输入地区" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="上映日期">
              <el-date-picker
                v-model="movieForm.releaseDate"
                type="date"
                placeholder="选择上映日期"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="片长(分钟)">
              <el-input-number v-model="movieForm.duration" :min="1" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="主演">
          <el-input v-model="movieForm.actors" placeholder="请输入主演" />
        </el-form-item>
        <el-form-item label="海报链接">
          <el-input v-model="movieForm.poster" placeholder="请输入海报图片链接" />
        </el-form-item>
        <el-form-item label="剧情简介">
          <el-input 
            v-model="movieForm.description" 
            type="textarea" 
            :rows="4" 
            placeholder="请输入剧情简介"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitMovie" :loading="submitting">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import api from '../../api'

const movies = ref([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const movieFormRef = ref(null)

const defaultPoster = 'https://picsum.photos/80/100'

const movieForm = reactive({
  id: null,
  title: '',
  description: '',
  poster: '',
  director: '',
  actors: '',
  genre: '',
  region: '',
  releaseDate: null,
  duration: null
})

const movieRules = {
  title: [
    { required: true, message: '请输入电影标题', trigger: 'blur' }
  ]
}

const fetchMovies = async () => {
  loading.value = true
  try {
    const data = await api.get('/movies', {
      params: {
        page: currentPage.value - 1,
        size: pageSize.value,
        sortBy: 'createdAt',
        sortDir: 'desc'
      }
    })
    movies.value = data.content
    total.value = data.totalElements
  } catch (error) {
    ElMessage.error('获取电影列表失败')
  } finally {
    loading.value = false
  }
}

const openAddDialog = () => {
  isEdit.value = false
  resetForm()
  dialogVisible.value = true
}

const editMovie = (row) => {
  isEdit.value = true
  resetForm()
  movieForm.id = row.id
  movieForm.title = row.title
  movieForm.description = row.description
  movieForm.poster = row.poster
  movieForm.director = row.director
  movieForm.actors = row.actors
  movieForm.genre = row.genre
  movieForm.region = row.region
  movieForm.releaseDate = row.releaseDate
  movieForm.duration = row.duration
  dialogVisible.value = true
}

const resetForm = () => {
  movieForm.id = null
  movieForm.title = ''
  movieForm.description = ''
  movieForm.poster = ''
  movieForm.director = ''
  movieForm.actors = ''
  movieForm.genre = ''
  movieForm.region = ''
  movieForm.releaseDate = null
  movieForm.duration = null
}

const submitMovie = async () => {
  const valid = await movieFormRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    if (isEdit.value) {
      await api.put(`/movies/${movieForm.id}`, movieForm)
      ElMessage.success('修改成功')
    } else {
      await api.post('/movies', movieForm)
      ElMessage.success('添加成功')
    }
    dialogVisible.value = false
    fetchMovies()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '操作失败')
  } finally {
    submitting.value = false
  }
}

const toggleStatus = async (row) => {
  try {
    await api.put(`/movies/${row.id}/toggle-status`)
    ElMessage.success(row.isActive ? '已下架' : '已上架')
    fetchMovies()
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

const deleteMovie = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除这部电影吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    await api.delete(`/movies/${row.id}`)
    ElMessage.success('删除成功')
    fetchMovies()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const handleSizeChange = (val) => {
  pageSize.value = val
  fetchMovies()
}

const handleCurrentChange = (val) => {
  currentPage.value = val
  fetchMovies()
}

onMounted(() => {
  fetchMovies()
})
</script>

<style scoped>
.movie-management {
  padding: 20px 0;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-header h2 {
  margin: 0;
  font-size: 20px;
}

.pagination-container {
  display: flex;
  justify-content: center;
  padding: 20px 0;
}
</style>
