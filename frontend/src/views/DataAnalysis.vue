<template>
  <div class="page-container">
    <div class="page-title">
      <el-icon :size="24"><DataLine /></el-icon>
      <span>数据分析</span>
    </div>

    <!-- ========== 管理员视图 ========== -->
    <template v-if="isAdmin">
      <!-- 第一行：分类分布 + 难度分布 -->
      <el-row :gutter="20">
        <el-col :xs="24" :lg="12">
          <div class="section-card chart-card animate-fade-in">
            <div class="chart-header">
              <el-icon size="18"><PieChart /></el-icon>
              <span>课程分类分布</span>
            </div>
            <div ref="catChart" style="height:320px"></div>
          </div>
        </el-col>
        <el-col :xs="24" :lg="12">
          <div class="section-card chart-card animate-fade-in" style="animation-delay: 0.1s">
            <div class="chart-header">
              <el-icon size="18"><Histogram /></el-icon>
              <span>课程难度分布</span>
            </div>
            <div ref="diffChart" style="height:320px"></div>
          </div>
        </el-col>
      </el-row>

      <!-- 第二行：选课趋势 -->
      <el-row :gutter="20" style="margin-top: 20px">
        <el-col :span="24">
          <div class="section-card chart-card animate-fade-in" style="animation-delay: 0.15s">
            <div class="chart-header">
              <el-icon size="18"><TrendCharts /></el-icon>
              <span>选课趋势（近12个月）</span>
            </div>
            <div ref="trendChart" style="height:320px"></div>
          </div>
        </el-col>
      </el-row>

      <!-- 第三行：考试通过率 + 用户类型 -->
      <el-row :gutter="20" style="margin-top: 20px">
        <el-col :xs="24" :lg="12">
          <div class="section-card chart-card animate-fade-in" style="animation-delay: 0.2s">
            <div class="chart-header">
              <el-icon size="18"><TrendCharts /></el-icon>
              <span>考试通过率趋势</span>
            </div>
            <div ref="passChart" style="height:320px"></div>
          </div>
        </el-col>
        <el-col :xs="24" :lg="12">
          <div class="section-card chart-card animate-fade-in" style="animation-delay: 0.25s">
            <div class="chart-header">
              <el-icon size="18"><User /></el-icon>
              <span>用户类型分布</span>
            </div>
            <div ref="userChart" style="height:320px"></div>
          </div>
        </el-col>
      </el-row>
    </template>

    <!-- ========== 教师视图 ========== -->
    <template v-if="isTeacher">
      <!-- 教师统计卡片 -->
      <el-row :gutter="20">
        <el-col :xs="24" :sm="12" :md="8" v-for="stat in teacherStats" :key="stat.label">
          <div class="section-card stat-card animate-fade-in">
            <div class="stat-value">{{ stat.value }}</div>
            <div class="stat-label">{{ stat.label }}</div>
          </div>
        </el-col>
      </el-row>

      <!-- 第一行：课程分类分布 + 课程难度分布 -->
      <el-row :gutter="20" style="margin-top: 20px">
        <el-col :xs="24" :lg="12">
          <div class="section-card chart-card animate-fade-in">
            <div class="chart-header">
              <el-icon size="18"><PieChart /></el-icon>
              <span>我的课程分类分布</span>
            </div>
            <div ref="catChart" style="height:320px"></div>
          </div>
        </el-col>
        <el-col :xs="24" :lg="12">
          <div class="section-card chart-card animate-fade-in" style="animation-delay: 0.1s">
            <div class="chart-header">
              <el-icon size="18"><Histogram /></el-icon>
              <span>我的课程难度分布</span>
            </div>
            <div ref="diffChart" style="height:320px"></div>
          </div>
        </el-col>
      </el-row>

      <!-- 第二行：选课趋势 -->
      <el-row :gutter="20" style="margin-top: 20px">
        <el-col :span="24">
          <div class="section-card chart-card animate-fade-in" style="animation-delay: 0.15s">
            <div class="chart-header">
              <el-icon size="18"><TrendCharts /></el-icon>
              <span>我的课程选课趋势（近12个月）</span>
            </div>
            <div ref="trendChart" style="height:320px"></div>
          </div>
        </el-col>
      </el-row>
    </template>

    <!-- ========== 学生视图 ========== -->
    <template v-if="isStudent">
      <!-- 学生学习统计卡片 -->
      <el-row :gutter="20">
        <el-col :xs="24" :sm="8" v-for="stat in studentStats" :key="stat.label">
          <div class="section-card stat-card animate-fade-in">
            <div class="stat-value">{{ stat.value }}</div>
            <div class="stat-label">{{ stat.label }}</div>
          </div>
        </el-col>
      </el-row>

      <!-- 第一行：我的成绩分布 + 选课趋势 -->
      <el-row :gutter="20" style="margin-top: 20px">
        <el-col :xs="24" :lg="12">
          <div class="section-card chart-card animate-fade-in">
            <div class="chart-header">
              <el-icon size="18"><PieChart /></el-icon>
              <span>我的成绩分布</span>
            </div>
            <div ref="gradeChart" style="height:320px"></div>
          </div>
        </el-col>
        <el-col :xs="24" :lg="12">
          <div class="section-card chart-card animate-fade-in" style="animation-delay: 0.1s">
            <div class="chart-header">
              <el-icon size="18"><TrendCharts /></el-icon>
              <span>我的选课趋势（近12个月）</span>
            </div>
            <div ref="trendChart" style="height:320px"></div>
          </div>
        </el-col>
      </el-row>
    </template>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed } from 'vue'
