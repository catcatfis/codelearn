<template>
  <div class="page-container">
    <div class="page-title">
      <el-icon :size="24"><Edit /></el-icon>
      <span>{{ isEdit ? '编辑课程' : '新增课程' }}</span>
    </div>

    <div class="section-card animate-fade-in" v-loading="pageLoading">
      <div class="section-header">
        <div class="section-title-group">
          <span class="section-title">{{ isEdit ? '编辑课程' : '新增课程' }}</span>
        </div>
        <div class="header-actions">
          <el-button @click="$router.back()">返回</el-button>
        </div>
      </div>

      <el-alert v-if="permissionDenied" type="error" title="无权访问" description="您没有权限编辑此课程" show-icon center style="margin-bottom:20px" />

      <template v-else>
        <el-tabs v-model="activeTab" type="border-card">
          <!-- 课程信息 -->
          <el-tab-pane label="课程信息" name="info">
            <el-form :model="form" label-width="100px" style="max-width:600px">
              <el-form-item label="课程名称">
                <el-input v-model="form.courseName" placeholder="请输入课程名称" />
              </el-form-item>

              <el-form-item label="授课教师">
                <el-select v-model="form.teacherId" :disabled="userStore.isTeacher() && isEdit" style="width:100%">
                  <el-option v-for="t in teachers" :key="t.id" :label="t.realName || t.username" :value="t.id" />
                </el-select>
                <span v-if="userStore.isTeacher() && isEdit" class="form-tip">教师不能修改课程的授课教师</span>
              </el-form-item>

              <el-form-item label="课程分类">
                <el-select v-model="form.category" style="width:100%">
                  <el-option v-for="c in categoryOptions" :key="c.categoryName" :label="c.categoryName" :value="c.categoryName" />
                </el-select>
              </el-form-item>

              <el-form-item label="难度">
                <el-select v-model="form.difficulty" style="width:100%">
                  <el-option label="入门" :value="1" />
                  <el-option label="初级" :value="2" />
                  <el-option label="中级" :value="3" />
                  <el-option label="高级" :value="4" />
                </el-select>
              </el-form-item>

              <el-form-item label="总课时">
                <el-input-number v-model="form.totalHours" :min="0" style="width:100%" />
              </el-form-item>

              <el-form-item label="课程简介">
                <el-input v-model="form.description" type="textarea" :rows="4" placeholder="请输入课程简介" />
              </el-form-item>

              <el-form-item label="课程封面">
                <div class="cover-upload-area">
                  <el-image v-if="form.coverUrl" :src="form.coverUrl" fit="cover" style="width:200px;height:120px;border-radius:8px;" />
                  <div class="cover-upload-row">
                    <el-upload
                      action=""
                      :auto-upload="false"
                      :show-file-list="false"
                      :on-change="handleCoverUpload"
                      accept="image/*"
                    >
                      <el-button type="primary" size="small">本地上传</el-button>
                    </el-upload>
                    <el-input v-model="form.coverUrl" placeholder="或输入图片链接" clearable style="flex:1;" />
                  </div>
                </div>
              </el-form-item>

              <el-form-item>
                <el-button type="primary" @click="handleSave">保存</el-button>
                <el-button @click="$router.back()">取消</el-button>
              </el-form-item>
            </el-form>
          </el-tab-pane>

          <!-- 章节管理（仅编辑模式显示） -->
          <el-tab-pane v-if="isEdit" label="章节管理" name="chapters">
            <div class="chapter-toolbar">
              <el-button v-if="canEditChapter" type="primary" @click="openChapterDialog()">新增章节</el-button>
            </div>

            <el-table :data="chapterTree" row-key="id" :tree-props="{ children: 'children' }" border stripe>
              <el-table-column prop="chapterName" label="章节名称" min-width="200">
                <template #default="{ row }">
                  <el-icon v-if="row.parentId === 0 || row.parentId === null"><Folder /></el-icon>
                  <el-icon v-else><Document /></el-icon>
                  <span style="margin-left:6px">{{ row.chapterName }}</span>
                </template>
              </el-table-column>
              <el-table-column prop="chapterType" label="类型" width="100">
                <template #default="{ row }">
                  <el-tag v-if="row.parentId === 0 || row.parentId === null" type="info">目录</el-tag>
                  <el-tag v-else-if="row.chapterType === 1" type="success">视频</el-tag>
                  <el-tag v-else-if="row.chapterType === 2">文档</el-tag>
                  <el-tag v-else-if="row.chapterType === 3" type="warning">测验</el-tag>
                  <span v-else>-</span>
                </template>
              </el-table-column>
              <el-table-column prop="duration" label="时长(分)" width="100">
                <template #default="{ row }">
                  {{ row.duration || '-' }}
                </template>
              </el-table-column>
              <el-table-column prop="sortOrder" label="排序" width="80" />
              <el-table-column label="操作" width="180" fixed="right">
                <template #default="{ row }">
                  <el-button v-if="canEditChapter" type="primary" link size="small" @click="openChapterDialog(row)">编辑</el-button>
                  <el-button v-if="canEditChapter && (row.parentId === 0 || row.parentId === null)" type="primary" link size="small" @click="openChapterDialog(null, row.id)">添加子章节</el-button>
                  <el-button v-if="canEditChapter" type="danger" link size="small" @click="handleDeleteChapter(row)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </template>
    </div>

    <!-- 章节编辑弹窗 -->
    <el-dialog
      v-model="chapterDialogVisible"
      :title="chapterDialogTitle"
      width="700px"
      destroy-on-close
      :close-on-click-modal="false"
    >
      <el-form :model="chapterForm" label-width="100px">
        <el-form-item label="章节名称" required>
          <el-input v-model="chapterForm.chapterName" placeholder="请输入章节名称" />
        </el-form-item>

        <el-form-item label="父章节">
          <el-select v-model="chapterForm.parentId" clearable placeholder="不选则为一级章节" style="width: 100%">
            <el-option
              v-for="c in parentChapters"
              :key="c.id"
              :label="c.chapterName"
              :value="c.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="类型">
          <el-radio-group v-model="chapterForm.chapterType">
            <el-radio :value="1">视频</el-radio>
            <el-radio :value="2">文档</el-radio>
            <el-radio :value="3">测验</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="时长(分钟)" v-if="(isSubChapter || chapterForm.chapterType) && chapterForm.chapterType !== 3">
          <el-input-number v-model="chapterForm.duration" :min="0" style="width: 200px" />
        </el-form-item>

        <el-form-item label="排序">
          <el-input-number v-model="chapterForm.sortOrder" :min="0" style="width: 200px" />
        </el-form-item>

        <!-- 视频类型：本地上传 + URL 输入 + 预览 -->
        <template v-if="(isSubChapter || chapterForm.chapterType) && chapterForm.chapterType === 1">
          <el-form-item label="视频">
            <div class="video-upload-area">
              <el-upload
                action=""
                :auto-upload="false"
                :show-file-list="false"
                :on-change="handleVideoUpload"
                accept="video/*"
              >
                <el-button type="primary" size="small">本地上传视频</el-button>
              </el-upload>
              <el-input
                v-model="videoUrl"
                placeholder="或输入视频链接地址"
                @change="updateContentFromVideo"
                style="flex:1;"
              />
            </div>
          </el-form-item>
          <el-form-item v-if="videoUrl">
            <div class="video-preview">
              <video :src="videoUrl" controls style="max-width: 100%; max-height: 300px; border-radius: 8px"></video>
            </div>
          </el-form-item>
        </template>

        <!-- 文档类型：内容输入 -->
        <template v-if="(isSubChapter || chapterForm.chapterType) && chapterForm.chapterType === 2">
          <el-form-item label="文档内容">
            <el-input
              v-model="chapterForm.content"
              type="textarea"
              :rows="10"
              placeholder="请输入文档内容，支持 Markdown 格式"
            />
          </el-form-item>
        </template>

        <!-- 测验类型：题目编辑 -->
        <template v-if="(isSubChapter || chapterForm.chapterType) && chapterForm.chapterType === 3">
          <el-divider content-position="left">测验题目</el-divider>
          <div class="questions-editor">
            <el-button type="primary" size="small" @click="addQuizQuestion" style="margin-bottom:12px">+ 添加题目</el-button>
            <div v-for="(q, qIdx) in quizQuestions" :key="qIdx" class="question-edit-item">
              <div class="question-edit-header">
                <span class="question-edit-number">第 {{ qIdx + 1 }} 题</span>
                <el-button type="danger" size="small" link @click="quizQuestions.splice(qIdx, 1)">删除</el-button>
              </div>
              <el-form label-width="60px" size="small">
                <el-form-item label="题型">
                  <el-select v-model="q.type" style="width: 200px">
                    <el-option label="单选题" :value="1" /><el-option label="多选题" :value="2" />
                    <el-option label="判断题" :value="3" /><el-option label="填空题" :value="4" />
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
                <el-form-item label="分值"><el-input-number v-model="q.score" :min="1" :max="100" /></el-form-item>
              </el-form>
            </div>
            <el-empty v-if="quizQuestions.length === 0" description="暂无题目" :image-size="40" />
          </div>
        </template>
      </el-form>

      <template #footer>
        <el-button @click="chapterDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSaveChapter">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { courseAPI, userAPI, chapterAPI, courseCategoryAPI, uploadAPI } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Edit, Folder, Document } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const isEdit = ref(!!route.params.id)
