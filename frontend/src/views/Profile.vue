<template>
  <div class="profile-page">
    <div class="page-title">
      <el-icon><UserFilled /></el-icon> 个人中心
    </div>

    <div class="profile-layout">
      <!-- 左侧：用户信息卡 -->
      <div class="profile-sidebar">
        <el-card class="profile-card animate-fade-in">
          <div class="profile-avatar-section">
            <div class="avatar-wrapper">
              <el-avatar :size="80" :src="userInfo.avatar || defaultAvatar" class="profile-avatar" />
            </div>
            <h3 class="profile-name">{{ userInfo.realName || userInfo.username }}</h3>
            <el-tag :type="userTypeTagType" size="small" class="profile-role-tag">{{ userTypeText }}</el-tag>
          </div>

          <div class="profile-info-list">
            <div class="info-item">
              <el-icon class="info-icon"><UserFilled /></el-icon>
              <span class="info-text">{{ userInfo.username }}</span>
            </div>
            <div class="info-item">
              <el-icon class="info-icon"><svg viewBox="0 0 1024 1024" xmlns="http://www.w3.org/2000/svg"><path d="M874.2 376.4c-32-106.4-100.4-196.4-192-257.2C612 86 560.8 64 505.2 55.6c-48-7.2-97.2-4.4-144 8.4C314.4 77 180 169.2 114.4 308.8c-56 120.4-52 256 10 374 50 94.8 130.4 170.8 230 214.8 50.4 22 104 33.6 158 35.2 60.4 1.6 120.8-9.2 176.8-31.6 68-27.6 127.6-72.8 171.6-130.4 53.2-70 83.2-156.8 86-244.8.8-28.8-2.4-57.6-8.6-86zM512 192c88.4 0 160 71.6 160 160s-71.6 160-160 160-160-71.6-160-160 71.6-160 160-160zm0 640c-106 0-192-86-192-192 0-42.8 14-82.4 37.6-114.2C396 472.8 450.4 480 512 480s116-7.2 154.4-54.2C690 457.6 704 497.2 704 540c0 106-86 192-192 192z"/></svg></el-icon>
              <span class="info-text">{{ userInfo.email || '未设置' }}</span>
            </div>
            <div class="info-item">
              <el-icon class="info-icon"><svg viewBox="0 0 1024 1024" xmlns="http://www.w3.org/2000/svg"><path d="M790.4 233.6c-32-36-70-64-116-84-58-26-122-28-182-6-48 18-90 50-120 90-30-40-72-72-120-90-60-22-124-20-182 6-46 20-84 48-116 84-52 58-80 136-80 220v464c0 17.6 14.4 32 32 32h192c17.6 0 32-14.4 32-32V453.6c0-8.8 3.2-17.2 9.2-23.6 13.6-14.4 34-14.4 47.6 0 6 6.4 9.2 14.8 9.2 23.6v464c0 17.6 14.4 32 32 32h192c17.6 0 32-14.4 32-32V453.6c0-8.8 3.2-17.2 9.2-23.6 13.6-14.4 34-14.4 47.6 0 6 6.4 9.2 14.8 9.2 23.6v464c0 17.6 14.4 32 32 32h192c17.6 0 32-14.4 32-32V453.6c0-84-28-162-80-220z"/></svg></el-icon>
              <span class="info-text">{{ userInfo.phone || '未设置' }}</span>
            </div>
            <div class="info-item">
              <el-icon class="info-icon"><svg viewBox="0 0 1024 1024" xmlns="http://www.w3.org/2000/svg"><path d="M512 128c-70.7 0-128 57.3-128 128v96c0 17.7 14.3 32 32 32h192c17.7 0 32-14.3 32-32v-96c0-70.7-57.3-128-128-128zM384 448H192c-17.7 0-32 14.3-32 32v384c0 17.7 14.3 32 32 32h640c17.7 0 32-14.3 32-32V480c0-17.7-14.3-32-32-32H640v-64c0-70.7-57.3-128-128-128s-128 57.3-128 128v64zm128-224a96 96 0 0 1 96 96v64H416v-64a96 96 0 0 1 96-96z"/></svg></el-icon>
              <span class="info-text">{{ genderText }}</span>
            </div>
            <div class="info-item">
              <el-icon class="info-icon"><svg viewBox="0 0 1024 1024" xmlns="http://www.w3.org/2000/svg"><path d="M512 64C264.6 64 64 264.6 64 512s200.6 448 448 448 448-200.6 448-448S759.4 64 512 64zm0 820c-205.4 0-372-166.6-372-372s166.6-372 372-372 372 166.6 372 372-166.6 372-372 372z"/><path d="M512 140c-205.4 0-372 166.6-372 372s166.6 372 372 372 372-166.6 372-372-166.6-372-372-372zm0 684c-172.2 0-312-139.8-312-312s139.8-312 312-312 312 139.8 312 312-139.8 312-312 312z"/><path d="M686.7 638.6L544.1 532.8c18.4-20.4 29.9-47.2 29.9-76.8 0-63.6-51.6-115.2-115.2-115.2s-115.2 51.6-115.2 115.2 51.6 115.2 115.2 115.2c14.4 0 28-2.4 40.8-7.2l142.8 105.8c6 4.4 14.4 3.2 19.2-2.4l0-.2c4.8-6 4.8-14.4-0.9-18.8z"/></svg></el-icon>
              <span class="info-text">注册：{{ formatDate(userInfo.createTime) }}</span>
            </div>
            <div class="info-item">
              <el-icon class="info-icon"><svg viewBox="0 0 1024 1024" xmlns="http://www.w3.org/2000/svg"><path d="M512 64C264.6 64 64 264.6 64 512s200.6 448 448 448 448-200.6 448-448S759.4 64 512 64zm0 820c-205.4 0-372-166.6-372-372s166.6-372 372-372 372 166.6 372 372-166.6 372-372 372z"/><path d="M623.2 512c0-17.7-14.3-32-32-32H432c-17.7 0-32 14.3-32 32v32c0 17.7 14.3 32 32 32h159.2c17.7 0 32-14.3 32-32v-32z"/><path d="M512 140c-205.4 0-372 166.6-372 372s166.6 372 372 372 372-166.6 372-372-166.6-372-372-372zm0 684c-172.2 0-312-139.8-312-312s139.8-312 312-312 312 139.8 312 312-139.8 312-312 312z"/></svg></el-icon>
              <span class="info-text">登录：{{ formatDate(userInfo.lastLoginTime) }}</span>
            </div>
          </div>
        </el-card>
      </div>

      <!-- 右侧：编辑/操作区 -->
      <div class="profile-main">
        <el-card class="animate-fade-in" style="animation-delay: 0.1s">
          <el-tabs v-model="activeTab" class="profile-tabs">
            <el-tab-pane label="编辑资料" name="basic">
              <el-form :model="editForm" :rules="editRules" ref="editFormRef" label-width="100px">
                <el-form-item label="头像">
                  <div class="avatar-edit-area">
                    <el-avatar :size="60" :src="editForm.avatar || defaultAvatar" />
                    <div class="avatar-upload-row">
                      <el-upload
                        action=""
                        :auto-upload="false"
                        :show-file-list="false"
                        :on-change="handleAvatarUpload"
                        accept="image/*"
                      >
                        <el-button type="primary" size="small">本地上传</el-button>
                      </el-upload>
                      <el-input v-model="editForm.avatar" placeholder="或输入图片链接" clearable style="flex:1;" />
                    </div>
                  </div>
                </el-form-item>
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

        <!-- 统计卡片 -->
        <div class="stats-row animate-fade-in" style="animation-delay: 0.15s">
          <div class="stat-card gradient-primary">
            <div class="stat-value">{{ studyStats.stat1 }}</div>
            <div class="stat-label">{{ statLabels[0] }}</div>
          </div>
          <div class="stat-card gradient-success">
            <div class="stat-value">{{ studyStats.stat2 }}</div>
            <div class="stat-label">{{ statLabels[1] }}</div>
          </div>
          <div class="stat-card gradient-accent">
            <div class="stat-value">{{ studyStats.stat3 }}</div>
            <div class="stat-label">{{ statLabels[2] }}</div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useUserStore } from '@/stores/user'
