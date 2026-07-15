<template>
  <div class="dashboard-page">
    <!-- 1. 顶部 Banner 横幅区 -->
    <div class="banner">
      <div class="banner-left">
        <div class="banner-welcome">Hi, {{ displayName }}，欢迎回来！</div>
        <div class="banner-date">{{ todayDate }}</div>
        <div v-if="userRole === 'student'" class="banner-quote">"学如逆水行舟，不进则退。"</div>
      </div>
      <div v-if="userRole === 'student'" class="banner-right">
        <div class="banner-stat">
          <div class="banner-stat-value">{{ studentHomeData.learningCount || 0 }}</div>
          <div class="banner-stat-label">在学课程</div>
        </div>
        <div class="banner-stat-divider"></div>
        <div class="banner-stat">
          <div class="banner-stat-value">{{ studentHomeData.completedCount || 0 }}</div>
          <div class="banner-stat-label">已完成课程</div>
        </div>
        <div class="banner-stat-divider"></div>
        <div class="banner-stat">
          <div class="banner-stat-value">{{ studentHomeData.avgScore || 0 }}</div>
          <div class="banner-stat-label">平均成绩</div>
        </div>
      </div>
      <div v-if="userRole === 'teacher'" class="banner-right">
        <div class="banner-stat">
          <div class="banner-stat-value">{{ teacherHomeData.myCourseCount || 0 }}</div>
          <div class="banner-stat-label">我的课程</div>
        </div>
        <div class="banner-stat-divider"></div>
        <div class="banner-stat">
          <div class="banner-stat-value">{{ teacherHomeData.totalEnroll || 0 }}</div>
          <div class="banner-stat-label">总选课人次</div>
        </div>
      </div>
      <div v-if="userRole === 'admin'" class="banner-right">
        <div class="banner-stat">
          <div class="banner-stat-value">{{ adminOverviewData.totalUsers || 0 }}</div>
          <div class="banner-stat-label">用户总数</div>
        </div>
        <div class="banner-stat-divider"></div>
        <div class="banner-stat">
          <div class="banner-stat-value">{{ adminOverviewData.totalCourses || 0 }}</div>
          <div class="banner-stat-label">课程总数</div>
        </div>
      </div>
    </div>

    <!-- 2. 中部数据看板（统计卡片） -->
    <div class="stat-cards-row">
      <div
        class="stat-card-item animate-fade-in"
        v-for="(item, index) in displayStats"
        :key="index"
        :style="{ animationDelay: `${index * 0.1}s` }"
        @click="item.route && $router.push(item.route)"
      >
        <div class="stat-card-icon" :style="{ background: item.color }">
          <el-icon size="26"><component :is="item.icon" /></el-icon>
        </div>
        <div class="stat-card-body">
          <div class="stat-card-label">{{ item.label }}</div>
          <div class="stat-card-value">{{ item.value }}</div>
        </div>
      </div>
    </div>

    <!-- 3. 学生：最近学习 + 热门推荐 -->
    <div v-if="userRole === 'student'" class="learn-section">
      <!-- 左半部分：最近学习 -->
      <div class="recent-learn animate-fade-in" style="animation-delay: 0.2s">
        <div class="section-header">
          <span class="section-title">最近学习</span>
          <a class="section-more" @click="$router.push('/enrollment')">查看全部 &rarr;</a>
        </div>
        <div class="recent-list">
          <div
            class="recent-item"
            v-for="(course, idx) in recentCourses"
            :key="idx"
            @click="$router.push(`/course/${course.id}`)"
          >
            <div class="recent-item-icon" :style="course.coverUrl ? { backgroundImage: `url(${course.coverUrl})`, backgroundSize: 'cover', backgroundPosition: 'center' } : { background: recentColors[idx % recentColors.length] }">
              <el-icon v-if="!course.coverUrl" size="20"><Reading /></el-icon>
            </div>
            <div class="recent-item-info">
              <div class="recent-item-name">{{ course.courseName }}</div>
              <div class="recent-progress-bar">
                <div
                  class="recent-progress-fill"
                  :style="{ width: (course.progress || 0) + '%' }"
                ></div>
              </div>
              <div class="recent-progress-text">
                已完成 {{ course.progress || 0 }}%
              </div>
            </div>
            <el-button
              type="primary"
              size="small"
              round
              class="continue-btn"
            >
              继续学习
            </el-button>
          </div>
          <div v-if="recentCourses.length === 0" class="recent-empty">
            <el-empty description="暂无学习记录" :image-size="60" />
          </div>
        </div>
      </div>

      <!-- 右半部分：热门课程推荐 -->
      <div class="hot-courses animate-fade-in" style="animation-delay: 0.3s">
        <div class="section-header">
          <span class="section-title">热门课程推荐</span>
          <a class="section-more" @click="$router.push('/enrollment')">探索更多 &rarr;</a>
        </div>
        <div class="hot-grid">
          <div
            class="hot-card"
            v-for="(course, idx) in hotCoursesDisplay"
            :key="idx"
            @click="$router.push(`/course/${course.id}`)"
          >
            <div class="hot-card-cover" :style="course.coverUrl ? { backgroundImage: `url(${course.coverUrl})`, backgroundSize: 'cover', backgroundPosition: 'center' } : { background: hotColors[idx % hotColors.length] }">
              <el-icon v-if="!course.coverUrl" size="32" color="#fff"><Collection /></el-icon>
            </div>
            <div class="hot-card-body">
              <div class="hot-card-name">{{ course.name }}</div>
              <div class="hot-card-meta">
                <span><el-icon size="12"><User /></el-icon> {{ course.studentCount || 0 }}人学习</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 教师和管理员：热门课程推荐（全宽） -->
    <div v-if="userRole === 'teacher' || userRole === 'admin'" class="hot-courses-full animate-fade-in" style="animation-delay: 0.3s">
      <div class="section-header">
        <span class="section-title">热门课程推荐</span>
        <a class="section-more" @click="$router.push('/course')">探索更多 &rarr;</a>
      </div>
      <div class="hot-grid-wide">
        <div
          class="hot-card"
          v-for="(course, idx) in hotCoursesDisplay"
          :key="idx"
          @click="$router.push(`/course/${course.id}`)"
        >
          <div class="hot-card-cover" :style="course.coverUrl ? { backgroundImage: `url(${course.coverUrl})`, backgroundSize: 'cover', backgroundPosition: 'center' } : { background: hotColors[idx % hotColors.length] }">
            <el-icon v-if="!course.coverUrl" size="32" color="#fff"><Collection /></el-icon>
          </div>
          <div class="hot-card-body">
            <div class="hot-card-name">{{ course.name }}</div>
            <div class="hot-card-meta">
              <span><el-icon size="12"><User /></el-icon> {{ course.studentCount || 0 }}人学习</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 4. 教师图表区域 -->
    <div v-if="userRole === 'teacher'" class="chart-section">
      <el-row :gutter="20">
        <el-col :xs="24" :md="16">
          <el-card class="animate-fade-in chart-card" style="animation-delay: 0.35s">
            <template #header>
              <div class="chart-header">
                <span><el-icon><TrendCharts /></el-icon> 选课趋势</span>
              </div>
            </template>
            <div ref="enrollmentChart" style="width:100%;height:320px"></div>
            <div class="enrollment-trend-note">
              <el-icon size="14"><InfoFilled /></el-icon>
              选课趋势按月统计，展示近12个月每月新增选课人次。悬停图表可查看各月详细数据。
            </div>
          </el-card>
        </el-col>
        <el-col :xs="24" :md="8">
          <el-card class="animate-fade-in chart-card" style="animation-delay: 0.4s">
            <template #header>
              <div class="chart-header">
                <span><el-icon><PieChart /></el-icon> 课程分类分布</span>
              </div>
            </template>
            <div ref="categoryChart" style="width:100%;height:320px"></div>
          </el-card>
        </el-col>
      </el-row>
      <!-- 选课动态 -->
      <div v-if="hotCourses.length > 0" class="enrollment-dynamics animate-fade-in" style="animation-delay: 0.42s">
        <div class="section-header">
          <span class="section-title">选课动态</span>
          <span class="section-desc">热门课程选课情况一览</span>
        </div>
        <div class="dynamics-grid">
          <div
            class="dynamics-card"
            v-for="(course, idx) in hotCoursesDisplay"
            :key="idx"
            @click="$router.push(`/course/${course.id}`)"
          >
            <div class="dynamics-card-rank" :class="`rank-${idx + 1}`">{{ idx + 1 }}</div>
            <div class="dynamics-card-info">
              <div class="dynamics-card-name">{{ course.name }}</div>
              <div class="dynamics-card-meta">
                <span><el-icon size="12"><User /></el-icon> {{ course.studentCount || 0 }}人已选课</span>
                <span v-if="course.rating" class="dynamics-card-rating">
                  <el-icon size="12"><Star /></el-icon> {{ course.rating }}
                </span>
              </div>
            </div>
            <div class="dynamics-card-arrow">
              <el-icon><ArrowRight /></el-icon>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 5. 管理员图表区域（数据大屏） -->
    <div v-if="userRole === 'admin'" class="chart-section">
      <el-row :gutter="20">
        <el-col :xs="24" :md="16">
          <el-card class="animate-fade-in chart-card" style="animation-delay: 0.35s">
            <template #header>
              <div class="chart-header">
                <span><el-icon><TrendCharts /></el-icon> 近12个月选课趋势</span>
              </div>
            </template>
            <div ref="enrollmentChart" style="width:100%;height:320px"></div>
            <div class="enrollment-trend-note">
              <el-icon size="14"><InfoFilled /></el-icon>
              选课趋势按月统计，展示近12个月每月新增选课人次。悬停图表可查看各月详细数据。
            </div>
          </el-card>
        </el-col>
        <el-col :xs="24" :md="8">
          <el-card class="animate-fade-in chart-card" style="animation-delay: 0.4s">
            <template #header>
              <div class="chart-header">
                <span><el-icon><PieChart /></el-icon> 课程分类分布</span>
              </div>
            </template>
            <div ref="categoryChart" style="width:100%;height:320px"></div>
          </el-card>
        </el-col>
      </el-row>
      <el-row :gutter="20" style="margin-top: 20px">
        <el-col :xs="24" :md="12">
          <el-card class="animate-fade-in chart-card" style="animation-delay: 0.45s">
            <template #header>
              <div class="chart-header">
                <span><el-icon><User /></el-icon> 用户类型分布</span>
              </div>
            </template>
            <div ref="userTypeChart" style="width:100%;height:300px"></div>
          </el-card>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-card class="animate-fade-in chart-card" style="animation-delay: 0.5s">
            <template #header>
              <div class="chart-header">
                <span><el-icon><Trophy /></el-icon> 热门课程 Top5</span>
              </div>
            </template>
            <el-table :data="hotCourses" size="small" :show-header="false" class="hot-table-clickable">
              <el-table-column width="50">
                <template #default="{ $index }">
                  <div class="rank-badge" :class="`rank-${$index + 1}`">{{ $index + 1 }}</div>
                </template>
              </el-table-column>
              <el-table-column prop="name" label="课程名称">
                <template #default="{ row }">
                  <span class="hot-table-name" @click="$router.push(`/course/${row.id}`)">{{ row.name }}</span>
                </template>
              </el-table-column>
              <el-table-column prop="studentCount" label="选课人数" width="100" align="center">
                <template #default="{ row }">
                  <el-tag size="small" type="info">{{ row.studentCount }}人</el-tag>
                </template>
              </el-table-column>
            </el-table>
          </el-card>
        </el-col>
      </el-row>
    </div>

    <!-- 6. 右下角 AI 助手悬浮按钮 -->
    <div class="ai-fab" @click="$router.push('/ai')" title="AI 助手">
      <el-icon size="28"><ChatDotRound /></el-icon>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { dashboardAPI, studentCourseAPI, examRecordAPI } from '@/api'