const pageLoading = ref(false)
const permissionDenied = ref(false)
const teachers = ref([])
const activeTab = ref('info')

const categoryOptions = ref([])

const form = reactive({
  courseName: '',
  teacherId: null,
  category: '',
  difficulty: 1,
  totalHours: 0,
  description: '',
  coverUrl: ''
})

// 章节管理相关
const chapterTree = ref([])
const chapterDialogVisible = ref(false)
const chapterDialogTitle = ref('新增章节')
const editingChapterId = ref(null)
const parentChapters = ref([])
const videoUrl = ref('')

const chapterForm = reactive({
  chapterName: '',
  courseId: Number(route.params.id) || 0,
  parentId: null,
  chapterType: 2,
  duration: 0,
  sortOrder: 0,
  content: '',
  quizJson: ''
})

const quizQuestions = reactive([])

const isSubChapter = computed(() => chapterForm.parentId !== 0 && chapterForm.parentId !== null)

const addQuizQuestion = () => {
  quizQuestions.push({ id: Date.now(), type: 1, questionText: '', options: ['', '', '', ''], answer: '', multiAnswer: [], score: 5 })
}
const canEditChapter = computed(() => {
  return userStore.hasPermission('chapter:manage') || userStore.isAdmin() || userStore.isTeacher()
})