import * as echarts from 'echarts'
import { dashboardAPI, examRecordAPI, studentCourseAPI } from '@/api'
import { useUserStore } from '@/stores/user'
import { DataLine, PieChart, Histogram, TrendCharts, User } from '@element-plus/icons-vue'

const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin())
const isTeacher = computed(() => userStore.isTeacher())
const isStudent = computed(() => userStore.isStudent())
const userId = computed(() => userStore.userInfo?.userId)

const catChart = ref(null)
const diffChart = ref(null)
const trendChart = ref(null)
const passChart = ref(null)
const userChart = ref(null)
const gradeChart = ref(null)
const charts = []

const teacherStats = ref([
  { label: '我的课程数', value: 0 },
  { label: '学生总人数', value: 0 },
  { label: '平均完成率', value: '0%' }
])

const studentStats = ref([
  { label: '在学课程数', value: 0 },
  { label: '已完成课程数', value: 0 },
  { label: '平均成绩', value: 0 }
])

const themeColors = ['#1890FF', '#36CFC9', '#00B96B', '#FAAD14', '#FF6B9D', '#722ED1', '#FF4D4F', '#13C2C2']

// 初始化课程分类饼图
const initCategoryPie = (data, titlePrefix = '') => {
  if (!catChart.value) return
  const chart = echarts.init(catChart.value)
  charts.push(chart)
  chart.setOption({
    tooltip: { trigger: 'item', backgroundColor: 'rgba(255,255,255,0.96)', borderColor: '#E5E7EB', textStyle: { color: '#333' } },
    legend: { bottom: 0, left: 'center', icon: 'circle', itemWidth: 10, itemHeight: 10 },
    series: [{
      type: 'pie',
      radius: ['40%', '70%'],
      center: ['50%', '45%'],
      avoidLabelOverlap: false,
      itemStyle: { borderRadius: 8, borderColor: '#fff', borderWidth: 2 },
      label: { show: false },
      emphasis: { label: { show: true, fontSize: 14, fontWeight: 'bold' } },
      data: data.map((item, i) => ({
        value: item.value,
        name: item.name,
        itemStyle: { color: themeColors[i % themeColors.length] }
      }))
    }]
  })
}