import { DataLine, User, Collection, Trophy, Reading, TrendCharts, PieChart, ChatDotRound, InfoFilled, Star, ArrowRight } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

// ===== 用户角色 =====
const userStore = useUserStore()
const userId = computed(() => userStore.userInfo?.userId)
const displayName = computed(() => userStore.userInfo?.realName || userStore.userInfo?.username || '用户')

const userRole = computed(() => {
  if (userStore.isAdmin()) return 'admin'
  if (userStore.isTeacher()) return 'teacher'
  if (userStore.isStudent()) return 'student'
  return 'unknown'
})

// ===== 模板引用（图表） =====
const enrollmentChart = ref(null)
const categoryChart = ref(null)
const userTypeChart = ref(null)

// ===== Banner 日期 =====
const todayDate = computed(() => {
  const d = new Date()
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const weekdays = ['日', '一', '二', '三', '四', '五', '六']
  return `${year}年${month}月${day}日 星期${weekdays[d.getDay()]}`
})

// ===== 学生首页数据 =====
const studentHomeData = ref({})
const recentCourses = ref([])

// ===== 教师首页数据 =====
const teacherHomeData = ref({})

// ===== 管理员首页数据 =====
const adminOverviewData = ref({})

// ===== 热门课程（所有角色共用） =====
const hotCourses = ref([])
const hotCoursesDisplay = computed(() => hotCourses.value.slice(0, 6))
const hotColors = [
  '#1890FF',
  '#FF6B9D',
  '#FAAD14',
  '#00B96B',
  '#722ED1',
  '#FF4D4F'
]

