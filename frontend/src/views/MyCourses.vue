<template>
  <div>
    <div class="page-title">
      <el-icon><Reading /></el-icon> 我的课程
    </div>

    <el-card class="animate-fade-in">
      <template #header>
        <div class="card-header">
          <span>正在学习的课程</span>
          <el-button type="primary" @click="$router.push('/course')">
            <el-icon><Plus /></el-icon> 去发现更多课程
          </el-button>
        </div>
      </template>

      <el-empty v-if="myCourses.length === 0" description="您还没有选课，快去发现感兴趣的课程吧">
        <el-button type="primary" @click="$router.push('/course')">浏览课程</el-button>
      </el-empty>

      <el-row :gutter="20" v-else>
        <el-col :xs="24" :sm="12" :md="8" v-for="item in myCourses" :key="item.id" style="margin-bottom: 24px">
          <div class="my-course-card" @click="continueLearning(item)">
            <div class="course-cover">
              <img v-if="item.course?.coverUrl" :src="item.course.coverUrl" alt="课程封面" />
              <el-icon v-else size="48"><Picture /></el-icon>
              <div class="course-cover-badge">
                <span :class="`course-difficulty-tag difficulty-${item.course?.difficulty}`">
                  {{ difficultyText(item.course?.difficulty) }}
                </span>
              </div>
            </div>

            <div class="course-info">
              <h3 class="course-title">{{ item.course?.courseName }}</h3>
              <p class="course-desc">{{ item.course?.description?.substring(0, 50) }}...</p>

              <div class="progress-section">
                <div class="progress-header">
                  <span class="progress-label">学习进度</span>
                  <span class="progress-value">{{ item.progress || 0 }}%</span>
                </div>
                <el-progress :percentage="item.progress || 0" :color="progressColor" :stroke-width="8" :show-text="false" />
              </div>

              <div class="course-meta">
                <span class="meta-item">
                  <el-icon><User /></el-icon> {{ item.course?.teacherName || '未知教师' }}
                </span>
                <span class="meta-item">
                  <el-icon><Checked /></el-icon> {{ item.completedChapters || 0 }} 章已完成
                </span>
              </div>

              <div class="course-actions" @click.stop>
                <el-button type="primary" size="small" @click="continueLearning(item)">
                  <el-icon><VideoPlay /></el-icon> 继续学习
                </el-button>
                <el-button size="small" @click="$router.push(`/course/${item.courseId}`)">
                  <el-icon><InfoFilled /></el-icon> 课程详情
                </el-button>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>
    </el-card>

    <!-- 学习记录 -->
    <el-card class="animate-fade-in" style="margin-top: 24px; animation-delay: 0.2s">
      <template #header>
        <div class="card-header">
          <span><el-icon><Timer /></el-icon> 最近学习记录</span>
        </div>
      </template>

      <el-empty v-if="recentRecords.length === 0" description="暂无学习记录" />
      <el-timeline v-else>
        <el-timeline-item
          v-for="record in recentRecords"
          :key="record.id"
          :type="record.type"
          :icon="record.icon"
          :timestamp="formatDate(record.time)"
        >
          {{ record.content }}
        </el-timeline-item>
      </el-timeline>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { studentCourseAPI } from '@/api'
import { ElMessage } from 'element-plus'
import { Reading, Plus, Picture, User, Checked, VideoPlay, InfoFilled, Timer } from '@element-plus/icons-vue'

const router = useRouter()
const userStore = useUserStore()
const userInfo = computed(() => userStore.userInfo || {})

const myCourses = ref([])
const recentRecords = ref([])

const difficultyMap = { 1: '入门', 2: '初级', 3: '中级', 4: '高级' }
const difficultyText = (val) => difficultyMap[val] || '未知'

const progressColor = [
  { color: '#f56c6c', percentage: 20 },
  { color: '#e6a23c', percentage: 40 },
  { color: '#409eff', percentage: 60 },
  { color: '#67c23a', percentage: 80 },
  { color: '#2C5F2D', percentage: 100 }
]

const formatDate = (date) => {
  if (!date) return ''
  return new Date(date).toLocaleString('zh-CN')
}

const continueLearning = (item) => {
  router.push(`/chapter/${item.courseId}`)
}

onMounted(async () => {
  try {
    const res = await studentCourseAPI.list({ studentId: userInfo.value.userId })
    const records = res.data || []

    // 简化：直接使用选课记录中的 courseId，按需加载课程详情
    myCourses.value = records.map(r => ({
      ...r,
      course: {
        id: r.courseId,
        courseName: r.courseName || '未知课程',
        coverUrl: r.coverUrl || null,
        difficulty: r.difficulty || 0,
        teacherName: r.teacherName || '未知教师'
      }
    }))

    // 构建学习记录
    recentRecords.value = records
      .filter(r => r.enrollTime)
      .sort((a, b) => new Date(b.enrollTime) - new Date(a.enrollTime))
      .slice(0, 5)
      .map(r => ({
        id: r.id,
        content: `选课《${r.course?.courseName || '未知课程'}》`,
        time: r.enrollTime,
        type: 'primary',
        icon: 'Reading'
      }))
  } catch (e) {
    ElMessage.error('加载课程失败')
  }
})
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

.my-course-card {
  background: var(--bg-card);
  border-radius: var(--radius-md);
  overflow: hidden;
  transition: all 0.3s ease;
  cursor: pointer;
  box-shadow: var(--shadow-sm);
}

.my-course-card:hover {
  transform: translateY(-6px);
  box-shadow: var(--shadow-lg);
}

.course-cover {
  position: relative;
  width: 100%;
  height: 160px;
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
}

.course-cover-badge {
  position: absolute;
  top: 10px;
  right: 10px;
}

.course-info {
  padding: 16px;
}

.course-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
  margin: 0 0 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.course-desc {
  color: var(--text-secondary);
  font-size: 13px;
  margin: 0 0 12px;
  height: 20px;
  overflow: hidden;
}

.progress-section {
  margin-bottom: 12px;
}

.progress-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 6px;
}

.progress-label {
  font-size: 13px;
  color: var(--text-muted);
}

.progress-value {
  font-size: 13px;
  font-weight: 600;
  color: var(--primary-color);
}

.course-meta {
  display: flex;
  gap: 16px;
  margin-bottom: 12px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: var(--text-muted);
}

.course-actions {
  display: flex;
  gap: 8px;
  padding-top: 12px;
  border-top: 1px solid #f0f0f0;
}
</style>
