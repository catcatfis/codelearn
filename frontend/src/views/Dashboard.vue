<template>
  <div>
    <div class="page-title">
      <el-icon><DataLine /></el-icon> 数据看板
    </div>

    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stat-row">
      <el-col :xs="24" :sm="12" :md="6" v-for="(item, index) in stats" :key="index">
        <el-card class="stat-card-wrapper animate-fade-in" :style="{ animationDelay: `${index * 0.1}s` }">
          <div class="stat-card">
            <div class="stat-icon" :class="item.gradient">
              <el-icon size="28"><component :is="item.icon" /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-label">{{ item.label }}</div>
              <div class="stat-value">{{ item.value }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="20" style="margin-top: 24px">
      <el-col :xs="24" :md="16">
        <el-card class="animate-fade-in">
          <template #header>
            <div class="chart-header">
              <span><el-icon><TrendCharts /></el-icon> 近12个月选课趋势</span>
            </div>
          </template>
          <div ref="enrollmentChart" style="width:100%;height:320px"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="8">
        <el-card class="animate-fade-in" style="animation-delay: 0.2s">
          <template #header>
            <div class="chart-header">
              <span><el-icon><PieChart /></el-icon> 课程分类分布</span>
            </div>
          </template>
          <div ref="categoryChart" style="width:100%;height:320px"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 24px">
      <el-col :xs="24" :md="12">
        <el-card class="animate-fade-in" style="animation-delay: 0.3s">
          <template #header>
            <div class="chart-header">
              <span><el-icon><User /></el-icon> 用户类型分布</span>
            </div>
          </template>
          <div ref="userTypeChart" style="width:100%;height:300px"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card class="animate-fade-in" style="animation-delay: 0.4s">
          <template #header>
            <div class="chart-header">
              <span><el-icon><Trophy /></el-icon> 热门课程 Top5</span>
            </div>
          </template>
          <el-table :data="hotCourses" size="small" :show-header="false">
            <el-table-column width="50">
              <template #default="{ $index }">
                <div class="rank-badge" :class="`rank-${$index + 1}`">{{ $index + 1 }}</div>
              </template>
            </el-table-column>
            <el-table-column prop="name" label="课程名称" />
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
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { dashboardAPI } from '@/api'
import { DataLine, User, Collection, Trophy, Reading, TrendCharts, PieChart } from '@element-plus/icons-vue'

const enrollmentChart = ref(null)
const categoryChart = ref(null)
const userTypeChart = ref(null)
const stats = ref([
  { label: '用户总数', value: 0, icon: 'User', gradient: 'gradient-primary' },
  { label: '课程总数', value: 0, icon: 'Collection', gradient: 'gradient-success' },
  { label: '选课人次', value: 0, icon: 'Reading', gradient: 'gradient-warning' },
  { label: '考试平均分', value: 0, icon: 'Trophy', gradient: 'gradient-danger' }
])
const hotCourses = ref([])

let charts = []

const initCharts = async () => {
  try {
    await nextTick()

    const themeColor = '#2C5F2D'
    const colors = ['#2C5F2D', '#4A8F4B', '#67C23A', '#E6A23C', '#F56C6C', '#409EFF', '#909399']

    // 选课趋势图
    if (enrollmentChart.value) {
      const chart = echarts.init(enrollmentChart.value)
      const enrollmentRes = await dashboardAPI.enrollmentTrend()
      chart.setOption({
        tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
        grid: { left: '3%', right: '4%', bottom: '3%', top: '10%', containLabel: true },
        xAxis: { type: 'category', data: enrollmentRes.data.map(item => item.month), axisLine: { lineStyle: { color: '#ddd' } }, axisLabel: { color: '#666' } },
        yAxis: { type: 'value', axisLine: { show: false }, splitLine: { lineStyle: { color: '#f0f0f0' } }, axisLabel: { color: '#666' } },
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
              colorStops: [{ offset: 0, color: 'rgba(44, 95, 45, 0.3)' }, { offset: 1, color: 'rgba(44, 95, 45, 0.02)' }]
            }
          }
        }]
      })
      charts.push(chart)
    }

    // 课程分类饼图
    if (categoryChart.value) {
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

    // 用户类型饼图
    if (userTypeChart.value) {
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
          label: { formatter: '{b}\n{d}%', color: '#666' },
          data: userTypeRes.data.map((item, i) => ({
            value: item.value,
            name: item.name,
            itemStyle: { color: [themeColor, '#4A8F4B', '#67C23A'][i % 3] }
          }))
        }]
      })
      charts.push(chart)
    }
  } catch (e) {
    console.error('初始化图表失败:', e)
  }
}

const loadData = async () => {
  try {
    const statsRes = await dashboardAPI.overview()
    const d = statsRes.data
    const userStats = d.userStats || {}
    stats.value[0].value = userStats.totalUsers || 0
    stats.value[1].value = d.totalCourses || 0
    stats.value[2].value = d.totalEnrollments || 0
    stats.value[3].value = d.avgScore || 0

    const hotRes = await dashboardAPI.topCourses()
    hotCourses.value = hotRes.data || []
  } catch (e) {
    console.error('Dashboard load error:', e)
  }
}

const handleResize = () => charts.forEach(c => c.resize())

onMounted(async () => {
  await loadData()
  await initCharts()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  charts.forEach(c => c.dispose())
  charts = []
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

.stat-row {
  margin-bottom: 8px;
}

.stat-card-wrapper {
  border: none !important;
  box-shadow: var(--shadow-sm) !important;
  transition: all 0.3s ease;
}

.stat-card-wrapper:hover {
  box-shadow: var(--shadow-md) !important;
  transform: translateY(-2px);
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 8px 4px;
}

.stat-icon {
  width: 56px;
  height: 56px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 24px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  flex-shrink: 0;
}

.stat-info .stat-label {
  color: var(--text-muted);
  font-size: 14px;
  margin-bottom: 6px;
}

.stat-info .stat-value {
  font-size: 28px;
  font-weight: bold;
  color: var(--text-primary);
  line-height: 1;
}

.chart-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: var(--text-primary);
}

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

.rank-1 { background: linear-gradient(135deg, #FFD700, #FFA500); }
.rank-2 { background: linear-gradient(135deg, #C0C0C0, #A0A0A0); }
.rank-3 { background: linear-gradient(135deg, #CD7F32, #B87333); }
</style>