// ===== 学生最近学习配色 =====
const recentColors = [
  '#1890FF',
  '#FF6B9D',
  '#FAAD14'
]

// ===== 统计卡片（按角色差异化） =====
const displayStats = computed(() => {
  if (userRole.value === 'student') {
    return [
      {
        label: '在学课程数',
        value: studentHomeData.value.learningCount || 0,
        icon: 'Reading',
        color: '#1890FF',
        route: '/enrollment'
      },
      {
        label: '已完成课程',
        value: studentHomeData.value.completedCount || 0,
        icon: 'Collection',
        color: '#00B96B',
        route: '/enrollment'
      },
      {
        label: '待办考试',
        value: studentHomeData.value.pendingExamCount || 0,
        icon: 'Trophy',
        color: '#FAAD14',
        route: '/exam'
      }
    ]
  }
  if (userRole.value === 'teacher') {
    return [
      {
        label: '我的课程数',
        value: teacherHomeData.value.myCourseCount || 0,
        icon: 'Reading',
        color: '#1890FF',
        route: '/course'
      },
      {
        label: '已发布课程',
        value: teacherHomeData.value.publishedCount || 0,
        icon: 'Collection',
        color: '#00B96B',
        route: '/course'
      },
      {
        label: '草稿数',
        value: teacherHomeData.value.draftCount || 0,
        icon: 'Trophy',
        color: '#FF6B9D',
        route: '/course'
      },
      {
        label: '总选课人次',
        value: teacherHomeData.value.totalEnroll || 0,
        icon: 'User',
        color: '#722ED1',
        route: '/enrollment'
      }
    ]
  }
  if (userRole.value === 'admin') {
    return [
      {
        label: '用户总数',
        value: adminOverviewData.value.totalUsers || 0,
        icon: 'User',
        color: '#1890FF',
        route: '/user'
      },
      {
        label: '课程总数',
        value: adminOverviewData.value.totalCourses || 0,
        icon: 'Collection',
        color: '#00B96B',
        route: '/course'
      },
      {
        label: '选课人次',
        value: adminOverviewData.value.totalEnrollments || 0,
        icon: 'Reading',
        color: '#FAAD14',
        route: '/enrollment'
      },
      {
        label: '平均分',
        value: adminOverviewData.value.avgScore || 0,
        icon: 'Trophy',
        color: '#FF4D4F',
        route: '/exam'
      }
    ]
  }
  return []
})

