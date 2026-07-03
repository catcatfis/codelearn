<template>
  <div>
    <div class="page-title">
      <el-icon><UserFilled /></el-icon> 个人中心
    </div>

    <el-row :gutter="20">
      <!-- 左侧：个人信息卡片 -->
      <el-col :xs="24" :md="8">
        <el-card class="profile-card animate-fade-in">
          <div class="profile-avatar-section">
            <el-avatar :size="100" :src="userInfo.avatar || defaultAvatar" />
            <h3 class="profile-name">{{ userInfo.realName || userInfo.username }}</h3>
            <el-tag :type="userTypeTagType" size="small">{{ userTypeText }}</el-tag>
          </div>

          <el-divider />

          <div class="profile-info-list">
            <div class="info-item">
              <span class="info-label">用户名</span>
              <span class="info-value">{{ userInfo.username }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">邮箱</span>
              <span class="info-value">{{ userInfo.email || '未设置' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">手机号</span>
              <span class="info-value">{{ userInfo.phone || '未设置' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">性别</span>
              <span class="info-value">{{ genderText }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">注册时间</span>
              <span class="info-value">{{ formatDate(userInfo.createTime) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">最后登录</span>
              <span class="info-value">{{ formatDate(userInfo.lastLoginTime) }}</span>
            </div>
          </div>
        </el-card>
      </el-col>

      <!-- 右侧：编辑区域 -->
      <el-col :xs="24" :md="16">
        <el-card class="animate-fade-in" style="animation-delay: 0.1s">
          <template #header>
            <div class="card-header">
              <span><el-icon><Edit /></el-icon> 编辑资料</span>
            </div>
          </template>

          <el-tabs v-model="activeTab">
            <el-tab-pane label="基本信息" name="basic">
              <el-form :model="editForm" :rules="editRules" ref="editFormRef" label-width="100px">
                <el-form-item label="真实姓名" prop="realName">
                  <el-input v-model="editForm.realName" placeholder="请输入真实姓名" />
                </el-form-item>
                <el-form-item label="邮箱" prop="email">
                  <el-input v-model="editForm.email" placeholder="请输入邮箱地址" />
                </el-form-item>
                <el-form-item label="手机号" prop="phone">
                  <el-input v-model="editForm.phone" placeholder="请输入手机号" />
                </el-form-item>
                <el-form-item label="性别">
                  <el-radio-group v-model="editForm.gender">
                    <el-radio :label="0">保密</el-radio>
                    <el-radio :label="1">男</el-radio>
                    <el-radio :label="2">女</el-radio>
                  </el-radio-group>
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" @click="handleUpdateProfile" :loading="updateLoading">保存修改</el-button>
                </el-form-item>
              </el-form>
            </el-tab-pane>

            <el-tab-pane label="修改密码" name="password">
              <el-form :model="pwdForm" :rules="pwdRules" ref="pwdFormRef" label-width="100px">
                <el-form-item label="原密码" prop="oldPassword">
                  <el-input v-model="pwdForm.oldPassword" type="password" placeholder="请输入原密码" show-password />
                </el-form-item>
                <el-form-item label="新密码" prop="newPassword">
                  <el-input v-model="pwdForm.newPassword" type="password" placeholder="请输入新密码" show-password />
                </el-form-item>
                <el-form-item label="确认密码" prop="confirmPassword">
                  <el-input v-model="pwdForm.confirmPassword" type="password" placeholder="请再次输入新密码" show-password />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" @click="handleChangePassword" :loading="pwdLoading">修改密码</el-button>
                </el-form-item>
              </el-form>
            </el-tab-pane>
          </el-tabs>
        </el-card>

        <!-- 学习统计 -->
        <el-card class="animate-fade-in" style="margin-top: 20px; animation-delay: 0.2s">
          <template #header>
            <div class="card-header">
              <span><el-icon><DataLine /></el-icon> 学习统计</span>
            </div>
          </template>
          <el-row :gutter="20">
            <el-col :span="8">
              <div class="study-stat-item">
                <div class="study-stat-value">{{ studyStats.courseCount }}</div>
                <div class="study-stat-label">已选课程</div>
              </div>
            </el-col>
            <el-col :span="8">
              <div class="study-stat-item">
                <div class="study-stat-value">{{ studyStats.examCount }}</div>
                <div class="study-stat-label">参加考试</div>
              </div>
            </el-col>
            <el-col :span="8">
              <div class="study-stat-item">
                <div class="study-stat-value">{{ studyStats.avgScore }}</div>
                <div class="study-stat-label">平均成绩</div>
              </div>
            </el-col>
          </el-row>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useUserStore } from '@/stores/user'
import { userAPI, studentCourseAPI, examRecordAPI } from '@/api'
import { ElMessage } from 'element-plus'
import { UserFilled, Edit, DataLine } from '@element-plus/icons-vue'

const userStore = useUserStore()
const userInfo = computed(() => userStore.userInfo || {})
const defaultAvatar = 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'

const activeTab = ref('basic')
const updateLoading = ref(false)
const pwdLoading = ref(false)

const userTypeText = computed(() => {
  const map = { 1: '管理员', 2: '教师', 3: '学生' }
  return map[userInfo.value.userType] || '未知'
})

const userTypeTagType = computed(() => {
  const map = { 1: 'danger', 2: 'warning', 3: 'success' }
  return map[userInfo.value.userType] || 'info'
})

const genderText = computed(() => {
  const map = { 0: '保密', 1: '男', 2: '女' }
  return map[userInfo.value.gender] || '保密'
})

const formatDate = (date) => {
  if (!date) return '暂无'
  return new Date(date).toLocaleString('zh-CN')
}

const editForm = reactive({
  realName: '',
  email: '',
  phone: '',
  gender: 0
})

const editRules = {
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  email: [{ required: true, message: '请输入邮箱', trigger: 'blur' }, { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }, { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }]
}

const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const validateConfirmPwd = (rule, value, callback) => {
  if (value !== pwdForm.newPassword) {
    callback(new Error('两次输入密码不一致'))
  } else {
    callback()
  }
}

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [{ required: true, message: '请输入新密码', trigger: 'blur' }, { min: 6, message: '密码长度不少于6位', trigger: 'blur' }],
  confirmPassword: [{ required: true, validator: validateConfirmPwd, trigger: 'blur' }]
}

const editFormRef = ref(null)
const pwdFormRef = ref(null)

const handleUpdateProfile = async () => {
  await editFormRef.value.validate()
  updateLoading.value = true
  try {
    await userAPI.update(userInfo.value.userId, editForm)
    ElMessage.success('资料更新成功')
    // 刷新本地用户信息
    const res = await userAPI.current()
    userStore.userInfo = { ...userStore.userInfo, ...res.data }
    localStorage.setItem('userInfo', JSON.stringify(userStore.userInfo))
  } catch (e) {
    // error handled by interceptor
  } finally {
    updateLoading.value = false
  }
}

const handleChangePassword = async () => {
  await pwdFormRef.value.validate()
  pwdLoading.value = true
  try {
    await userAPI.changePassword({
      oldPwd: pwdForm.oldPassword,
      newPwd: pwdForm.newPassword
    })
    ElMessage.success('密码修改成功，请重新登录')
    userStore.logout()
  } catch (e) {
    // error handled by interceptor
  } finally {
    pwdLoading.value = false
  }
}

const studyStats = reactive({ courseCount: 0, examCount: 0, avgScore: 0 })

onMounted(async () => {
  // 初始化表单
  editForm.realName = userInfo.value.realName || ''
  editForm.email = userInfo.value.email || ''
  editForm.phone = userInfo.value.phone || ''
  editForm.gender = userInfo.value.gender || 0

  // 加载学习统计
  try {
    const scRes = await studentCourseAPI.list({ studentId: userInfo.value.userId })
    studyStats.courseCount = scRes.data?.length || 0
    const erRes = await examRecordAPI.list({ studentId: userInfo.value.userId })
    const records = erRes.data || []
    studyStats.examCount = records.length
    studyStats.avgScore = records.length > 0
      ? (records.reduce((sum, r) => sum + (r.score || 0), 0) / records.length).toFixed(1)
      : 0
  } catch (e) {
    // ignore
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

.profile-card {
  text-align: center;
}

.profile-avatar-section {
  padding: 20px 0;
}

.profile-name {
  margin: 12px 0 8px;
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
}

.profile-info-list {
  text-align: left;
}

.info-item {
  display: flex;
  justify-content: space-between;
  padding: 10px 0;
  border-bottom: 1px solid #f0f0f0;
}

.info-item:last-child {
  border-bottom: none;
}

.info-label {
  color: var(--text-muted);
  font-size: 14px;
}

.info-value {
  color: var(--text-primary);
  font-size: 14px;
  font-weight: 500;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
}

.study-stat-item {
  text-align: center;
  padding: 16px;
}

.study-stat-value {
  font-size: 32px;
  font-weight: bold;
  color: var(--primary-color);
  line-height: 1;
  margin-bottom: 8px;
}

.study-stat-label {
  color: var(--text-muted);
  font-size: 14px;
}
</style>