// 初始化难度分布柱状图
const initDifficultyBar = (data) => {
  if (!diffChart.value) return
  const chart = echarts.init(diffChart.value)
  charts.push(chart)
  chart.setOption({
    tooltip: { trigger: 'axis', backgroundColor: 'rgba(255,255,255,0.96)', borderColor: '#E5E7EB', textStyle: { color: '#333' } },
    grid: { left: '3%', right: '4%', bottom: '3%', top: '10%', containLabel: true },
    xAxis: { type: 'category', data: data.map(d => d.name), axisLine: { lineStyle: { color: '#E5E7EB' } }, axisLabel: { color: '#9CA3AF' } },
    yAxis: { type: 'value', axisLine: { show: false }, splitLine: { lineStyle: { color: '#F3F4F6' } }, axisLabel: { color: '#9CA3AF' } },
    series: [{
      type: 'bar',
      data: data.map(d => d.value),
      itemStyle: { color: '#1890FF', borderRadius: [6, 6, 0, 0] },
      barWidth: '50%'
    }]
  })
}

// 初始化选课趋势折线图
const initEnrollmentTrend = (data) => {
  if (!trendChart.value) return
  const chart = echarts.init(trendChart.value)
  charts.push(chart)

  // 检查是否全为0
  const hasData = data && data.length > 0 && data.some(d => d.count > 0)

  if (!hasData) {
    chart.setOption({
      title: {
        text: '暂无选课趋势数据',
        left: 'center',
        top: 'center',
        textStyle: { color: '#9CA3AF', fontSize: 14, fontWeight: 'normal' }
      }
    })
    return
  }

  // 动态计算Y轴最大值，确保至少为合理范围
  const maxCount = Math.max(...data.map(d => d.count))
  const yMax = Math.max(Math.ceil(maxCount * 1.2), 1) // 留20%空间，最小为1

  chart.setOption({
    tooltip: { trigger: 'axis', backgroundColor: 'rgba(255,255,255,0.96)', borderColor: '#E5E7EB', textStyle: { color: '#333' } },
    grid: { left: '3%', right: '4%', bottom: '3%', top: '10%', containLabel: true },
    xAxis: { type: 'category', data: data.map(d => d.month), axisLine: { lineStyle: { color: '#E5E7EB' } }, axisLabel: { color: '#9CA3AF' } },
    yAxis: { type: 'value', max: yMax, minInterval: 1, axisLine: { show: false }, splitLine: { lineStyle: { color: '#F3F4F6' } }, axisLabel: { color: '#9CA3AF' } },
    series: [{
      type: 'line',
      data: data.map(d => d.count),
      smooth: true,
      symbol: 'circle',
      symbolSize: 8,
      lineStyle: { color: '#1890FF', width: 3 },
      itemStyle: { color: '#1890FF', borderColor: '#fff', borderWidth: 2 },
      areaStyle: {
        color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [{ offset: 0, color: 'rgba(24,144,255,0.25)' }, { offset: 1, color: 'rgba(24,144,255,0.02)' }]
        }
      }
    }]
  })
}

// 生成学生个人选课趋势数据（按月统计该学生的选课数）
const generateStudentTrend = (scList) => {
  const trend = []
  const now = new Date()
  for (let i = 11; i >= 0; i--) {
    const d = new Date(now.getFullYear(), now.getMonth() - i, 1)
    const year = d.getFullYear()
    const month = String(d.getMonth() + 1).padStart(2, '0')
    const label = `${year}-${month}`
    // 统计该月 enrollTime 的选课数
    const count = scList.filter(item => {
      if (!item.enrollTime) return false
      const enrollDate = new Date(item.enrollTime)
      return enrollDate.getFullYear() === year && enrollDate.getMonth() + 1 === d.getMonth() + 1
    }).length
    trend.push({ month: label, count })
  }
  return trend
}