// ===== ECharts 图表实例管理 =====
let charts = []

const initCharts = async () => {
  try {
    await nextTick()

    const themeColor = '#1890FF'
    const colors = ['#1890FF', '#36CFC9', '#00B96B', '#FAAD14', '#FF6B9D', '#722ED1', '#FF4D4F']

    // 选课趋势图（教师和管理员共用）
    if (enrollmentChart.value && (userRole.value === 'teacher' || userRole.value === 'admin')) {
      const chart = echarts.init(enrollmentChart.value)
      const enrollmentRes = await dashboardAPI.enrollmentTrend()
      chart.setOption({
        tooltip: {
          trigger: 'axis',
          axisPointer: { type: 'shadow' },
          backgroundColor: 'rgba(255,255,255,0.96)',
          borderColor: '#E5E7EB',
          borderWidth: 1,
          textStyle: { color: '#333', fontSize: 13 },
          formatter: (params) => {
            const p = params[0]
            const month = p.axisValue
            const count = p.value
            const total = params.reduce((sum, item) => sum + item.value, 0)
            const pct = total > 0 ? ((count / total) * 100).toFixed(1) : 0
            return `<div style="font-weight:600;margin-bottom:6px;color:#1F2937">${month}</div>` +
              `<div style="display:flex;align-items:center;gap:6px;">` +
              `<span style="display:inline-block;width:10px;height:10px;border-radius:50%;background:#1890FF;"></span>` +
              `<span>新增选课</span>` +
              `<span style="font-weight:600;margin-left:auto;color:#1890FF">${count} 人次</span></div>` +
              `<div style="margin-top:6px;color:#9CA3AF;font-size:12px">占12个月总量的 ${pct}%</div>`
          }
        },
        grid: { left: '3%', right: '4%', bottom: '3%', top: '10%', containLabel: true },
        xAxis: {
          type: 'category',
          data: enrollmentRes.data.map(item => item.month),
          axisLine: { lineStyle: { color: '#E5E7EB' } },
          axisLabel: { color: '#9CA3AF' }
        },
        yAxis: {
          type: 'value',
          axisLine: { show: false },
          splitLine: { lineStyle: { color: '#F3F4F6' } },
          axisLabel: { color: '#9CA3AF' }
        },
        series: [{
          data: enrollmentRes.data.map(item => item.count),
          type: 'line',
          smooth: true,
          symbol: 'circle',
          symbolSize: 8,
          lineStyle: { color: themeColor, width: 3 },
          itemStyle: { color: themeColor, borderColor: '#fff', borderWidth: 2 },
          areaStyle: {
            color: {
              type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
              colorStops: [
                { offset: 0, color: 'rgba(24, 144, 255, 0.25)' },
                { offset: 1, color: 'rgba(24, 144, 255, 0.02)' }
              ]
            }
          }
        }]
      })
      charts.push(chart)
    }

    // 课程分类饼图（教师和管理员共用）
    if (categoryChart.value && (userRole.value === 'teacher' || userRole.value === 'admin')) {
      const chart = echarts.init(categoryChart.value)
      const categoryRes = await dashboardAPI.categoryPie()
      chart.setOption({
        tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
        legend: { bottom: '0%', left: 'center', icon: 'circle', itemWidth: 10, itemHeight: 10 },
        series: [{
          type: 'pie',
          radius: ['40%', '70%'],
          center: ['50%', '45%'],
          avoidLabelOverlap: false,
          itemStyle: { borderRadius: 8, borderColor: '#fff', borderWidth: 2 },
          label: { show: false },
          emphasis: { label: { show: true, fontSize: 14, fontWeight: 'bold' } },
          data: categoryRes.data.map((item, i) => ({
            value: item.value,
            name: item.name,
            itemStyle: { color: colors[i % colors.length] }
          }))
        }]
      })
      charts.push(chart)
    }

    // 用户类型饼图（仅管理员）
    if (userTypeChart.value && userRole.value === 'admin') {
      const chart = echarts.init(userTypeChart.value)
      const userTypeRes = await dashboardAPI.userTypePie()
      chart.setOption({
        tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
        legend: { bottom: '0%', left: 'center', icon: 'circle', itemWidth: 10, itemHeight: 10 },
        series: [{
          type: 'pie',
          radius: '65%',
          center: ['50%', '45%'],
          itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
          label: { formatter: '{b}\n{d}%', color: '#4B5563' },
          data: userTypeRes.data.map((item, i) => ({
            value: item.value,
            name: item.name,
            itemStyle: { color: colors[i % colors.length] }
          }))
        }]
      })
      charts.push(chart)
    }
  } catch (e) {
    console.error('初始化图表失败:', e)
  }
}

