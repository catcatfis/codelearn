<template>
  <div>
    <div class="page-title">
      <el-icon><Collection /></el-icon> 课程管理
    </div>

    <el-card class="animate-fade-in">
      <template #header>
        <div class="card-header">
          <span>课程列表</span>
          <el-button type="primary" @click="$router.push('/course-edit')">
            <el-icon><Plus /></el-icon> 新增课程
          </el-button>
        </div>
      </template>

      <el-form :inline="true" :model="query" class="search-form">
        <el-form-item>
          <el-input v-model="query.keyword" placeholder="搜索课程名称" clearable prefix-icon="Search" />
        </el-form-item>
        <el-form-item>
          <el-select v-model="query.category" placeholder="课程分类" clearable>
            <el-option label="编程开发" value="编程开发" />
            <el-option label="前端开发" value="前端开发" />
            <el-option label="数据科学" value="数据科学" />
            <el-option label="计算机基础" value="计算机基础" />
            <el-option label="数据库" value="数据库" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-select v-model="query.difficulty" placeholder="难度等级" clearable>
            <el-option label="入门" :value="1" />
            <el-option label="初级" :value="2" />
            <el-option label="中级" :value="3" />
            <el-option label="高级" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="fetchData">
            <el-icon><Search /></el-icon> 查询
          </el-button>
        </el-form-item>
      </el-form>

      <el-row :gutter="20">
        <el-col :xs="24" :sm="12" :md="8" v-for="course in tableData" :key="course.id" style="margin-bottom: 24px">
          <div class="course-card" @click="$router.push(`/course/${course.id}`)">
            <!-- 课程封面 -->
            <div class="course-cover">
              <img v-if="course.coverUrl" :src="course.coverUrl" alt="课程封面" />
              <el-icon v-else size="48"><Picture /></el-icon>
              <!-- 难度标签 -->
              <div class="course-cover-badge">
                <span :class="`course-difficulty-tag difficulty-${course.difficulty}`">
                  {{ difficultyText(course.difficulty) }}
                </span>
              </div>
            </div>

            <!-- 课程信息 -->
            <div class="course-info">
              <div class="course-title-row">
                <h3 class="course-title">{{ course.courseName }}</h3>
                <el-tag size="small" effect="plain">{{ course.category }}</el-tag>
              </div>

              <p class="course-desc">{{ course.description?.substring(0, 60) }}...</p>

              <div class="course-meta">
                <span class="meta-item">
                  <el-icon><User /></el-icon> {{ course.teacherName || '未知教师' }}
                </span>
                <span class="meta-item">
                  <el-icon><StarFilled /></el-icon> {{ course.rating || 0 }}
                </span>
                <span class="meta-item">
                  <el-icon><UserFilled /></el-icon> {{ course.studentCount || 0 }}人
                </span>
              </div>

              <div class="course-rating-bar">
                <span class="star-rating">{{ starRating(course.rating) }}</span>
                <el-tag v-if="course.status === 0" size="small" type="info">草稿</el-tag>
                <el-tag v-else-if="course.status === 1" size="small" type="success">已发布</el-tag>
                <el-tag v-else size="small" type="danger">已下架</el-tag>
              </div>

              <div class="course-actions" @click.stop>
                <el-button
                  v-if="userStore.isAdmin() || course.teacherId === userStore.userInfo?.userId"
                  size="small"
                  @click="$router.push(`/course-edit/${course.id}`)"
                >
                  <el-icon><Edit /></el-icon> 编辑
                </el-button>
                <el-button size="small" @click="$router.push(`/chapter/${course.id}`)">
                  <el-icon><List /></el-icon> 章节
                </el-button>
                <el-button
                  v-if="course.status === 0 && (userStore.isAdmin() || course.teacherId === userStore.userInfo?.userId)"
                  size="small"
                  type="success"
                  @click="handlePublish(course.id)"
                >
                  <el-icon><Check /></el-icon> 发布
                </el-button>
                <el-button
                  v-if="userStore.isAdmin() || course.teacherId === userStore.userInfo?.userId"
                  size="small"
                  type="danger"
                  @click="handleDelete(course.id)"
                >
                  <el-icon><Delete /></el-icon> 删除
                </el-button>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>

      <el-empty v-if="tableData.length === 0" description="暂无课程数据" />

      <el-pagination
        style="margin-top: 24px; justify-content: center"
        v-model:current-page="query.page"
        :page-size="query.size"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="fetchData"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { courseAPI } from '@/api'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Collection, Plus, Search, Picture, User, StarFilled,
  UserFilled, Edit, List, Check, Delete
} from '@element-plus/icons-vue'

const userStore = useUserStore()

const tableData = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 9, keyword: '', category: '', difficulty: null })

const difficultyMap = { 1: '入门', 2: '初级', 3: '中级', 4: '高级' }
const difficultyText = (val) => difficultyMap[val] || '未知'

const starRating = (rating) => {
  const r = rating || 0
  const full = Math.floor(r)
  const half = r - full >= 0.5 ? 1 : 0
  const empty = 5 - full - half
  return '★'.repeat(full) + (half ? '☆' : '') + '☆'.repeat(empty)
}

const fetchData = async () => {
  try {
    const res = await courseAPI.page(query)
    tableData.value = res.data.records
    total.value = res.data.total
  } catch (e) {
    console.error('获取课程列表失败:', e)
  }
}

onMounted(fetchData)

const handleDelete = async (id) => {
  try {
    await ElMessageBox.confirm('确认删除该课程？删除后将无法恢复！', '删除确认', { type: 'warning' })
    await courseAPI.delete(id)
    ElMessage.success('删除成功')
    fetchData()
  } catch (e) {
    if (e !== 'cancel') console.error('删除课程失败:', e)
  }
}

const handlePublish = async (id) => {
  try {
    await ElMessageBox.confirm('确认发布该课程？发布后将对学生可见', '发布确认', { type: 'success' })
    await courseAPI.publish(id)
    ElMessage.success('发布成功')
    fetchData()
  } catch (e) {
    if (e !== 'cancel') console.error('发布课程失败:', e)
  }
}
</script>

<style scoped>
.page-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 22px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.search-form {
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid #f0f0f0;
}

.course-card {
  background: var(--bg-card);
  border-radius: var(--radius-md);
  overflow: hidden;
  transition: all 0.3s ease;
  cursor: pointer;
  box-shadow: var(--shadow-sm);
}

.course-card:hover {
  transform: translateY(-6px);
  box-shadow: var(--shadow-lg);
}

.course-cover {
  position: relative;
  width: 100%;
  height: 170px;
  background: linear-gradient(135deg, #e8f5e9 0%, #c8e6c9 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--primary-color);
  overflow: hidden;
}

.course-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s ease;
}

.course-card:hover .course-cover img {
  transform: scale(1.05);
}

.course-cover-badge {
  position: absolute;
  top: 10px;
  right: 10px;
}

.course-info {
  padding: 16px;
}

.course-title-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: 8px;
}

.course-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
  margin: 0;
  line-height: 1.4;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.course-desc {
  color: var(--text-secondary);
  font-size: 13px;
  margin: 8px 0 12px;
  line-height: 1.5;
  height: 40px;
  overflow: hidden;
}

.course-meta {
  display: flex;
  gap: 16px;
  margin-bottom: 10px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: var(--text-muted);
}

.course-rating-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.star-rating {
  color: #FFC107;
  font-size: 14px;
  letter-spacing: 2px;
}

.course-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  padding-top: 12px;
  border-top: 1px solid #f0f0f0;
}
</style>