onMounted(async () => {
  pageLoading.value = true
  try {
    courseCategoryAPI.list().then(res => { categoryOptions.value = res.data || [] })

    if (userStore.isAdmin()) {
      const res = await userAPI.page({ page: 1, size: 100, userType: 2 })
      teachers.value = res.data.records || []
    }

    if (isEdit.value) {
      const detail = await courseAPI.detail(route.params.id)
      const course = detail.data

      if (userStore.isTeacher()) {
        const myId = userStore.userInfo?.userId
        if (course.teacherId !== myId && course.createBy !== myId) {
          permissionDenied.value = true
          pageLoading.value = false
          return
        }
        if (course.teacherId && !teachers.value.find(t => t.id === course.teacherId)) {
          teachers.value = [{
            id: course.teacherId,
            realName: course.teacherName || userStore.userInfo?.realName || userStore.userInfo?.username,
            username: userStore.userInfo?.username
          }]
        }
      }

      Object.assign(form, course)

      // 加载章节列表
      await loadChapters()
    } else {
      if (userStore.isTeacher()) {
        form.teacherId = userStore.userInfo?.userId
        teachers.value = [{
          id: userStore.userInfo?.userId,
          realName: userStore.userInfo?.realName || userStore.userInfo?.username,
          username: userStore.userInfo?.username
        }]
      }
    }
  } catch (e) {
    console.error('加载课程编辑页失败:', e)
    ElMessage.error('加载失败')
  } finally {
    pageLoading.value = false
  }
})

const handleSave = async () => {
  if (!form.courseName.trim()) {
    ElMessage.warning('请输入课程名称')
    return
  }
  try {
    if (isEdit.value) {
      await courseAPI.update(route.params.id, form)
    } else {
      await courseAPI.add(form)
    }
    ElMessage.success('保存成功')
    router.push('/course')
  } catch (e) {
    console.error('保存课程失败:', e)
    ElMessage.error('保存失败')
  }
}

// 章节管理方法
async function loadChapters() {
  try {
    const res = await chapterAPI.tree(route.params.id)
    chapterTree.value = res.data || []
    parentChapters.value = chapterTree.value.filter(ch => ch.parentId === 0 || ch.parentId === null)
  } catch (e) {
    console.error('加载章节失败:', e)
  }
}

function openChapterDialog(row = null, parentId = null) {
  editingChapterId.value = row ? row.id : null
  chapterDialogTitle.value = row ? '编辑章节' : '新增章节'

  // 重置表单
  chapterForm.chapterName = row ? row.chapterName : ''
  chapterForm.courseId = Number(route.params.id)
  chapterForm.parentId = row ? (row.parentId || null) : (parentId || null)
  chapterForm.chapterType = row ? (row.chapterType || 2) : 2
  chapterForm.duration = row ? (row.duration || 0) : 0
  chapterForm.sortOrder = row ? (row.sortOrder || 0) : 0
  chapterForm.content = row ? (row.content || '') : ''
  chapterForm.videoUrl = row ? (row.videoUrl || '') : ''
  chapterForm.quizJson = row ? (row.quizJson || '') : ''
  videoUrl.value = row ? (row.videoUrl || '') : ''

  // 重置测验题目
  quizQuestions.splice(0, quizQuestions.length)

  // 兼容旧数据：如果 videoUrl 为空但 content 中包含视频，从 content 解析
  if (!videoUrl.value && row && row.chapterType === 1 && row.content) {
    const match = row.content.match(/src="([^"]+)"/)
    if (match) videoUrl.value = match[1]
  }

  // 测验类型：解析已有题目
  if (row && row.chapterType === 3 && (row.quizJson || row.content)) {
    try {
      const qs = JSON.parse(row.quizJson || row.content)
      if (Array.isArray(qs)) {
        qs.forEach(q => {
          const item = { ...q, multiAnswer: q.type === 2 && q.answer ? q.answer.split(',').map(s => s.trim()) : [] }
          if (!item.options || !Array.isArray(item.options)) item.options = ['', '', '', '']
          quizQuestions.push(item)
        })
      }
    } catch (e) { /* ignore */ }
  }

  chapterDialogVisible.value = true
}