// ===== 数据加载（按角色差异化） =====
const loadData = async () => {
  try {
    // 所有角色都加载热门课程
    const hotRes = await dashboardAPI.topCourses()
    hotCourses.value = hotRes.data || []

    if (userRole.value === 'student') {
      const [homeRes, scRes, erRes] = await Promise.all([
        dashboardAPI.studentHome(userId.value),
        studentCourseAPI.list({ studentId: userId.value }).catch(() => ({ data: [] })),
        examRecordAPI.records({ studentId: userId.value }).catch(() => ({ data: [] }))
      ])

      const homeData = homeRes.data || {}
      const courses = scRes.data || []
      const records = erRes.data || []

      // 自己计算准确数据
      const learningCount = courses.filter(c => c.status === 1).length
      const completedCount = courses.filter(c => c.status === 2 || (c.progress ?? 0) >= 100).length

      // 平均分：从考试记录中计算
      const validScores = records.filter(r => r.score !== null && r.score !== undefined)
      const avgScore = validScores.length > 0
        ? (validScores.reduce((sum, r) => sum + (r.score || 0) + (r.subjectiveScore || 0), 0) / validScores.length).toFixed(1)
        : 0

      studentHomeData.value = {
        learningCount,
        completedCount,
        avgScore,
        pendingExamCount: homeData.pendingExamCount || 0,
        ...homeData
      }
      recentCourses.value = (homeData.recentCourses || []).slice(0, 3)
    } else if (userRole.value === 'teacher') {
      const res = await dashboardAPI.teacherHome(userId.value)
      teacherHomeData.value = res.data || {}
    } else if (userRole.value === 'admin') {
      const res = await dashboardAPI.overview()
      const d = res.data
      const userStats = d?.userStats || {}
      adminOverviewData.value = {
        totalUsers: userStats.totalUsers || 0,
        totalCourses: d.totalCourses || 0,
        totalEnrollments: d.totalEnrollments || 0,
        avgScore: d.avgScore || 0
      }
    }
  } catch (e) {
    console.error('Dashboard load error:', e)
  }
}

