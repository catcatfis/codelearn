import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

const api = axios.create({
  baseURL: '/api',
  timeout: 15000
})

// 请求拦截器
api.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
}, error => Promise.reject(error))

// 响应拦截器
api.interceptors.response.use(response => {
  const res = response.data
  if (res.code !== 200) {
    ElMessage.error(res.msg || '请求失败')
    if (res.code === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      router.push('/login')
    }
    return Promise.reject(new Error(res.msg))
  }
  return res
}, error => {
  ElMessage.error('网络错误，请稍后重试')
  return Promise.reject(error)
})

// ========== 认证 API ==========
export const authAPI = {
  login: (data) => api.post('/auth/login', data),
  register: (data) => api.post('/auth/register', data)
}

// ========== 用户 API（管理CRUD）==========
export const userAPI = {
  page: (params) => api.get('/user/page', { params }),
  getById: (id) => api.get(`/user/${id}`),
  add: (data, roleId) => api.post('/user', data, { params: { roleId } }),
  update: (id, data, roleId) => api.put(`/user/${id}`, data, { params: { roleId } }),
  delete: (id) => api.delete(`/user/${id}`),
  resetPassword: (id) => api.put(`/user/${id}/reset-password`),
  permissions: () => api.get('/user/permissions')
}

// ========== 用户个人中心 API ==========
export const userProfileAPI = {
  current: () => api.get('/user-profile/current'),
  updateProfile: (data) => api.put('/user-profile/profile', data),
  changePassword: (params) => api.put('/user-profile/change-password', null, { params }),
  fetchUserInfo: () => api.get('/user-profile/current')
}

// ========== 选课 API ==========
export const studentCourseAPI = {
  list: (params) => api.get('/student-course/list', { params }),
  pageAll: (params) => api.get('/student-course/all', { params }),
  enroll: (params) => api.post('/student-course/enroll', null, { params }),
  unenroll: (params) => api.delete('/student-course/unenroll', { params }),
  updateProgress: (params) => api.put('/student-course/progress', null, { params }),
  rate: (params) => api.post('/student-course/rate', null, { params }),
  ratings: (params) => api.get('/student-course/ratings', { params }),
  teacherCourses: (teacherId) => api.get(`/student-course/teacher-courses/${teacherId}`)
}

// ========== 考试记录 API ==========
export const examRecordAPI = {
  submit: (data) => api.post('/exam-record/submit', data),
  records: (params) => api.get('/exam-record/records', { params }),
  submittedExamIds: (studentId) => api.get('/exam-record/submitted', { params: { studentId } }),
  stats: (params) => api.get('/exam-record/stats', { params }),
  pendingGrade: (examId) => api.get(`/exam-record/pending-grade/${examId}`),
  grade: (data) => api.post('/exam-record/grade', data),
  review: (examId, studentId) => api.get(`/exam-record/review/${examId}`, { params: { studentId } })
}

// ========== 角色 API ==========
export const roleAPI = {
  list: () => api.get('/role'),
  add: (data) => api.post('/role', data),
  update: (id, data) => api.put(`/role/${id}`, data),
  delete: (id) => api.delete(`/role/${id}`),
  getPermissions: (roleId) => api.get(`/role/${roleId}/permissions`),
  assignPermissions: (roleId, permIds) => api.post(`/role/${roleId}/permissions`, permIds)
}

// ========== 权限 API ==========
export const permissionAPI = {
  tree: () => api.get('/permission/tree'),
  list: () => api.get('/permission')
}

// ========== 课程 API（CRUD）==========
export const courseAPI = {
  page: (params) => api.get('/course/page', { params }),
  detail: (id) => api.get(`/course/${id}`),
  add: (data) => api.post('/course', data),
  update: (id, data) => api.put(`/course/${id}`, data),
  delete: (id) => api.delete(`/course/${id}`),
  publish: (id) => api.put(`/course/${id}/publish`)
}

// ========== 课程推荐 API ==========
export const courseRecommendAPI = {
  recommend: (params) => api.get('/course-recommend/recommend', { params }),
  hot: (limit) => api.get('/course-recommend/hot', { params: { limit } }),
  categoryStats: () => api.get('/course-recommend/category-stats'),
  difficultyStats: () => api.get('/course-recommend/difficulty-stats')
}

