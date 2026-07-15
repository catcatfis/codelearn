<template>
  <div class="page-container">
    <div class="page-title">
      <el-icon><Trophy /></el-icon>
      考试管理
    </div>

    <!-- Tab 切换 -->
    <div class="tabs-bar">
      <button :class="['tab-btn', { active: examTab === 'exam' }]" @click="examTab = 'exam'; fetchData()">
        <el-icon :size="16"><EditPen /></el-icon> 考试
      </button>
      <button :class="['tab-btn', { active: examTab === 'homework' }]" @click="examTab = 'homework'; fetchData()">
        <el-icon :size="16"><Document /></el-icon> 作业
      </button>
    </div>

    <div class="section-card animate-fade-in">
      <div class="section-header">
        <div class="section-title-group">
          <span class="section-title">{{ examTab === 'exam' ? '考试列表' : '作业列表' }}</span>
        </div>
        <div class="header-actions">
          <el-button v-if="!userStore.isStudent() && userStore.hasPermission('exam:add')" type="primary" @click="openDialog()">
            {{ examTab === 'exam' ? '创建考试' : '布置作业' }}
          </el-button>
        </div>
      </div>

      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column label="名称" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">
            <div class="exam-name-cell">
              <span class="exam-name-text">{{ row.examName }}</span>
              <el-tag size="small" :type="row.examType === 4 ? 'info' : ''" class="exam-type-tag">
                {{ examTypeLabel(row.examType) }}
              </el-tag>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="courseName" label="所属课程" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ row.courseName || '-' }}</template>
        </el-table-column>

        <el-table-column label="分数" min-width="70" align="center">
          <template #default="{ row }">
            <b>{{ row.totalScore }}</b><span style="font-size:12px;color:var(--color-text-secondary)">分</span>
          </template>
        </el-table-column>

        <el-table-column label="时长" min-width="85" align="center">
          <template #default="{ row }">
            <span>{{ row.duration }}</span><span style="font-size:12px;color:var(--color-text-secondary)">分钟</span>
          </template>
        </el-table-column>

        <el-table-column label="难度" min-width="75" align="center">
          <template #default="{ row }">
            <span :class="`difficulty-dot difficulty-${row.difficulty}`"></span>
            {{ ['', '简单', '中等', '困难'][row.difficulty] || '未知' }}
          </template>
        </el-table-column>

        <el-table-column label="状态" min-width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : row.status === 2 ? 'info' : 'warning'" size="small" round>
              {{ row.status === 1 ? '进行中' : row.status === 2 ? '已结束' : '未开始' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column v-if="userStore.isStudent()" label="成绩" min-width="100" align="center">
          <template #default="{ row }">
            <template v-if="isSubmitted(row.id)">
              <el-tag :type="examScores[row.id]?.isPassed === 1 ? 'success' : 'danger'" size="small">
                {{ examScores[row.id]?.score ?? '-' }}/{{ row.totalScore }}
              </el-tag>
            </template>
            <template v-else>-</template>
          </template>
        </el-table-column>

        <el-table-column label="操作" min-width="140" align="center">
          <template #default="{ row }">
            <template v-if="!userStore.isStudent()">
              <div class="action-btns">
                <div class="action-cell">
                  <el-button v-if="userStore.hasPermission('exam:edit')" size="small" type="primary" link @click="openDialog(row)">编辑</el-button>
                </div>
                <div class="action-cell">
                  <el-button size="small" type="success" link @click="viewScores(row)">成绩</el-button>
                </div>
                <div class="action-cell">
                  <el-button v-if="userStore.hasPermission('exam:grade')" size="small" type="success" link @click="$router.push(`/exam/grade/${row.id}`)">批改</el-button>
                </div>
                <div class="action-cell">
                  <el-button v-if="userStore.hasPermission('exam:delete')" size="small" type="danger" link @click="handleDelete(row.id)">删除</el-button>
                </div>
              </div>
            </template>
            <template v-else>
              <template v-if="isSubmitted(row.id)">
                <el-button size="small" type="primary" link @click="openReview(row)">查看试题</el-button>
              </template>
              <el-button v-else-if="row.status === 1" size="small" type="primary" round @click="$router.push(`/exam/take/${row.id}`)">
                {{ row.examType === 4 ? '完成作业' : '参加考试' }}
              </el-button>
              <span v-else-if="row.status === 2" class="exam-ended-text">已结束</span>
              <span v-else>-</span>
            </template>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination style="margin-top:20px;justify-content:flex-end" v-model:current-page="query.page" :page-size="query.size" :total="total" layout="total, prev, pager, next" @current-change="fetchData" />
    </div>

    <!-- 创建/编辑对话框 -->
    <el-dialog :title="dialogTitle" v-model="dialogVisible" width="800px" :close-on-click-modal="false">
      <el-form :model="form" label-width="80px">
        <el-form-item label="所属课程" required>
          <el-select v-model="form.courseId" placeholder="请选择课程" style="width: 100%">
            <el-option v-for="c in courses" :key="c.id" :label="c.courseName" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="名称"><el-input v-model="form.examName" /></el-form-item>
        <!-- 类型：考试Tab显示下拉，作业Tab隐藏并固定为课后作业 -->
        <el-form-item label="类型" v-if="examTab !== 'homework'">
          <el-select v-model="form.examType">
            <el-option label="随堂测验" :value="1" />
            <el-option label="章节测试" :value="2" />
            <el-option label="期末考试" :value="3" />
            <el-option label="课后作业" :value="4" />
          </el-select>
        </el-form-item>

        <el-form-item label="总分"><el-input-number v-model="form.totalScore" :min="0" /></el-form-item>
        <el-form-item label="及格线"><el-input-number v-model="form.passScore" :min="0" /></el-form-item>

        <!-- 时长计算方式 -->
        <el-form-item label="计算方式">
          <el-radio-group v-model="form.durationMode">
            <el-radio value="duration">按时长</el-radio>
            <el-radio value="timeRange">按时间区间</el-radio>
          </el-radio-group>
        </el-form-item>

        <!-- 按时长：手动输入时长，结束时间自动计算 -->
        <template v-if="form.durationMode === 'duration'">
          <el-form-item label="时长(分钟)"><el-input-number v-model="form.duration" :min="0" /></el-form-item>
          <el-form-item label="开始时间"><el-date-picker v-model="form.startTime" type="datetime" placeholder="选择开始时间" style="width: 100%" value-format="YYYY-MM-DD HH:mm:ss" /></el-form-item>
          <el-form-item label="结束时间"><el-input :value="endTimeDisplay" disabled /></el-form-item>
        </template>

        <!-- 按时间区间：选择开始和结束时间，时长自动计算 -->
        <template v-if="form.durationMode === 'timeRange'">
          <el-form-item label="开始时间"><el-date-picker v-model="form.startTime" type="datetime" placeholder="选择开始时间" style="width: 100%" value-format="YYYY-MM-DD HH:mm:ss" /></el-form-item>
          <el-form-item label="结束时间"><el-date-picker v-model="form.endTime" type="datetime" placeholder="选择结束时间" style="width: 100%" value-format="YYYY-MM-DD HH:mm:ss" /></el-form-item>
          <el-form-item label="时长(分钟)"><el-input-number v-model="form.duration" :min="0" disabled /></el-form-item>
        </template>

        <el-form-item label="难度"><el-select v-model="form.difficulty"><el-option label="简单" :value="1" /><el-option label="中等" :value="2" /><el-option label="困难" :value="3" /></el-select></el-form-item>
      </el-form>

      <el-divider content-position="left">题目列表</el-divider>
      <div class="questions-editor">
        <el-button type="primary" size="small" @click="addQuestion" style="margin-bottom:12px">+ 添加题目</el-button>
        <div v-for="(q, qIdx) in editingQuestions" :key="qIdx" class="question-edit-item">
          <div class="question-edit-header">
            <span class="question-edit-number">第 {{ qIdx + 1 }} 题</span>
            <el-button type="danger" size="small" link @click="removeQuestion(qIdx)">删除</el-button>
          </div>
          <el-form label-width="60px" size="small">
            <el-form-item label="题型">
              <el-select v-model="q.type" style="width: 200px">
                <el-option label="单选题" :value="1" /><el-option label="多选题" :value="2" />
                <el-option label="判断题" :value="3" /><el-option label="填空题" :value="4" />
                <el-option label="简答题" :value="5" />
              </el-select>
            </el-form-item>
            <el-form-item label="题干"><el-input v-model="q.questionText" type="textarea" :rows="2" placeholder="请输入题干" /></el-form-item>
            <el-form-item v-if="q.type === 1 || q.type === 2" label="选项">
              <div class="options-editor">
                <div v-for="(opt, oIdx) in q.options" :key="oIdx" class="option-edit-row">
                  <el-tag size="small" type="info">{{ String.fromCharCode(65 + oIdx) }}</el-tag>
                  <el-input v-model="q.options[oIdx]" placeholder="请输入选项" style="flex:1" />
                </div>
              </div>
            </el-form-item>
            <el-form-item v-if="q.type === 3" label="答案">
              <el-radio-group v-model="q.answer"><el-radio value="正确">正确</el-radio><el-radio value="错误">错误</el-radio></el-radio-group>
            </el-form-item>
            <el-form-item v-if="q.type === 1 || q.type === 2" label="答案">
              <el-select v-if="q.type === 1" v-model="q.answer" style="width: 100%">
                <el-option v-for="(opt, oIdx) in q.options" :key="oIdx" :label="opt" :value="String.fromCharCode(65 + oIdx)" />
              </el-select>
              <el-checkbox-group v-else v-model="q.multiAnswer" @change="(val) => q.answer = val.sort().join(',')">
                <el-checkbox v-for="(opt, oIdx) in q.options" :key="oIdx" :label="String.fromCharCode(65 + oIdx)" :value="String.fromCharCode(65 + oIdx)">{{ opt }}</el-checkbox>
              </el-checkbox-group>
            </el-form-item>
            <el-form-item v-if="q.type === 4" label="答案"><el-input v-model="q.answer" placeholder="请输入填空答案" /></el-form-item>
            <el-form-item v-if="q.type === 5" label="答案"><el-input v-model="q.answer" type="textarea" :rows="2" placeholder="请输入参考答案" /></el-form-item>
            <el-form-item label="分值"><el-input-number v-model="q.score" :min="1" :max="100" /></el-form-item>
          </el-form>
        </div>
        <el-empty v-if="editingQuestions.length === 0" description="暂无题目，请点击上方按钮添加" :image-size="60" />
      </div>
      <template #footer><el-button @click="dialogVisible = false">取消</el-button><el-button type="primary" @click="handleSave">确定</el-button></template>
    </el-dialog>

    <!-- 成绩查看对话框 -->
    <el-dialog v-model="scoreDialogVisible" :title="`「${currentExamName}」成绩列表`" width="700px" destroy-on-close>
      <el-table :data="scoreList" v-loading="scoreLoading" stripe border>
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="studentName" label="学生姓名" min-width="120" />
        <el-table-column prop="score" label="得分" width="100" align="center">
          <template #default="{ row }"><span :style="{ color: row.isPassed === 1 ? '#00B96B' : '#F56C6C', fontWeight: 600 }">{{ ((row.score || 0) + (row.subjectiveScore || 0)).toFixed(2) }}</span></template>
        </el-table-column>
        <el-table-column prop="isPassed" label="状态" width="90" align="center">
          <template #default="{ row }"><el-tag v-if="row.isPassed === 1" type="success" size="small">及格</el-tag><el-tag v-else type="danger" size="small">不及格</el-tag></template>
        </el-table-column>
        <el-table-column prop="submitTime" label="提交时间" min-width="160"><template #default="{ row }">{{ row.submitTime ? formatDateTime(row.submitTime) : '-' }}</template></el-table-column>
        <el-table-column label="用时" width="100" align="center"><template #default="{ row }">{{ formatDuration(row.startTime, row.submitTime) }}</template></el-table-column>
      </el-table>
      <el-empty v-if="!scoreLoading && scoreList.length === 0" description="暂无学生成绩" />
    </el-dialog>

    <!-- 试题回顾对话框 -->
    <el-dialog v-model="reviewDialogVisible" :title="`试题回顾 - ${reviewData.examName || ''}`" width="750px" destroy-on-close>
      <div v-if="reviewLoading" v-loading="reviewLoading" style="min-height:200px"></div>
      <template v-else>
        <div class="review-summary">
          <span>得分：<b :style="{ color: reviewData.isPassed === 1 ? '#00B96B' : '#F56C6C' }">{{ reviewData.studentScore }}</b> / {{ reviewData.totalScore }}</span>
          <span style="margin-left:16px">及格线：{{ reviewData.passScore }}</span>
          <el-tag :type="reviewData.isPassed === 1 ? 'success' : 'danger'" size="small" style="margin-left:12px">
            {{ reviewData.isPassed === 1 ? '已通过' : '未通过' }}
          </el-tag>
        </div>
        <div v-for="(q, i) in reviewData.questions" :key="i" class="review-q-item" :class="q.correct === true ? 'review-correct' : q.correct === false ? 'review-wrong' : 'review-pending'">
          <div class="review-q-header">
            <span class="review-q-index">{{ i + 1 }}.</span>
            <span class="review-q-text">{{ q.questionText }}</span>
            <el-tag size="small" :type="q.type === 4 || q.type === 5 ? (q.correct === true ? 'success' : 'info') : (q.correct ? 'success' : 'danger')">
              {{ ['','单选','多选','判断','填空','简答'][q.type] || '' }}
              {{ q.type === 4 || q.type === 5 ? (q.correct === true ? '已批改' : '待批改') : (q.correct ? '正确' : '错误') }}
            </el-tag>
          </div>
          <div v-if="q.options && Array.isArray(q.options)" class="review-q-options">
            <p v-for="(opt, j) in q.options" :key="j"
               :class="['review-opt', getReviewOptClass(q, String.fromCharCode(65 + j))]">
              {{ String.fromCharCode(65 + j) }}. {{ opt }}
              <span v-if="q.correctAnswer === String.fromCharCode(65 + j) && q.studentAnswer === String.fromCharCode(65 + j)" class="review-mark-correct">（你的答案 ✓）</span>
              <span v-else-if="q.correctAnswer === String.fromCharCode(65 + j)" class="review-mark-correct">（正确答案）</span>
              <span v-else-if="q.studentAnswer === String.fromCharCode(65 + j)" class="review-mark-wrong">（你的答案 ✗）</span>
            </p>
          </div>
          <div v-else class="review-q-text-answer">
            <p>你的答案：<span :class="q.correct === true ? 'review-correct-text' : q.correct === false ? 'review-wrong-text' : ''">{{ q.studentAnswer || '未作答' }}</span></p>
            <p>参考答案：<span class="review-correct-text">{{ q.correctAnswer || '暂无' }}</span></p>
          </div>
          <p class="review-q-score">得分：{{ (q.type === 4 || q.type === 5) && q.correct !== true ? '待批改' : q.earnedScore }} / {{ q.score }}</p>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed, watch } from 'vue'
import { Trophy, EditPen, Document } from '@element-plus/icons-vue'
import { examAPI, courseAPI, examRecordAPI, studentCourseAPI } from '@/api'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'

const userStore = useUserStore()
const examTab = ref('exam') // 'exam' | 'homework'
const tableData = ref([])
const loading = ref(false)
const total = ref(0)
const query = reactive({ page: 1, size: 10 })
const dialogVisible = ref(false)
const dialogTitle = ref('创建考试')
const form = reactive({ examName: '', examType: 1, totalScore: 100, passScore: 60, duration: 60, difficulty: 1, startTime: null, endTime: null, courseId: null, durationMode: 'duration' })
const submittedExamIds = ref([])
const examScores = ref({})
const courses = ref([])
const courseMap = ref({})
const editingQuestions = reactive([])

// 成绩查看
const scoreDialogVisible = ref(false); const scoreList = ref([]); const scoreLoading = ref(false); const currentExamName = ref('')

// 试题回顾
const reviewDialogVisible = ref(false); const reviewLoading = ref(false)
const reviewData = ref({ questions: [], examName: '', totalScore: 0, passScore: 0, studentScore: 0, isPassed: 0 })

const examTypeLabel = (t) => ({ 1: '随堂测验', 2: '章节测试', 3: '期末考试', 4: '课后作业' }[t] || '未知')

const createEmptyQuestion = () => ({ id: Date.now(), type: 1, questionText: '', options: ['', '', '', ''], answer: '', multiAnswer: [], score: 5 })

const addQuestion = () => editingQuestions.push(createEmptyQuestion())
const removeQuestion = (i) => editingQuestions.splice(i, 1)

const endTimeDisplay = computed(() => {
  if (!form.startTime || !form.duration || form.durationMode !== 'duration') return ''
  const start = new Date(form.startTime)
  if (isNaN(start.getTime())) return ''
  const end = new Date(start.getTime() + form.duration * 60000)
  return `${end.getFullYear()}-${String(end.getMonth()+1).padStart(2,'0')}-${String(end.getDate()).padStart(2,'0')} ${String(end.getHours()).padStart(2,'0')}:${String(end.getMinutes()).padStart(2,'0')}:${String(end.getSeconds()).padStart(2,'0')}`
})

watch(() => [form.durationMode, form.startTime, form.endTime], () => {
  if (form.durationMode === 'timeRange' && form.startTime && form.endTime) {
    const start = new Date(form.startTime)
    const end = new Date(form.endTime)
    if (!isNaN(start.getTime()) && !isNaN(end.getTime())) {
      const diff = Math.round((end.getTime() - start.getTime()) / 60000)
      if (diff > 0) form.duration = diff
    }
  }
})

const loadCourses = async () => {
  try {
    if (userStore.isAdmin()) {
      const res = await courseAPI.page({ page: 1, size: 100 }); courses.value = res.data.records || []
    } else if (userStore.isTeacher()) {
      const teacherId = userStore.userInfo?.userId
      if (teacherId) { const res = await studentCourseAPI.teacherCourses(teacherId); courses.value = res.data || [] }
    } else {
      const res = await courseAPI.page({ page: 1, size: 100 }); courses.value = (res.data.records || []).filter(c => c.status === 1)
    }
    courseMap.value = {}; courses.value.forEach(c => { courseMap.value[c.id] = c.courseName })
  } catch (e) { console.error('加载课程列表失败:', e) }
}

const fetchData = async () => {
  try {
    loading.value = true
    // 确定 examType 过滤值：考试(1/2/3), 作业(4)
    const typeFilter = userStore.isStudent() ? null : (examTab.value === 'homework' ? 4 : null)
    const queryParams = { ...query }
    if (typeFilter) queryParams.examType = typeFilter

    if (userStore.isTeacher()) {
      const teacherCourseIds = courses.value.map(c => c.id)
      const allExams = []
      for (const cid of teacherCourseIds) {
        try {
          const examRes = await examAPI.page({ ...queryParams, page: 1, size: 100, courseId: cid })
          let records = examRes.data.records || []
          if (typeFilter) records = records.filter(e => e.examType === typeFilter)
          else if (examTab.value === 'exam') records = records.filter(e => e.examType !== 1 && e.examType !== 4)
          allExams.push(...records)
        } catch (e) { console.error('获取课程考试失败:', e) }
      }
      allExams.sort((a, b) => new Date(b.createTime) - new Date(a.createTime))
      total.value = allExams.length
      tableData.value = allExams.slice((query.page - 1) * query.size, query.page * query.size)
    } else {
      const res = await examAPI.page(queryParams)
      let records = res.data.records || []
      if (!typeFilter && !userStore.isStudent()) {
        // 管理员：按 Tab 过滤（排除随堂测验 type=1 和作业 type=4）
        records = examTab.value === 'exam' ? records.filter(e => e.examType !== 1 && e.examType !== 4) : records.filter(e => e.examType === 4)
      }
      if (userStore.isStudent()) {
        // 学生：排除随堂测验(examType=1)，按 Tab 区分考试和作业
        records = records.filter(e => e.examType !== 1)
        if (examTab.value === 'homework') {
          records = records.filter(e => e.examType === 4)
        } else {
          records = records.filter(e => e.examType !== 4)
        }
      }
      tableData.value = records
      total.value = res.data.total
    }

    tableData.value.forEach(exam => {
      if (!exam.courseName && exam.courseId) exam.courseName = courseMap.value[exam.courseId] || '-'
    })

    if (userStore.isStudent()) {
      try {
        const studentId = userStore.userInfo?.userId
        if (studentId) {
          const submittedRes = await examRecordAPI.submittedExamIds(studentId)
          submittedExamIds.value = submittedRes.data || []
          const recordsRes = await examRecordAPI.records({ studentId })
          examScores.value = {}
          ;(recordsRes.data || []).forEach(r => { examScores.value[r.examId] = { score: (r.score || 0) + (r.subjectiveScore || 0), isPassed: r.isPassed } })
        }
      } catch (e) { console.error('获取已提交考试失败:', e) }
    }
    loading.value = false
  } catch (e) { loading.value = false; console.error('获取考试列表失败:', e) }
}

const isSubmitted = (examId) => submittedExamIds.value.includes(examId)

const openReview = async (row) => {
  reviewDialogVisible.value = true; reviewLoading.value = true; reviewData.value = { questions: [], examName: '', totalScore: 0, passScore: 0, studentScore: 0, isPassed: 0 }
  try {
    const res = await examRecordAPI.review(row.id, userStore.userInfo?.userId)
    reviewData.value = res.data
  } catch (e) {
    ElMessage.error('获取试题回顾失败')
  } finally { reviewLoading.value = false }
}

const getReviewOptClass = (q, optLetter) => {
  if (q.correctAnswer === optLetter && q.studentAnswer === optLetter) return 'review-opt-correct'
  if (q.correctAnswer === optLetter) return 'review-opt-correct'
  if (q.studentAnswer === optLetter) return 'review-opt-wrong'
  return ''
}

const viewScores = async (row) => {
  currentExamName.value = row.examName || ''; scoreDialogVisible.value = true; scoreLoading.value = true; scoreList.value = []
  try { const res = await examRecordAPI.records({ examId: row.id }); scoreList.value = res.data || [] }
  catch (e) { ElMessage.error('获取成绩失败') }
  finally { scoreLoading.value = false }
}

const formatDateTime = (str) => {
  if (!str) return '-'; const d = new Date(str)
  if (isNaN(d.getTime())) return str
  return `${d.getFullYear()}/${String(d.getMonth()+1).padStart(2,'0')}/${String(d.getDate()).padStart(2,'0')} ${String(d.getHours()).padStart(2,'0')}:${String(d.getMinutes()).padStart(2,'0')}`
}

const formatDuration = (start, end) => {
  if (!start || !end) return '-'; const s = new Date(start).getTime(); const e = new Date(end).getTime()
  if (isNaN(s) || isNaN(e)) return '-'; const diff = Math.round((e - s) / 60000)
  return diff < 1 ? '<1分钟' : `${diff}分钟`
}

onMounted(async () => { await loadCourses(); fetchData() })

const openDialog = (row) => {
  dialogTitle.value = row ? '编辑' : (examTab.value === 'homework' ? '布置作业' : '创建考试')
  Object.assign(form, { id: undefined, examName: '', examType: examTab.value === 'homework' ? 4 : 2, totalScore: 100, passScore: 60, duration: 60, difficulty: 1, startTime: null, endTime: null, courseId: null, durationMode: 'duration' })
  if (row) {
    Object.assign(form, { id: row.id, examName: row.examName, examType: row.examType, totalScore: row.totalScore, passScore: row.passScore, duration: row.duration, difficulty: row.difficulty, startTime: row.startTime, endTime: row.endTime, courseId: row.courseId, durationMode: row.endTime ? 'timeRange' : 'duration' })
  }
  editingQuestions.length = 0
  if (row && row.questionsJson) {
    try {
      const parsed = JSON.parse(row.questionsJson)
      if (Array.isArray(parsed)) {
        parsed.forEach(q => {
          const qItem = { ...q }
          if (q.type === 2 && q.answer) qItem.multiAnswer = q.answer.split(',').map(s => s.trim())
          else qItem.multiAnswer = []
          if (!qItem.options || !Array.isArray(qItem.options)) qItem.options = ['', '', '', '']
          editingQuestions.push(qItem)
        })
      }
    } catch (e) { console.error('解析题目JSON失败:', e) }
  }
  dialogVisible.value = true
}

const handleSave = async () => {
  const questionsToSend = editingQuestions.map((q, i) => ({
    id: i + 1, type: q.type, questionText: q.questionText || '',
    options: (q.type === 1 || q.type === 2) ? (q.options || ['', '', '', '']) : undefined,
    answer: q.answer || '', score: q.score || 5
  }))
  const dataToSend = { ...form }
  if (dataToSend.durationMode === 'duration' && dataToSend.startTime && dataToSend.duration) {
    const start = new Date(dataToSend.startTime)
    if (!isNaN(start.getTime())) {
      const end = new Date(start.getTime() + dataToSend.duration * 60000)
      dataToSend.endTime = `${end.getFullYear()}-${String(end.getMonth()+1).padStart(2,'0')}-${String(end.getDate()).padStart(2,'0')} ${String(end.getHours()).padStart(2,'0')}:${String(end.getMinutes()).padStart(2,'0')}:${String(end.getSeconds()).padStart(2,'0')}`
    }
  }
  const { durationMode, ...rest } = dataToSend
  const dataToSave = {
    id: rest.id, examName: rest.examName || '', examType: rest.examType || 2,
    totalScore: rest.totalScore || 100, passScore: rest.passScore || 60,
    duration: rest.duration || 60, difficulty: rest.difficulty || 1,
    startTime: rest.startTime || null, endTime: rest.endTime || null,
    courseId: rest.courseId || null, chapterId: rest.chapterId || null,
    questionsJson: questionsToSend.length > 0 ? JSON.stringify(questionsToSend) : null, status: rest.status || 0
  }
  try {
    if (form.id) await examAPI.update(form.id, dataToSave); else await examAPI.add(dataToSave)
    ElMessage.success('保存成功'); dialogVisible.value = false; fetchData()
  } catch (e) { console.error('保存失败:', e); ElMessage.error('保存失败') }
}

const handleDelete = async (id) => {
  try { await ElMessageBox.confirm('确认删除？'); await examAPI.delete(id); ElMessage.success('删除成功'); fetchData() }
  catch (e) { if (e !== 'cancel') console.error('删除考试失败:', e) }
}
</script>

<style scoped>
:deep(.page-container) { max-width: 1400px; }
.tabs-bar { display: flex; gap: 0; margin-bottom: var(--spacing-lg); background: var(--color-bg-card); border-radius: var(--radius-lg); padding: 4px; box-shadow: var(--shadow-sm); }
.tab-btn { flex: 1; padding: 10px 20px; border: none; border-radius: var(--radius-md); background: transparent; cursor: pointer; font-size: var(--font-size-base); font-weight: var(--font-weight-medium); color: var(--color-text-secondary); display: flex; align-items: center; justify-content: center; gap: 6px; transition: all var(--transition-fast); }
.tab-btn:hover { color: var(--color-text-primary); }
.tab-btn.active { background: var(--color-primary); color: #fff; }
.exam-name-cell { display: flex; align-items: center; gap: 8px; }
.exam-name-text { font-weight: 500; color: var(--color-text-primary); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.exam-type-tag { flex-shrink: 0; font-size: 11px; }
.difficulty-dot { display: inline-block; width: 8px; height: 8px; border-radius: 50%; margin-right: 4px; vertical-align: middle; }
.difficulty-1 { background: var(--color-success); } .difficulty-2 { background: var(--color-warning); } .difficulty-3 { background: var(--color-danger); }
.exam-ended-text { font-size: 12px; color: var(--color-text-placeholder); }
.action-btns { display: grid; grid-template-columns: 1fr 1fr; gap: 2px 6px; white-space: nowrap; }
.action-cell { display: flex; align-items: center; justify-content: center; min-height: 28px; }
.questions-editor { max-height: 500px; overflow-y: auto; padding-right: 8px; }
.question-edit-item { border: 1px solid #ebeef5; border-radius: 8px; padding: 12px 16px; margin-bottom: 12px; background: #fafafa; }
.question-edit-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.question-edit-number { font-weight: 600; font-size: 14px; color: #409eff; }
.options-editor { display: flex; flex-direction: column; gap: 6px; width: 100%; }
.option-edit-row { display: flex; align-items: center; gap: 8px; }

/* 回顾对话框 */
.review-summary { padding: 12px 16px; margin-bottom: 16px; background: #f5f7fa; border-radius: 8px; font-size: 14px; }
.review-q-item { padding: 14px 18px; margin-bottom: 10px; border: 1px solid #e6e6e6; border-radius: 8px; }
.review-correct { border-color: #67c23a; background: #f0f9eb; }
.review-wrong { border-color: #f56c6c; background: #fef0f0; }
.review-pending { border-color: #e6a23c; background: #fdf6ec; }
.review-q-header { display: flex; align-items: flex-start; gap: 8px; margin-bottom: 10px; font-weight: 600; }
.review-q-index { color: #909399; flex-shrink: 0; }
.review-q-text { flex: 1; word-break: break-word; }
.review-opt { padding: 6px 14px; margin: 3px 0; border-radius: 6px; }
.review-opt-correct { background: #f0f9eb; color: #67c23a; font-weight: 600; }
.review-opt-wrong { background: #fef0f0; color: #f56c6c; text-decoration: line-through; }
.review-mark-correct { color: #67c23a; font-size: 12px; margin-left: 8px; }
.review-mark-wrong { color: #f56c6c; font-size: 12px; margin-left: 8px; }
.review-q-text-answer { margin: 8px 0; }
.review-correct-text { color: #67c23a; font-weight: 600; }
.review-wrong-text { color: #f56c6c; text-decoration: line-through; }
.review-q-score { text-align: right; color: var(--color-primary); font-weight: 600; margin-top: 8px; padding-top: 6px; border-top: 1px dashed #e6e6e6; }
</style>