// ===== 窗口 resize =====
const handleResize = () => charts.forEach(c => c.resize())

// ===== 生命周期 =====
onMounted(async () => {
  await loadData()
  // 仅教师和管理员初始化图表
  if (userRole.value === 'teacher' || userRole.value === 'admin') {
    await initCharts()
  }
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  charts.forEach(c => c.dispose())
  charts = []
})
</script>

<style scoped>
/* ===== 页面容器 ===== */
.dashboard-page {
  position: relative;
  max-width: 1400px;
  margin: 0 auto;
  padding-bottom: 24px;
}

/* ===== 1. 顶部 Banner 横幅 ===== */
.banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 32px 36px;
  border-radius: 14px;
  background: var(--color-primary);
  color: #fff;
  box-shadow: 0 6px 20px rgba(24, 144, 255, 0.3);
  margin-bottom: 24px;
  position: relative;
  overflow: hidden;
}

.banner::after {
  content: '';
  position: absolute;
  top: -40%;
  right: -10%;
  width: 320px;
  height: 320px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);
  pointer-events: none;
}

.banner::before {
  content: '';
  position: absolute;
  bottom: -60%;
  right: 15%;
  width: 200px;
  height: 200px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.06);
  pointer-events: none;
}

.banner-left {
  position: relative;
  z-index: 1;
}

.banner-welcome {
  font-size: 26px;
  font-weight: 700;
  margin-bottom: 8px;
}