// ========== 章节 API ==========
export const chapterAPI = {
  tree: (courseId) => api.get(`/chapter/course/${courseId}`),
  detail: (id) => api.get(`/chapter/${id}`),
  add: (data) => api.post('/chapter', data),
  update: (id, data) => api.put(`/chapter/${id}`, data),
  delete: (id) => api.delete(`/chapter/${id}`)
}

// ========== 考试 API（CRUD）==========
export const examAPI = {
  page: (params) => api.get('/exam/page', { params }),
  detail: (id) => api.get(`/exam/${id}`),
  add: (data) => api.post('/exam', data),
  update: (id, data) => api.put(`/exam/${id}`, data),
  delete: (id) => api.delete(`/exam/${id}`),
  byChapter: (chapterId) => api.get(`/exam/by-chapter/${chapterId}`)
}

// ========== 日志 API ==========
export const logAPI = {
  page: (params) => api.get('/log/page', { params }),
  detail: (id) => api.get(`/log/${id}`)
}

// ========== 仪表盘 API ==========
export const dashboardAPI = {
  overview: () => api.get('/dashboard/overview'),
  categoryPie: () => api.get('/dashboard/category-pie'),
  difficultyBar: () => api.get('/dashboard/difficulty-bar'),
  enrollmentTrend: () => api.get('/dashboard/enrollment-trend'),
  userTypePie: () => api.get('/dashboard/user-type-pie'),
  examPassTrend: () => api.get('/dashboard/exam-pass-trend'),
  topCourses: () => api.get('/dashboard/top-courses'),
  studentHome: (studentId) => api.get('/dashboard/student-home', { params: { studentId } }),
  teacherHome: (teacherId) => api.get('/dashboard/teacher-home', { params: { teacherId } }),
  courseStudents: (courseId) => api.get('/dashboard/course-students', { params: { courseId } }),
  teacherCategoryPie: (teacherId) => api.get('/dashboard/teacher-category-pie', { params: { teacherId } }),
  teacherDifficultyBar: (teacherId) => api.get('/dashboard/teacher-difficulty-bar', { params: { teacherId } }),
  teacherEnrollmentTrend: (teacherId) => api.get('/dashboard/teacher-enrollment-trend', { params: { teacherId } })
}

// ========== 课程先修关系 API ==========
export const coursePrerequisiteAPI = {
  page: (params) => api.get('/course-prerequisites', { params }),
  add: (data) => api.post('/course-prerequisites', data),
  update: (id, data) => api.put(`/course-prerequisites/${id}`, data),
  delete: (id) => api.delete(`/course-prerequisites/${id}`),
  getByCourseId: (courseId) => api.get(`/course-prerequisites/course/${courseId}`)
}

// ========== 课程分类 API ==========
export const courseCategoryAPI = {
  list: () => api.get('/course-categories'),
  add: (data) => api.post('/course-categories', data),
  update: (id, data) => api.put(`/course-categories/${id}`, data),
  delete: (id) => api.delete(`/course-categories/${id}`)
}

// ========== 文件上传 API ==========
export const uploadAPI = {
  image: (file) => {
    const formData = new FormData()
    formData.append('file', file)
    return api.post('/upload/image', formData)
  },
  video: (file) => {
    const formData = new FormData()
    formData.append('file', file)
    return api.post('/upload/video', formData)
  }
}

// ========== AI API ==========
export const aiAPI = {
  chat: (data) => api.post('/ai/chat', data),
  chatStream: (data) => {
    const token = localStorage.getItem('token')
    return fetch('/api/ai/chat/stream', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { 'Authorization': `Bearer ${token}` } : {})
      },
      body: JSON.stringify(data)
    })
  },
  studyAdvice: (params) => api.get('/ai/study-advice', { params, timeout: 60000 }),
  generateQuestions: (data) => api.post('/ai/generate-questions', data, { timeout: 120000 }),
  knowledgeGraph: (studentId) => api.get('/ai/knowledge-graph', { params: { studentId }, timeout: 60000 }),
  learningPath: (params) => api.get('/ai/learning-path', { params, timeout: 120000 })
}

export default api