// 初始化考试通过率趋势
const initExamPassTrend = (data) => {
  if (!passChart.value) return
  const chart = echarts.init(passChart.value)
  charts.push(chart)
  chart.setOption({
    tooltip: { trigger: 'axis', backgroundColor: 'rgba(255,255,255,0.96)', borderColor: '#E5E7EB', textStyle: { color: '#333' } },
    grid: { left: '3%', right: '4%', bottom: '3%', top: '10%', containLabel: true },
    xAxis: { type: 'category', data: data.map(d => d.month), axisLine: { lineStyle: { color: '#E5E7EB' } }, axisLabel: { color: '#9CA3AF' } },
    yAxis: { type: 'value', name: '通过率(%)', axisLine: { show: false }, splitLine: { lineStyle: { color: '#F3F4F6' } }, axisLabel: { color: '#9CA3AF' } },
    series: [{
      type: 'line',
      data: data.map(d => d.passRate),
      smooth: true,
      symbol: 'circle',
      symbolSize: 8,
      lineStyle: { color: '#FAAD14', width: 3 },
      itemStyle: { color: '#FAAD14', borderColor: '#fff', borderWidth: 2 },
      areaStyle: {
        color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [{ offset: 0, color: 'rgba(250,173,20,0.25)' }, { offset: 1, color: 'rgba(250,173,20,0.02)' }]
        }
      }
    }]
  })
}

// 初始化用户类型分布
const initUserTypePie = (data) => {
  if (!userChart.value) return
  const chart = echarts.init(userChart.value)
  charts.push(chart)
  chart.setOption({
    tooltip: { trigger: 'item', backgroundColor: 'rgba(255,255,255,0.96)', borderColor: '#E5E7EB', textStyle: { color: '#333' } },
    legend: { bottom: 0, left: 'center', icon: 'circle', itemWidth: 10, itemHeight: 10 },
    series: [{
      type: 'pie',
      radius: '65%',
      center: ['50%', '45%'],
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
      label: { formatter: '{b}\n{d}%', color: '#4B5563' },
      data: data.map((item, i) => ({
        value: item.value,
        name: item.name,
        itemStyle: { color: themeColors[i % themeColors.length] }
      }))
    }]
  })
}

// 初始化学生成绩分布
const initGradeDistribution = (records) => {
  if (!gradeChart.value) return
  const ranges = [
    { name: '优秀(90-100)', min: 90, max: 100, color: '#00B96B' },
    { name: '良好(80-89)', min: 80, max: 89, color: '#1890FF' },
    { name: '中等(70-79)', min: 70, max: 79, color: '#FAAD14' },
    { name: '及格(60-69)', min: 60, max: 69, color: '#FF6B9D' },
    { name: '不及格(<60)', min: 0, max: 59, color: '#FF4D4F' }
  ]
  const distribution = ranges.map(r => ({
    ...r,
    value: records.filter(item => {
      const score = item.score ?? item.totalScore ?? 0
      return score >= r.min && score <= r.max
    }).length
  }))

  // 检查是否全为0（无成绩数据）
  const hasData = distribution.some(d => d.value > 0)

  const chart = echarts.init(gradeChart.value)
  charts.push(chart)

  if (!hasData) {
    // 无数据时显示空状态提示
    chart.setOption({
      title: {
        text: '暂无成绩数据',
        left: 'center',
        top: 'center',
        textStyle: { color: '#9CA3AF', fontSize: 14, fontWeight: 'normal' }
      }
    })
  } else {
    // 只显示有数据的分类，避免饼图出现过多0值切片
    const filteredData = distribution.filter(d => d.value > 0)
    chart.setOption({
      tooltip: { trigger: 'item', backgroundColor: 'rgba(255,255,255,0.96)', borderColor: '#E5E7EB', textStyle: { color: '#333' } },
      legend: {
        bottom: 0, left: 'center', icon: 'circle', itemWidth: 10, itemHeight: 10,
        data: distribution.map(d => d.name) // 图例始终显示5个分类
      },
      series: [{
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: false,
        itemStyle: { borderRadius: 8, borderColor: '#fff', borderWidth: 2 },
        label: { show: false },
        emphasis: { label: { show: true, fontSize: 14, fontWeight: 'bold' } },
        data: filteredData.map(d => ({
          value: d.value,
          name: d.name,
          itemStyle: { color: d.color }
        }))
      }]
    })
  }
}

