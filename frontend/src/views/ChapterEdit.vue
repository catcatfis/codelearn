<template>
  <div class="page-container">
    <div class="page-title">
      <el-icon :size="24"><Edit /></el-icon>
      <span>{{ isEdit ? '编辑章节' : '新增章节' }}</span>
    </div>

    <div class="section-card animate-fade-in" v-loading="pageLoading">
      <div class="section-header">
        <div class="section-title-group">
          <span class="section-title">{{ isEdit ? '编辑章节' : '新增章节' }}</span>
          <span class="section-count">{{ courseName }}</span>
        </div>
        <div class="header-actions">
          <el-button @click="goBack">返回</el-button>
        </div>
      </div>

      <el-form :model="form" label-width="100px" style="max-width: 800px">
        <el-form-item label="章节名称" required>
          <el-input v-model="form.chapterName" placeholder="请输入章节名称" />
        </el-form-item>

        <el-form-item label="父章节">
          <el-select v-model="form.parentId" clearable placeholder="不选则为一级章节" style="width: 100%">
            <el-option
              v-for="c in parentChapters"
              :key="c.id"
              :label="c.chapterName"
              :value="c.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="类型">
          <el-radio-group v-model="form.chapterType">
            <el-radio :value="1">视频</el-radio>
            <el-radio :value="2">文档</el-radio>
            <el-radio :value="3">测验</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="时长(分钟)" v-if="isSubChapter && form.chapterType !== 3">
          <el-input-number v-model="form.duration" :min="0" style="width: 200px" />
        </el-form-item>

        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" style="width: 200px" />
        </el-form-item>

        <!-- 视频类型：URL 输入 + 预览 -->
        <template v-if="isSubChapter && form.chapterType === 1">
          <el-form-item label="视频URL">
            <el-input
              v-model="videoUrl"
              placeholder="请输入视频链接地址（如 https://example.com/video.mp4）"
              @change="updateContentFromVideo"
            />
          </el-form-item>
          <el-form-item v-if="videoUrl">
            <div class="video-preview">
              <video :src="videoUrl" controls style="max-width: 100%; max-height: 300px; border-radius: 8px"></video>
            </div>
          </el-form-item>
        </template>

        <!-- 文档类型：内容输入 -->
        <template v-if="isSubChapter && form.chapterType === 2">
          <el-form-item label="文档内容">
            <el-input
              v-model="form.content"
              type="textarea"
              :rows="10"
              placeholder="请输入文档内容，支持 Markdown 格式"
            />
          </el-form-item>
        </template>

        <!-- 测验类型：题目编辑 -->
        <template v-if="isSubChapter && form.chapterType === 3">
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

        <el-form-item>
          <el-button type="primary" @click="handleSave">保存</el-button>
          <el-button @click="goBack">取消</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { chapterAPI, courseAPI } from '@/api'
import { ElMessage } from 'element-plus'
import { Edit } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const courseId = route.params.courseId
const chapterId = route.params.id
const isEdit = ref(!!chapterId)

const pageLoading = ref(false)
const courseName = ref('')
const parentChapters = ref([])
const videoUrl = ref('')
const quizQuestions = reactive([])

const form = reactive({
  chapterName: '', courseId: Number(courseId), parentId: null,
  chapterType: 2, duration: 0, sortOrder: 0, content: '', quizJson: ''
})

const isSubChapter = computed(() => form.parentId !== 0 && form.parentId !== null)

const addQuizQuestion = () => {
  quizQuestions.push({ id: Date.now(), type: 1, questionText: '', options: ['', '', '', ''], answer: '', multiAnswer: [], score: 5 })
}

onMounted(async () => {
  pageLoading.value = true
  try {
    const c = await courseAPI.detail(courseId)
    courseName.value = c.data.courseName

    const res = await chapterAPI.tree(courseId)
    parentChapters.value = (res.data || []).filter(ch => ch.parentId === 0)

    const queryParentId = route.query.parentId
    if (isEdit.value) {
      const detail = await chapterAPI.detail(chapterId)
      Object.assign(form, detail.data)
      if (form.chapterType === 1 && form.content) {
        const match = form.content.match(/src="([^"]+)"/)
        if (match) videoUrl.value = match[1]
      }
      // 测验类型：解析已有题目
      if (form.chapterType === 3 && (detail.data.quizJson || detail.data.content)) {
        try {
          const qs = JSON.parse(detail.data.quizJson || detail.data.content)
          if (Array.isArray(qs)) {
            qs.forEach(q => {
              const item = { ...q, multiAnswer: q.type === 2 && q.answer ? q.answer.split(',').map(s => s.trim()) : [] }
              if (!item.options || !Array.isArray(item.options)) item.options = ['', '', '', '']
              quizQuestions.push(item)
            })
          }
        } catch (e) { /* ignore */ }
      }
    } else if (queryParentId) {
      form.parentId = Number(queryParentId)
    }
  } catch (e) {
    console.error('加载章节编辑页失败:', e)
    ElMessage.error('加载失败')
  } finally {
    pageLoading.value = false
  }
})

const goBack = () => {
  router.push(`/chapter/${courseId}`)
}

const handleSave = async () => {
  if (!form.chapterName.trim()) {
    ElMessage.warning('请输入章节名称')
    return
  }

  const payload = { ...form }
  if (payload.parentId === 0 || payload.parentId === null) {
    payload.chapterType = null; payload.duration = null; payload.content = null
  } else {
    if (payload.chapterType === 1 && videoUrl.value) {
      payload.content = `<video src="${videoUrl.value}" controls style="max-width:100%"></video>`
    }
    if (payload.chapterType === 3) {
      // 序列化测验题目
      const qs = quizQuestions.map((q, i) => ({
        id: i + 1, type: q.type, questionText: q.questionText || '',
        options: (q.type === 1 || q.type === 2) ? (q.options || ['', '', '', '']) : undefined,
        answer: q.answer || '', score: q.score || 5
      }))
      payload.quizJson = JSON.stringify(qs)
      payload.content = payload.quizJson // also store in content for backward compat
    }
  }

  try {
    if (isEdit.value) {
      await chapterAPI.update(chapterId, payload)
    } else {
      await chapterAPI.add(payload)
    }
    ElMessage.success('保存成功')
    goBack()
  } catch (e) {
    console.error('保存章节失败:', e)
  }
}

const updateContentFromVideo = () => {
  if (videoUrl.value) {
    form.content = `<video src="${videoUrl.value}" controls style="max-width:100%"></video>`
  }
}
</script>

<style scoped>
.video-preview { width: 100%; background: #000; border-radius: 8px; overflow: hidden; }
.questions-editor { max-height: 500px; overflow-y: auto; padding-right: 8px; }
.question-edit-item { border: 1px solid #ebeef5; border-radius: 8px; padding: 12px 16px; margin-bottom: 12px; background: #fafafa; }
.question-edit-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.question-edit-number { font-weight: 600; font-size: 14px; color: #409eff; }
.options-editor { display: flex; flex-direction: column; gap: 6px; width: 100%; }
.option-edit-row { display: flex; align-items: center; gap: 8px; }
</style>