async function handleSaveChapter() {
  if (!chapterForm.chapterName.trim()) {
    ElMessage.warning('请输入章节名称')
    return
  }

  const payload = { ...chapterForm }
  if (payload.parentId === 0 || payload.parentId === null) {
    payload.chapterType = null
    payload.duration = null
    payload.content = null
    payload.videoUrl = null
    payload.quizJson = null
  } else {
    if (payload.chapterType === 1 && videoUrl.value) {
      payload.videoUrl = videoUrl.value
      payload.content = `<video src="${videoUrl.value}" controls style="max-width:100%"></video>`
    } else if (payload.chapterType === 3) {
      // 序列化测验题目
      const qs = quizQuestions.map((q, i) => ({
        id: i + 1, type: q.type, questionText: q.questionText || '',
        options: (q.type === 1 || q.type === 2) ? (q.options || ['', '', '', '']) : undefined,
        answer: q.answer || '', score: q.score || 5
      }))
      payload.quizJson = JSON.stringify(qs)
      payload.content = payload.quizJson
      payload.videoUrl = ''
    } else {
      payload.videoUrl = ''
    }
  }

  try {
    if (editingChapterId.value) {
      await chapterAPI.update(editingChapterId.value, payload)
    } else {
      await chapterAPI.add(payload)
    }
    ElMessage.success('保存成功')
    chapterDialogVisible.value = false
    await loadChapters()
  } catch (e) {
    console.error('保存章节失败:', e)
    ElMessage.error('保存失败')
  }
}

async function handleDeleteChapter(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除章节"${row.chapterName}"吗？删除后不可恢复！`,
      '确认删除',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' }
    )
    await chapterAPI.delete(row.id)
    ElMessage.success('删除成功')
    await loadChapters()
  } catch (e) {
    if (e !== 'cancel') {
      console.error('删除章节失败:', e)
      ElMessage.error('删除失败')
    }
  }
}

function updateContentFromVideo() {
  if (videoUrl.value) {
    chapterForm.content = `<video src="${videoUrl.value}" controls style="max-width:100%"></video>`
  }
}

const handleCoverUpload = async (file) => {
  const raw = file.raw
  if (!raw) return
  if (!raw.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件')
    return
  }
  if (raw.size > 10 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过10MB')
    return
  }
  try {
    const res = await uploadAPI.image(raw)
    form.coverUrl = res.data
    ElMessage.success('封面上传成功')
  } catch (e) {
    console.error('封面上传失败:', e)
  }
}

const handleVideoUpload = async (file) => {
  const raw = file.raw
  if (!raw) return
  if (!raw.type.startsWith('video/')) {
    ElMessage.warning('请选择视频文件')
    return
  }
  if (raw.size > 100 * 1024 * 1024) {
    ElMessage.warning('视频大小不能超过100MB')
    return
  }
  try {
    const res = await uploadAPI.video(raw)
    videoUrl.value = res.data
    updateContentFromVideo()
    ElMessage.success('视频上传成功')
  } catch (e) {
    console.error('视频上传失败:', e)
  }
}
</script>

<style scoped>
.form-tip {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin-top: 4px;
}
.chapter-toolbar {
  margin-bottom: 16px;
}
.cover-upload-area {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.cover-upload-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.video-upload-area {
  display: flex;
  align-items: center;
  gap: 12px;
}

.video-preview {
  width: 100%;
  background: #000;
  border-radius: 8px;
  overflow: hidden;
  margin-top: 8px;
}
.questions-editor { max-height: 400px; overflow-y: auto; padding-right: 8px; }
.question-edit-item { border: 1px solid #ebeef5; border-radius: 8px; padding: 12px 16px; margin-bottom: 12px; background: #fafafa; }
.question-edit-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.question-edit-number { font-weight: 600; font-size: 14px; color: #409eff; }
.options-editor { display: flex; flex-direction: column; gap: 6px; width: 100%; }
.option-edit-row { display: flex; align-items: center; gap: 8px; }
</style>