.banner-date {
  font-size: 14px;
  opacity: 0.85;
  margin-bottom: 12px;
}

.banner-quote {
  font-size: 13px;
  opacity: 0.7;
  font-style: italic;
  letter-spacing: 0.5px;
}

.banner-right {
  display: flex;
  align-items: center;
  gap: 32px;
  position: relative;
  z-index: 1;
}

.banner-stat {
  text-align: center;
}

.banner-stat-value {
  font-size: 32px;
  font-weight: 700;
  line-height: 1.2;
}

.banner-stat-label {
  font-size: 13px;
  opacity: 0.85;
  margin-top: 4px;
}

.banner-stat-divider {
  width: 1px;
  height: 40px;
  background: rgba(255, 255, 255, 0.3);
}

/* ===== 2. 中部统计卡片 ===== */
.stat-cards-row {
  display: grid;
  gap: 20px;
  margin-bottom: 24px;
}

.stat-cards-row:has(.stat-card-item:nth-child(4)) {
  grid-template-columns: repeat(4, 1fr);
}

.stat-cards-row:has(.stat-card-item:nth-child(3):last-child) {
  grid-template-columns: repeat(3, 1fr);
}

@media (max-width: 1024px) {
  .stat-cards-row:has(.stat-card-item:nth-child(4)) {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .stat-cards-row,
  .stat-cards-row:has(.stat-card-item:nth-child(4)) {
    grid-template-columns: 1fr;
  }
}

.stat-card-item {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 24px 28px;
  background: var(--color-bg-card);
  border-radius: 14px;
  box-shadow: var(--shadow-card);
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  cursor: pointer;
}

.stat-card-item:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-lg);
}

.stat-card-icon {
  width: 56px;
  height: 56px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  flex-shrink: 0;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
}

.stat-card-body {
  flex: 1;
  min-width: 0;
}

.stat-card-label {
  font-size: 13px;
  color: var(--color-text-secondary);
  margin-bottom: 6px;
}

.stat-card-value {
  font-size: 30px;
  font-weight: 700;
  color: var(--color-text-primary);
  line-height: 1;
}

/* ===== 3. 下部推荐学习区（学生：左右两栏） ===== */
.learn-section {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px;
  margin-bottom: 24px;
}

@media (max-width: 1024px) {
  .learn-section {
    grid-template-columns: 1fr;
  }
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.section-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.section-more {
  font-size: 13px;
  color: var(--color-primary);
  cursor: pointer;
  transition: color 0.2s ease;
  text-decoration: none;
}

.section-more:hover {
  color: var(--color-primary-dark);
}

/* --- 最近学习 --- */
.recent-learn {
  background: var(--color-bg-card);
  border-radius: 14px;
  padding: 24px;
  box-shadow: var(--shadow-card);
}

.recent-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.recent-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 14px;
  border-radius: 10px;
  background: var(--color-bg-page);
  cursor: pointer;
  transition: all 0.25s ease;
}

.recent-item:hover {
  background: var(--color-primary-lighter);
}

.recent-item-icon {
  width: 42px;
  height: 42px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  flex-shrink: 0;
}

.recent-item-info {
  flex: 1;
  min-width: 0;
}

.recent-item-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-primary);
  margin-bottom: 8px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.recent-progress-bar {
  width: 100%;
  height: 6px;
  background: var(--color-border-light);
  border-radius: 3px;
  overflow: hidden;
}

.recent-progress-fill {
  height: 100%;
  border-radius: 3px;
  background: var(--color-primary);
  transition: width 0.6s ease;
}

.recent-progress-text {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin-top: 4px;
}

.continue-btn {
  flex-shrink: 0;
  font-size: 12px;
  padding: 6px 16px;
}

.recent-empty {
  padding: 20px 0;
}

/* --- 热门课程推荐 --- */
.hot-courses,
.hot-courses-full {
  background: var(--color-bg-card);
  border-radius: 14px;
  padding: 24px;
  box-shadow: var(--shadow-card);
}

.hot-courses-full {
  margin-bottom: 24px;
}

.hot-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px;
}

.hot-grid-wide {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
}