onMounted(async () => {
  try {
    if (isAdmin.value) {
      // ========== 管理员：加载全部图表 ==========
      const [catData, diffData, trendData, passData, userData] = await Promise.all([
        dashboardAPI.categoryPie(),
        dashboardAPI.difficultyBar(),
        dashboardAPI.enrollmentTrend(),
        dashboardAPI.examPassTrend(),
        dashboardAPI.userTypePie()
      ])
      initCategoryPie(catData.data)
      initDifficultyBar(diffData.data)
      initEnrollmentTrend(trendData.data)
      initExamPassTrend(passData.data)
      initUserTypePie(userData.data)
    } else if (isTeacher.value) {
      // ========== 教师：加载教师相关数据 ==========
      const teacherData = await dashboardAPI.teacherHome(userId.value).catch(e => { console.error('teacherHome失败:', e); return { data: null } })
      const catData = await dashboardAPI.teacherCategoryPie(userId.value).catch(e => { console.error('teacherCategoryPie失败:', e); return { data: [] } })
      const diffData = await dashboardAPI.teacherDifficultyBar(userId.value).catch(e => { console.error('teacherDifficultyBar失败:', e); return { data: [] } })
      const trendData = await dashboardAPI.teacherEnrollmentTrend(userId.value).catch(e => { console.error('teacherEnrollmentTrend失败:', e); return { data: [] } })
      // 填充教师统计卡片
      if (teacherData.data) {
        const d = teacherData.data
        teacherStats.value = [
          { label: '我的课程数', value: d.myCourseCount ?? 0 },
          { label: '学生总人数', value: d.totalEnroll ?? 0 },
          { label: '平均评分', value: d.avgRating ?? 0 }
        ]
      }
      initCategoryPie(catData.data, '我的')
      initDifficultyBar(diffData.data)
      initEnrollmentTrend(trendData.data)
    } else if (isStudent.value) {
      // ========== 学生：加载学生个人数据 ==========
      const studentId = userId.value
      const [studentData] = await Promise.all([
        dashboardAPI.studentHome(studentId)
      ])
      // 填充学生统计卡片
      if (studentData.data) {
        const d = studentData.data
        studentStats.value = [
          { label: '在学课程数', value: d.learningCount ?? d.myCourseCount ?? 0 },
          { label: '已完成课程数', value: d.completedCount ?? 0 },
          { label: '平均成绩', value: d.avgScore ?? 0 }
        ]
      }

      // 获取考试记录用于成绩分布（只统计真正的考试：章节测试=2、期末考试=3，排除随堂测验=1和课后作业=4）
      let examRecords = []
      try {
        const examRes = await examRecordAPI.records({ studentId: studentId, pageSize: 999 })
        examRecords = examRes.data?.records || examRes.data?.list || examRes.data || []
        examRecords = examRecords.filter(r => r.examType === 2 || r.examType === 3)
        initGradeDistribution(examRecords)
      } catch (e) {
        console.error('加载考试记录失败:', e)
        initGradeDistribution([])
      }

      // 获取学生个人选课趋势（基于学生的选课记录按月统计）
      try {
        const scRes = await studentCourseAPI.list({ studentId: studentId })
        const scList = scRes.data || []
        const trendData = generateStudentTrend(scList)
        initEnrollmentTrend(trendData)
      } catch (e) {
        console.error('加载选课趋势失败:', e)
        initEnrollmentTrend([])
      }
    }

    window.addEventListener('resize', handleResize)
  } catch (e) {
    console.error('加载数据分析失败:', e)
  }
})

const handleResize = () => charts.forEach(c => c.resize())

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  charts.forEach(c => c.dispose())
  charts.length = 0
})
</script>

<style scoped>
.chart-card {
  padding: var(--spacing-lg) var(--spacing-xl);
}

.chart-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--font-size-md);
  font-weight: var(--font-weight-semibold);
  color: var(--color-text-primary);
  margin-bottom: var(--spacing-md);
}

.stat-card {
  padding: 24px;
  text-align: center;
  transition: all 0.3s ease;
}

.stat-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-lg);
}

.stat-value {
  font-size: 32px;
  font-weight: 700;
  color: var(--primary-color, #1890FF);
  margin-bottom: 8px;
}

.stat-label {
  font-size: 14px;
  color: var(--text-secondary, #9CA3AF);
}

@media (max-width: 768px) {
  .chart-card {
    margin-bottom: var(--spacing-lg);
  }
}
</style>
