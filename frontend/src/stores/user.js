import { defineStore } from 'pinia'
import { ref } from 'vue'
import { authAPI, userAPI } from '@/api'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || 'null'))
  const permissions = ref(JSON.parse(localStorage.getItem('permissions') || '[]'))

  const login = async (username, password) => {
    const res = await authAPI.login({ username, password })
    token.value = res.data.token
    userInfo.value = {
      userId: res.data.userId,
      username: res.data.username,
      realName: res.data.realName,
      userType: res.data.userType
    }
    localStorage.setItem('token', token.value)
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
    // 登录成功后加载权限
    await loadPermissions()
    return res
  }

  const loadPermissions = async () => {
    try {
      const res = await userAPI.permissions()
      permissions.value = res.data || []
      localStorage.setItem('permissions', JSON.stringify(permissions.value))
    } catch (e) {
      permissions.value = []
      localStorage.removeItem('permissions')
    }
  }

  const logout = () => {
    token.value = ''
    userInfo.value = null
    permissions.value = []
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
    localStorage.removeItem('permissions')
  }

  const isAdmin = () => userInfo.value?.userType === 1
  const isTeacher = () => userInfo.value?.userType === 2
  const isStudent = () => userInfo.value?.userType === 3
  const getUserType = () => userInfo.value?.userType

  /**
   * 检查当前用户是否拥有指定权限
   * @param {string} permCode 权限编码，如 'course:delete'
   * @returns {boolean}
   */
  const hasPermission = (permCode) => {
    if (!permCode) return true
    if (isAdmin()) return true
    return permissions.value.includes(permCode)
  }

  return { token, userInfo, permissions, login, logout, loadPermissions, isAdmin, isTeacher, isStudent, getUserType, hasPermission }
})