@media (max-width: 1200px) {
  .hot-grid,
  .hot-grid-wide {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 600px) {
  .hot-grid,
  .hot-grid-wide {
    grid-template-columns: 1fr;
  }
}

.hot-card {
  border-radius: 10px;
  overflow: hidden;
  background: var(--color-bg-page);
  cursor: pointer;
  transition: all 0.3s ease;
}

.hot-card:hover {
  transform: translateY(-3px);
  box-shadow: var(--shadow-md);
}

.hot-card-cover {
  height: 80px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.hot-card-body {
  padding: 12px;
}

.hot-card-name {
  font-size: 13px;
  font-weight: 500;
  color: var(--color-text-primary);
  margin-bottom: 6px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.hot-card-meta {
  font-size: 12px;
  color: var(--color-text-secondary);
  display: flex;
  align-items: center;
  gap: 4px;
}

/* ===== 4. 图表区域 ===== */
.chart-section {
  margin-top: 4px;
}

.chart-card {
  border-radius: 14px !important;
}

.chart-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: var(--color-text-primary);
}

/* ===== 排名徽章 ===== */
.rank-badge {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: bold;
  color: #fff;
  background: #909399;
}

.rank-1 { background: #FFD700; }
.rank-2 { background: #C0C0C0; }
.rank-3 { background: #CD7F32; }

/* ===== 选课趋势说明 ===== */
.enrollment-trend-note {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 12px;
  padding: 10px 14px;
  background: #F0F9FF;
  border-radius: 8px;
  font-size: 12px;
  color: #6B7280;
  line-height: 1.5;
}

/* ===== 选课动态 ===== */
.enrollment-dynamics {
  margin-top: 20px;
  padding: 24px;
  background: var(--color-bg-card);
  border-radius: 14px;
  box-shadow: var(--shadow-card);
}

.section-desc {
  font-size: 13px;
  color: var(--color-text-secondary);
}

.dynamics-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

@media (max-width: 768px) {
  .dynamics-grid {
    grid-template-columns: 1fr;
  }
}

.dynamics-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 16px;
  border-radius: 10px;
  background: var(--color-bg-page);
  cursor: pointer;
  transition: all 0.25s ease;
}

.dynamics-card:hover {
  background: var(--color-primary-lighter);
  transform: translateX(4px);
}

.dynamics-card-rank {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: bold;
  color: #fff;
  background: #909399;
  flex-shrink: 0;
}

.dynamics-card-rank.rank-1 { background: #FFD700; }
.dynamics-card-rank.rank-2 { background: #C0C0C0; }
.dynamics-card-rank.rank-3 { background: #CD7F32; }

.dynamics-card-info {
  flex: 1;
  min-width: 0;
}

.dynamics-card-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-primary);
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.dynamics-card-meta {
  font-size: 12px;
  color: var(--color-text-secondary);
  display: flex;
  align-items: center;
  gap: 12px;
}

.dynamics-card-rating {
  color: #FAAD14;
  display: flex;
  align-items: center;
  gap: 2px;
}

.dynamics-card-arrow {
  color: var(--color-text-secondary);
  font-size: 14px;
  opacity: 0;
  transition: opacity 0.2s ease;
}

.dynamics-card:hover .dynamics-card-arrow {
  opacity: 1;
}

/* ===== 管理员热门课程表格可点击 ===== */
.hot-table-name {
  cursor: pointer;
  color: var(--color-text-primary);
  transition: color 0.2s ease;
}

.hot-table-name:hover {
  color: var(--color-primary);
}

/* ===== 5. AI 助手悬浮按钮 ===== */
.ai-fab {
  position: fixed;
  right: 36px;
  bottom: 36px;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: var(--color-primary);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 6px 20px rgba(24, 144, 255, 0.35);
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  z-index: 999;
}

.ai-fab:hover {
  transform: scale(1.15);
  box-shadow: 0 8px 28px rgba(24, 144, 255, 0.45);
}

/* ===== 入场动画 ===== */
@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.animate-fade-in {
  animation: fadeInUp 0.5s ease-out;
}
</style>
