<template>
  <div class="page-container">
    <div class="page-title">
      <el-icon :size="24"><List /></el-icon>
      <span>章节管理</span>
    </div>

    <div class="section-card animate-fade-in">
      <div class="section-header">
        <div class="section-title-group">
          <span class="section-title">{{ courseName }}</span>
          <span class="section-count">章节列表</span>
        </div>
        <div class="header-actions">
          <el-button v-if="canEdit" type="primary" @click="goToCreate">新增章节</el-button>
          <el-button @click="$router.push('/course')">返回</el-button>
        </div>
      </div>
      <el-table :data="chapters" row-key="id" default-expand-all>
        <el-table-column prop="chapterName" label="章节名称" />
        <el-table-column prop="chapterType" label="类型" width="100">
          <template #default="{ row }">{{ row.parentId === 0 ? '章' : (['', '视频', '文档', '测验'][row.chapterType] || '未知') }}</template>
        </el-table-column>
        <el-table-column label="随堂测验" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.parentId !== 0 && chapterQuizzes[row.id]" type="warning" size="small" effect="plain">
              {{ chapterQuizzes[row.id].examName || '已关联' }}
            </el-tag>
            <span v-else-if="row.parentId === 0" style="color:#c0c4cc">-</span>
            <span v-else style="color:#c0c4cc">未设置</span>
          </template>
        </el-table-column>
        <el-table-column prop="duration" label="时长(分钟)" width="100" />
        <el-table-column label="操作" width="280">
          <template #default="{ row }">
            <template v-if="canEdit">
              <template v-if="row.parentId === 0">
                <el-button size="small" @click="goToEdit(row)">编辑章信息</el-button>
                <el-button size="small" type="primary" @click="goToCreateSub(row)">添加小节</el-button>
              </template>
              <template v-else>
                <el-button size="small" @click="goToEdit(row)">编辑</el-button>
                <el-button size="small" type="danger" @click="handleDelete(row.id)">删除</el-button>
              </template>
            </template>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { List } from '@element-plus/icons-vue'
import { chapterAPI, courseAPI, examAPI } from '@/api'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()
const courseId = route.params.courseId
const chapters = ref([])
const courseName = ref('')
const courseTeacherId = ref(null)
const chapterQuizzes = ref({})

const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin())
const isTeacher = computed(() => userStore.isTeacher())

const canEdit = computed(() => {
  if (isAdmin.value) return true
  if (isTeacher.value && userStore.userInfo?.userId === courseTeacherId.value) return true
  return false
})

onMounted(async () => {
  try {
    const c = await courseAPI.detail(courseId)
    courseName.value = c.data.courseName
    courseTeacherId.value = c.data.teacherId
    fetchChapters()
  } catch (e) {
    console.error('加载章节页面失败:', e)
  }
})

const fetchChapters = async () => {
  try {
    const res = await chapterAPI.tree(courseId)
    chapters.value = res.data
    // 加载随堂测验
    chapterQuizzes.value = {}
    const sections = []
    res.data.forEach(ch => {
      if (ch.children) sections.push(...ch.children)
    })
    for (const sec of sections) {
      try {
        const qRes = await examAPI.byChapter(sec.id)
        if (qRes.data && qRes.data.id) chapterQuizzes.value[sec.id] = qRes.data
      } catch (e) { /* ignore */ }
    }
  } catch (e) {
    console.error('获取章节列表失败:', e)
  }
}

const goToCreate = () => {
  router.push(`/chapter-edit/${courseId}`)
}

const goToCreateSub = (row) => {
  router.push(`/chapter-edit/${courseId}?parentId=${row.id}`)
}

const goToEdit = (row) => {
  router.push(`/chapter-edit/${courseId}/${row.id}`)
}

const handleDelete = async (id) => {
  try {
    await ElMessageBox.confirm('确认删除该章节？')
    await chapterAPI.delete(id)
    ElMessage.success('删除成功')
    fetchChapters()
  } catch (e) {
    if (e !== 'cancel') console.error('删除章节失败:', e)
  }
}
</script>
