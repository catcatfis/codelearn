import { createRouter, createWebHashHistory } from 'vue-router'
import Login from '@/views/Login.vue'
import Register from '@/views/Register.vue'
import MainLayout from '@/layout/MainLayout.vue'

const routes = [
  { path: '/login', name: 'Login', component: Login, meta: { title: '登录' } },
  { path: '/register', name: 'Register', component: Register, meta: { title: '用户注册' } },
  {
    path: '/',
    component: MainLayout,
    redirect: '/home',
    children: [
      { path: 'home', name: 'Dashboard', component: () => import('@/views/Dashboard.vue'), meta: { title: '首页', icon: 'DataAnalysis', roles: [1, 2, 3] } },
      { path: 'dashboard', redirect: '/home', meta: { hidden: true } },
      { path: 'user', name: 'UserList', component: () => import('@/views/UserList.vue'), meta: { title: '用户管理', icon: 'User', roles: [1], permCode: 'user:list' } },
      { path: 'role', name: 'RoleList', component: () => import('@/views/RoleList.vue'), meta: { title: '角色管理', icon: 'UserFilled', roles: [1], permCode: 'role:list' } },
      { path: 'course', name: 'CourseList', component: () => import('@/views/CourseList.vue'), meta: { title: '课程管理', icon: 'Reading', roles: [1, 2], permCode: 'course:list' } },
      { path: 'course/:id', name: 'CourseDetail', component: () => import('@/views/CourseDetail.vue'), meta: { title: '课程详情', hidden: true, roles: [1, 2, 3] } },
      { path: 'course-edit', name: 'CourseEdit', component: () => import('@/views/CourseEdit.vue'), meta: { title: '课程编辑', hidden: true, roles: [1, 2] } },
      { path: 'course-edit/:id', name: 'CourseEditId', component: () => import('@/views/CourseEdit.vue'), meta: { title: '课程编辑', hidden: true, roles: [1, 2] } },
      { path: 'learn/:courseId/:chapterId?', name: 'LearnView', component: () => import('@/views/LearnView.vue'), meta: { title: '课程学习', hidden: true, roles: [3] } },
      { path: 'chapter/:courseId', name: 'ChapterList', component: () => import('@/views/ChapterList.vue'), meta: { title: '章节管理', hidden: true, roles: [1, 2] } },
      { path: 'chapter-edit/:courseId', name: 'ChapterCreate', component: () => import('@/views/ChapterEdit.vue'), meta: { title: '新增章节', hidden: true, roles: [1, 2] } },
      { path: 'chapter-edit/:courseId/:id', name: 'ChapterEdit', component: () => import('@/views/ChapterEdit.vue'), meta: { title: '编辑章节', hidden: true, roles: [1, 2] } },
      { path: 'exam', name: 'ExamList', component: () => import('@/views/ExamList.vue'), meta: { title: '考试管理', icon: 'EditPen', roles: [1, 2, 3], permCode: 'exam:list' } },
      { path: 'exam/take/:id', name: 'ExamTake', component: () => import('@/views/ExamTake.vue'), meta: { title: '参加考试', hidden: true, roles: [3] } },
      { path: 'exam/grade/:examId', name: 'ExamGrade', component: () => import('@/views/ExamGrade.vue'), meta: { title: '批改试卷', hidden: true, roles: [1, 2] } },
      { path: 'enrollment', name: 'StudentEnrollment', component: () => import('@/views/StudentEnrollment.vue'), meta: { title: '选课管理', icon: 'Notebook', roles: [1, 3], permCode: 'enrollment:manage' } },
      { path: 'my-courses', redirect: '/enrollment', meta: { hidden: true } },
      { path: 'profile', name: 'Profile', component: () => import('@/views/Profile.vue'), meta: { title: '个人中心', icon: 'Avatar', roles: [1, 2, 3] } },
      { path: 'log', name: 'LogList', component: () => import('@/views/LogList.vue'), meta: { title: '操作日志', icon: 'Document', roles: [1], permCode: 'log:list' } },
      { path: 'ai', name: 'AIAssistant', component: () => import('@/views/AIAssistant.vue'), meta: { title: 'AI智能助手', icon: 'MagicStick', roles: [1, 2, 3], permCode: 'ai:assistant' } },
      { path: 'analysis', name: 'DataAnalysis', component: () => import('@/views/DataAnalysis.vue'), meta: { title: '数据分析', icon: 'TrendCharts', roles: [1, 2], permCode: 'data:dashboard' } },
      { path: 'prerequisite', name: 'CoursePrerequisiteList', component: () => import('@/views/CoursePrerequisiteList.vue'), meta: { title: '先修关系管理', icon: 'Share', roles: [1], permCode: 'prerequisite:manage' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/home' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

// 路由守卫
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  // 未登录访问非登录页
  if (to.path !== '/login' && to.path !== '/register' && !token) {
    next('/login')
    return
  }
  // 已登录访问登录/注册页
  if ((to.path === '/login' || to.path === '/register') && token) {
    next('/home')
    return
  }
  // 权限检查：如果路由有 permCode，检查用户是否拥有该权限
  if (to.meta?.permCode && token) {
    const perms = JSON.parse(localStorage.getItem('permissions') || '[]')
    const isAdmin = JSON.parse(localStorage.getItem('userInfo') || '{}').userType === 1
    if (!isAdmin && !perms.includes(to.meta.permCode)) {
      next('/home')
      return
    }
  }
  next()
})

export default router
