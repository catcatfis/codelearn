<template>
  <div class="page-container animate-fade-in">
    <div class="page-title">
      <el-icon :size="22"><Share /></el-icon>
      <span>先修关系管理</span>
    </div>

    <div class="section-card">
      <div class="table-toolbar">
        <el-button type="primary" @click="openDialog">
          <el-icon><Plus /></el-icon>添加先修关系
        </el-button>
      </div>

      <el-table :data="list" v-loading="loading" stripe border>
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="courseName" label="当前课程" min-width="160" show-overflow-tooltip />
        <el-table-column prop="prerequisiteName" label="先修课程" min-width="160" show-overflow-tooltip />
        <el-table-column prop="relationType" label="关系类型" width="120" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="relationTagType(row.relationType)">{{ row.relationType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column prop="confidence" label="置信度" width="100" align="center">
          <template #default="{ row }">
            <el-progress :percentage="Math.round(row.confidence * 100)" :stroke-width="8" :show-text="false" />
            <span style="font-size:12px;color:#909399">{{ (row.confidence * 100).toFixed(0) }}%</span>
          </template>
        </el-table-column>
        <el-table-column prop="source" label="来源" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.source === 'manual'" size="small" type="info">手动</el-tag>
            <el-tag v-else size="small" type="warning">AI</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="danger" size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        class="pagination-bar"
        @change="fetchList"
      />
    </div>

    <!-- 添加对话框 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑先修关系' : '添加先修关系'" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="当前课程" prop="courseId">
          <el-select v-model="form.courseId" placeholder="请选择当前课程" filterable style="width:100%">
            <el-option v-for="c in courseList" :key="c.id" :label="c.courseName" :value="Number(c.id)" />
          </el-select>
        </el-form-item>
        <el-form-item label="先修课程" prop="prerequisiteId">
          <el-select v-model="form.prerequisiteId" placeholder="请选择先修课程" filterable style="width:100%">
            <el-option v-for="c in courseList" :key="c.id" :label="c.courseName" :value="Number(c.id)" />
          </el-select>
        </el-form-item>
        <el-form-item label="关系类型" prop="relationType">
          <el-select v-model="form.relationType" placeholder="请选择关系类型" style="width:100%">
            <el-option label="前置知识" value="前置知识" />
            <el-option label="依赖关系" value="依赖关系" />
            <el-option label="应用场景" value="应用场景" />
            <el-option label="扩展关系" value="扩展关系" />
          </el-select>
        </el-form-item>
        <el-form-item label="关系描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="例如：需要先掌握Java基础语法和面向对象思想" />
        </el-form-item>
        <el-form-item label="置信度" prop="confidence">
          <el-slider v-model="form.confidence" :min="0" :max="1" :step="0.05" show-stops />
          <span style="font-size:13px;color:#606266">{{ (form.confidence * 100).toFixed(0) }}%</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Share, Plus } from '@element-plus/icons-vue'
import { coursePrerequisiteAPI, courseAPI } from '@/api'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10 })

const dialogVisible = ref(false)
const isEdit = ref(false)
const editId = ref(null)
const submitting = ref(false)
const formRef = ref(null)
const courseList = ref([])

const form = reactive({
  courseId: null,
  prerequisiteId: null,
  relationType: '前置知识',
  description: '',
  confidence: 0.95
})

const rules = {
  courseId: [{ required: true, message: '请选择当前课程', trigger: 'change' }],
  prerequisiteId: [{ required: true, message: '请选择先修课程', trigger: 'change' }],
  relationType: [{ required: true, message: '请选择关系类型', trigger: 'change' }]
}

const relationTagType = (type) => {
  const map = { '前置知识': 'primary', '依赖关系': 'danger', '应用场景': 'success', '扩展关系': 'warning' }
  return map[type] || 'info'
}

const fetchList = async () => {
  loading.value = true
  try {
    const res = await coursePrerequisiteAPI.page({ page: query.page, size: query.size })
    list.value = res.data.records || []
    total.value = res.data.total || 0
  } catch (e) {
    ElMessage.error('获取先修关系失败')
  } finally {
    loading.value = false
  }
}

const fetchCourses = async () => {
  try {
    const res = await courseAPI.page({ page: 1, size: 1000 })
    courseList.value = res.data.records || []
  } catch (e) {
    console.error('获取课程列表失败:', e)
  }
}

const openDialog = () => {
  isEdit.value = false
  editId.value = null
  form.courseId = null
  form.prerequisiteId = null
  form.relationType = '前置知识'
  form.description = ''
  form.confidence = 0.95
  dialogVisible.value = true
}

const handleEdit = (row) => {
  isEdit.value = true
  editId.value = row.id
  form.courseId = row.courseId
  form.prerequisiteId = row.prerequisiteId
  form.relationType = row.relationType || '前置知识'
  form.description = row.description || ''
  form.confidence = row.confidence != null ? Number(row.confidence) : 0.95
  dialogVisible.value = true
}

const handleSubmit = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  if (form.courseId === form.prerequisiteId) {
    ElMessage.warning('当前课程和先修课程不能相同')
    return
  }

  submitting.value = true
  try {
    const data = {
      courseId: form.courseId,
      prerequisiteId: form.prerequisiteId,
      relationType: form.relationType,
      description: form.description,
      confidence: form.confidence
    }
    if (isEdit.value) {
      await coursePrerequisiteAPI.update(editId.value, data)
      ElMessage.success('更新成功')
    } else {
      await coursePrerequisiteAPI.add(data)
      ElMessage.success('添加成功')
    }
    dialogVisible.value = false
    fetchList()
  } catch (e) {
    ElMessage.error(e.response?.data?.msg || (isEdit.value ? '更新失败' : '添加失败'))
  } finally {
    submitting.value = false
  }
}

const handleDelete = (row) => {
  ElMessageBox.confirm(
    `确定删除 "${row.prerequisiteName}" → "${row.courseName}" 的先修关系吗？`,
    '确认删除',
    { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
  ).then(async () => {
    try {
      await coursePrerequisiteAPI.delete(row.id)
      ElMessage.success('删除成功')
      fetchList()
    } catch (e) {
      ElMessage.error('删除失败')
    }
  }).catch(() => {})
}

onMounted(() => {
  fetchList()
  fetchCourses()
})
</script>

<style scoped>
.table-toolbar {
  margin-bottom: 16px;
  display: flex;
  justify-content: flex-end;
}
.pagination-bar {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>
