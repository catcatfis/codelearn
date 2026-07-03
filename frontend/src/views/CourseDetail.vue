<template>
  <el-card v-loading="loading">
    <template #header>
      <div class="card-header">
        <span>课程详情</span>
        <div>
          <el-button v-if="course && course.status === 0" type="success" @click="handlePublish">发布课程</el-button>
          <el-button @click="handleBack">返回</el-button>
        </div>
      </div>
    </template>

    <div v-if="course">
      <h1>{{ course.courseName }}</h1>
      <el-descriptions :column="3" border style="margin-top:20px">
        <el-descriptions-item label="授课教师">{{ course.teacherName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="分类">{{ course.category || '-' }}</el-descriptions-item>
        <el-descriptions-item label="难度">{{ difficultyText(course.difficulty) }}</el-descriptions-item>
        <el-descriptions-item label="价格">¥{{ course.price || 0 }}</el-descriptions-item>
        <el-descriptions-item label="总课时">{{ course.totalHours || 0 }}小时</el-descriptions-item>
        <el-descriptions-item label="评分">⭐ {{ course.rating || 0 }}/5</el-descriptions-item>
        <el-descriptions-item label="学生数">{{ course.studentCount || 0 }}</el-descriptions-item>
        <el-descriptions-item label="状态"><el-tag :type="course.status === 1 ? 'success' : 'info'">{{ course.status === 1 ? '已发布' : '草稿' }}</el-tag></el-descriptions-item>
        <el-descriptions-item label="发布时间">{{ course.publishTime || '-' }}</el-descriptions-item>
      </el-descriptions>

      <h3 style="margin-top:24px">课程简介</h3>
      <p style="color:#606266;line-height:1.8">{{ course.description || '暂无简介' }}</p>

      <h3 style="margin-top:24px">推荐课程</h3>
      <el-row :gutter="16">
        <el-col :span="6" v-for="c in recommendCourses" :key="c.id">
          <el-card shadow="hover" @click="goToCourse(c.id)" style="cursor:pointer">
            <p style="font-weight:bold">{{ c.courseName }}</p>
            <p style="color:#909399;font-size:14px">{{ c.category }} | ⭐{{ c.rating || 0 }}</p>
          </el-card>
        </el-col>
      </el-row>
      <el-empty v-if="recommendCourses.length === 0" description="暂无推荐课程" />
    </div>

    <el-empty v-if="!course && !loading" description="课程加载失败" />
  </el-card>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { courseAPI } from '@/api'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const course = ref(null)
const recommendCourses = ref([])
const loading = ref(false)
let isUnmounted = false

const difficultyText = (val) => {
  const map = { 1: '入门', 2: '初级', 3: '中级', 4: '高级' }
  return map[val] || '未知'
}

const loadData = async () => {
  if (isUnmounted) return
  course.value = null
  recommendCourses.value = []
  loading.value = true

  try {
    // 并行加载课程详情和推荐课程
    const [detailRes, recommendRes] = await Promise.all([
      courseAPI.detail(route.params.id),
      courseAPI.recommend({ studentId: userStore.userInfo?.userId || 4, limit: 4 }).catch(() => ({ data: [] }))
    ])

    if (isUnmounted) return

    course.value = detailRes.data

    // 安全处理推荐课程数据
    const recList = Array.isArray(recommendRes.data) ? recommendRes.data : []
    recommendCourses.value = recList.filter(c => c && c.id !== course.value?.id)
  } catch (e) {
    console.error('加载课程详情失败:', e)
    if (!isUnmounted) {
      ElMessage.error('加载课程详情失败')
    }
  } finally {
    if (!isUnmounted) {
      loading.value = false
    }
  }
}

onMounted(loadData)

onBeforeUnmount(() => {
  isUnmounted = true
  loading.value = false
})

// 监听路由参数变化，重新加载数据
// 解决点击推荐课程跳转时组件复用导致不刷新的问题
import { watch } from 'vue'
watch(() => route.params.id, (newId, oldId) => {
  if (newId && newId !== oldId) {
    loadData()
  }
})

const goToCourse = (id) => {
  if (id === course.value?.id) {
    ElMessage.info('当前已在该课程页面')
    return
  }
  router.push(`/course/${id}`)
}

const handleBack = () => {
  isUnmounted = true
  loading.value = false
  router.back()
}

const handlePublish = async () => {
  try {
    await ElMessageBox.confirm('确认发布该课程？发布后将对学生可见', '发布确认', { type: 'success' })
    await courseAPI.publish(course.value.id)
    ElMessage.success('发布成功')
    course.value.status = 1
    course.value.publishTime = new Date().toISOString().replace('T', ' ').substring(0, 19)
  } catch (e) {
    if (e !== 'cancel') console.error('发布课程失败:', e)
  }
}
</script>

<style scoped>.card-header { display: flex; justify-content: space-between; align-items: center; }</style>