import { userAPI, userProfileAPI, studentCourseAPI, examRecordAPI, dashboardAPI, uploadAPI } from '@/api'
import { ElMessage } from 'element-plus'
import { formatDate } from '@/utils/format'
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

const editForm = reactive({
  realName: '',
  email: '',
  phone: '',
  gender: 0,
  avatar: ''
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

const handleAvatarUpload = async (file) => {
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
    editForm.avatar = res.data
    ElMessage.success('头像上传成功')
  } catch (e) {
    console.error('头像上传失败:', e)
  }
}

const handleUpdateProfile = async () => {
  await editFormRef.value.validate()
  updateLoading.value = true
  try {
    await userAPI.update(userInfo.value.userId, editForm)
    ElMessage.success('资料更新成功')
    // 刷新本地用户信息
    const res = await userProfileAPI.current()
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
    await userProfileAPI.changePassword({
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

const studyStats = reactive({ stat1: 0, stat2: 0, stat3: 0 })

const statLabels = computed(() => {
  const type = userInfo.value.userType
  if (type === 2) return ['我的课程', '已发布', '选课人次']
  if (type === 1) return ['用户总数', '课程总数', '选课人次']
  return ['选课数', '考试数', '平均分']
})

onMounted(async () => {
  // 先获取最新用户信息，确保 email、phone 等字段完整
  try {
    const res = await userProfileAPI.current()
    if (res.data) {
      userStore.userInfo = { ...userStore.userInfo, ...res.data }
      localStorage.setItem('userInfo', JSON.stringify(userStore.userInfo))
    }
  } catch (e) {
    console.error('获取用户信息失败:', e)
  }

  // 初始化表单
  editForm.realName = userInfo.value.realName || ''
  editForm.email = userInfo.value.email || ''
  editForm.phone = userInfo.value.phone || ''
  editForm.gender = userInfo.value.gender || 0
  editForm.avatar = userInfo.value.avatar || ''

  // 根据角色加载统计
  try {
    const type = userInfo.value.userType
    if (type === 2) {
      // 教师：调用 teacherHome
      const res = await dashboardAPI.teacherHome(userInfo.value.userId)
      const d = res.data || {}
      studyStats.stat1 = d.myCourseCount || 0
      studyStats.stat2 = d.publishedCount || 0
      studyStats.stat3 = d.totalEnroll || 0
    } else if (type === 1) {
      // 管理员：调用 overview
      const res = await dashboardAPI.overview()
      const d = res.data || {}
      studyStats.stat1 = d.userStats?.totalUsers || d.totalUsers || 0
      studyStats.stat2 = d.totalCourses || 0
      studyStats.stat3 = d.totalEnrollments || 0
    } else {
      // 学生：与首页/数据分析页保持一致，使用后端过滤后的数据（只统计章节测试和期末考试）
      const scRes = await studentCourseAPI.list({ studentId: userInfo.value.userId })
      studyStats.stat1 = scRes.data?.length || 0
      const homeRes = await dashboardAPI.studentHome(userInfo.value.userId)
      const d = homeRes.data || {}
      studyStats.stat2 = d.examCount || 0
      studyStats.stat3 = d.avgScore || 0
    }
  } catch (e) {
    console.error('加载个人统计失败:', e)
  }
})
</script>

<style scoped>
.profile-page {
  padding: 0;
}

.page-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 22px;
  font-weight: 600;
  color: var(--color-primary, #409eff);
  margin-bottom: 24px;
}

/* 左右分栏布局 */
.profile-layout {
  display: flex;
  gap: 24px;
  align-items: flex-start;
}

.profile-sidebar {
  width: 320px;
  flex-shrink: 0;
}

.profile-main {
  flex: 1;
  min-width: 0;
}

/* 左侧用户卡 */
.profile-card {
  border-radius: 16px;
  overflow: hidden;
}

.profile-card :deep(.el-card__body) {
  padding: 0;
}

.profile-avatar-section {
  padding: 32px 24px 24px;
  text-align: center;
  background: var(--color-primary);
  color: #fff;
}

.avatar-wrapper {
  display: inline-block;
  border: 3px solid rgba(255, 255, 255, 0.85);
  border-radius: 50%;
  padding: 3px;
  background: rgba(255, 255, 255, 0.2);
}

.profile-avatar {
  display: block;
}

.profile-name {
  margin: 12px 0 8px;
  font-size: 20px;
  font-weight: 700;
  color: #fff;
}

.profile-role-tag {
  background: rgba(255, 255, 255, 0.2) !important;
  border: none !important;
  color: #fff !important;
}

/* 图标+文字信息列表 */
.profile-info-list {
  padding: 16px 20px;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 4px;
  border-bottom: 1px solid var(--color-border, #ebeef5);
  transition: background 0.2s;
}

.info-item:last-child {
  border-bottom: none;
}

.info-item:hover {
  background: var(--color-bg-light, #f5f7fa);
  border-radius: 8px;
  padding-left: 8px;
  padding-right: 8px;
}

.info-icon {
  width: 18px;
  height: 18px;
  color: var(--color-primary, #409eff);
  flex-shrink: 0;
}

.info-text {
  color: var(--color-text-regular, #606266);
  font-size: 14px;
  line-height: 1.5;
}

/* 统计卡片 - 全宽布局 */
.profile-main .stats-row {
  display: flex;
  gap: 16px;
  margin-top: 20px;
}

.profile-main .stat-card {
  flex: 1;
  border-radius: 12px;
  padding: 24px 16px;
  text-align: center;
  color: #fff;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  transition: transform 0.2s, box-shadow 0.2s;
}

.profile-main .stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.15);
}

.profile-main .stat-value {
  font-size: 32px;
  font-weight: 700;
  line-height: 1.2;
  margin-bottom: 6px;
  color: #fff !important;
}

.profile-main .stat-label {
  font-size: 14px;
  opacity: 0.9;
  color: #fff !important;
}

.gradient-primary {
  background: var(--color-primary);
}

.gradient-success {
  background: var(--color-success);
}

.gradient-accent {
  background: var(--color-accent);
}

/* 右侧编辑区 */
.profile-main .el-card {
  border-radius: 16px;
}

.profile-tabs :deep(.el-tabs__header) {
  margin-bottom: 24px;
}

.profile-tabs :deep(.el-tabs__item) {
  font-size: 15px;
  font-weight: 600;
}

.profile-tabs :deep(.el-tabs__active-bar) {
  height: 3px;
  border-radius: 2px;
}

.profile-tabs :deep(.el-form-item) {
  margin-bottom: 22px;
}

.profile-tabs :deep(.el-button--primary) {
  padding: 10px 32px;
  border-radius: 8px;
  font-weight: 600;
}

/* 头像编辑 */
.avatar-edit-area {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.avatar-upload-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

/* 响应式 */
@media (max-width: 900px) {
  .profile-layout {
    flex-direction: column;
  }

  .profile-sidebar {
    width: 100%;
  }
}
</style>
