<template>
  <div class="page-container">
    <div class="page-title">
      <el-icon><User /></el-icon>
      用户管理
    </div>

    <div class="section-card animate-fade-in">
      <div class="section-header">
        <div class="section-title-group">
          <span class="section-title">查询条件</span>
        </div>
        <div class="header-actions">
          <el-button type="primary" size="small" @click="openDialog()" v-if="userStore.hasPermission('user:add')">新增用户</el-button>
        </div>
      </div>
      <el-form :inline="true" :model="query" class="search-form">
        <el-form-item><el-input v-model="query.keyword" placeholder="用户名/姓名/手机号" clearable /></el-form-item>
        <el-form-item><el-select v-model="query.userType" placeholder="用户类型" clearable style="width: 140px"><el-option label="管理员" :value="1" /><el-option label="教师" :value="2" /><el-option label="学生" :value="3" /></el-select></el-form-item>
        <el-form-item><el-button type="primary" @click="fetchData">查询</el-button></el-form-item>
      </el-form>
    </div>

    <div class="section-card animate-fade-in" style="animation-delay: 0.1s">
      <div class="section-header">
        <div class="section-title-group">
          <span class="section-title">数据列表</span>
        </div>
      </div>
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="用户名" />
        <el-table-column prop="realName" label="姓名" />
        <el-table-column prop="email" label="邮箱" />
        <el-table-column prop="phone" label="手机号" />
        <el-table-column prop="userType" label="用户类型" width="100">
          <template #default="{ row }">{{ ['', '管理员', '教师', '学生'][row.userType] || '未知' }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '正常' : '禁用' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="240" v-if="userStore.hasPermission('user:edit') || userStore.hasPermission('user:delete')">
          <template #default="{ row }">
            <el-button v-if="userStore.hasPermission('user:edit') && canManageUserType(row.userType)" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button v-if="userStore.hasPermission('user:edit') && canManageUserType(row.userType)" size="small" type="warning" @click="handleReset(row.id)">重置密码</el-button>
            <el-button v-if="userStore.hasPermission('user:delete') && canManageUserType(row.userType)" size="small" type="danger" @click="handleDelete(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination style="margin-top:20px;justify-content:flex-end" v-model:current-page="query.page" :page-size="query.size" :total="total" layout="total, prev, pager, next" @current-change="fetchData" />
    </div>

    <!-- 新增/编辑弹窗 -->
    <el-dialog :title="dialogTitle" v-model="dialogVisible" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="用户名"><el-input v-model="form.username" /></el-form-item>
        <el-form-item label="密码" v-if="!form.id"><el-input v-model="form.password" type="password" /></el-form-item>
        <el-form-item label="真实姓名"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="用户类型"><el-select v-model="form.userType" :disabled="isTeacher"><el-option v-for="t in availableUserTypes" :key="t.value" :label="t.label" :value="t.value" /></el-select></el-form-item>
        <el-form-item label="角色"><el-select v-model="selectedRole" placeholder="请选择角色"><el-option v-for="r in availableRoles" :key="r.id" :label="r.roleName" :value="r.id" /></el-select></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialogVisible = false">取消</el-button><el-button type="primary" @click="handleSave">确定</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { userAPI, roleAPI, permissionAPI } from '@/api'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { User } from '@element-plus/icons-vue'

const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin())
const isTeacher = computed(() => userStore.isTeacher())
// 教师可以分配学生类角色，但不能分配管理类角色
// 通过角色的权限来判断：如果角色拥有管理类权限（如 role:list、role:add 等），则教师不能分配
const availableRoles = ref([])

// 检查角色是否为管理类角色（拥有角色管理权限）
const isManagementRole = async (roleId) => {
  try {
    // 定义管理类权限列表（只有角色管理权限被视为管理类）
    // 用户管理权限（user:*）不被视为管理类，因为这是业务功能
    const managementPermissions = new Set([
      'role:list', 'role:add', 'role:edit', 'role:delete'
    ])
    
    // 查询该角色的权限列表
    const permRes = await roleAPI.getPermissions(roleId)
    const permIds = permRes.data || []
    
    // 如果没有权限，不是管理类角色
    if (!permIds || permIds.length === 0) {
      return false
    }
    
    // 获取所有权限的详细信息
    const allPermsRes = await permissionAPI.list()
    const allPerms = allPermsRes.data || []
    const permMap = new Map(allPerms.map(p => [p.id, p.permCode]))
    
    // 检查是否拥有任何管理类权限
    for (const permId of permIds) {
      const permCode = permMap.get(permId)
      if (permCode && managementPermissions.has(permCode)) {
        return true
      }
    }
    
    return false
  } catch (e) {
    console.error(`检查角色权限失败:`, e)
    return false // 出错时默认允许
  }
}

// 获取当前用户可以管理的用户类型
const getManageableUserTypes = () => {
  const permissions = userStore.permissions || []
  const manageableTypes = new Set()
  
  // 定义用户类型管理权限
  const canManageStudents = permissions.includes('user:manage-students')
  const canManageTeachers = permissions.includes('user:manage-teachers')
  
  // 如果拥有对应的管理权限，则添加到可管理列表中
  if (canManageStudents) {
    manageableTypes.add(3) // 学生
  }
  if (canManageTeachers) {
    manageableTypes.add(2) // 教师
  }
  
  // 如果没有明确的用户类型管理权限，但有基础的用户管理权限，则默认可以管理所有用户（向后兼容）
  if (!canManageStudents && !canManageTeachers) {
    if (permissions.includes('user:list') || permissions.includes('user:add') || 
        permissions.includes('user:edit') || permissions.includes('user:delete')) {
      manageableTypes.add(2) // 教师
      manageableTypes.add(3) // 学生
    }
  }
  
  return manageableTypes
}

// 检查是否可以操作指定用户类型的用户
const canManageUserType = (userType) => {
  const manageableTypes = getManageableUserTypes()
  // 如果没有权限限制（空集或管理员），则允许所有操作
  if (manageableTypes.size === 0 || isAdmin.value) {
    return true
  }
  return manageableTypes.has(userType)
}
// 教师只能创建学生类型
const availableUserTypes = computed(() => {
  const manageableTypes = getManageableUserTypes()
  const allTypes = [
    { label: '管理员', value: 1 },
    { label: '教师', value: 2 },
    { label: '学生', value: 3 }
  ]
  
  // 如果没有限制或是管理员，返回所有类型
  if (manageableTypes.size === 0 || isAdmin.value) {
    return allTypes
  }
  
  // 否则只返回可管理的用户类型
  return allTypes.filter(t => manageableTypes.has(t.value))
})

const tableData = ref([])
const loading = ref(false)
const total = ref(0)
const query = reactive({ page: 1, size: 10, keyword: '', userType: null })

const dialogVisible = ref(false)
const dialogTitle = ref('新增用户')
const form = reactive({})
const selectedRole = ref(null)
const roles = ref([])

onMounted(async () => {
  try {
    await fetchData()
    const r = await roleAPI.list()
    roles.value = r.data
    
    // 如果是教师，过滤掉管理类角色
    if (isTeacher.value) {
      const filteredRoles = []
      for (const role of roles.value) {
        const isMgmt = await isManagementRole(role.id)
        if (!isMgmt) {
          filteredRoles.push(role)
        }
      }
      availableRoles.value = filteredRoles
    } else {
      availableRoles.value = roles.value
    }
  } catch (e) {
    console.error('加载用户管理页面失败:', e)
  }
})

const fetchData = async () => {
  try {
    loading.value = true
    const res = await userAPI.page(query)
    tableData.value = res.data.records
    total.value = res.data.total
    loading.value = false
  } catch (e) {
    loading.value = false
    console.error('获取用户列表失败:', e)
  }
}

const openDialog = (row) => {
  dialogTitle.value = row ? '编辑用户' : '新增用户'
  // 先重置表单，避免残留上次数据
  Object.assign(form, { id: undefined, username: '', password: '', realName: '', email: '', phone: '', userType: 3 })
  if (row) {
    Object.assign(form, { id: row.id, username: row.username, realName: row.realName, email: row.email, phone: row.phone, userType: row.userType })
  }
  // 回填角色
  selectedRole.value = row?.roleId || null
  // 根据权限限制用户类型选择
  const manageableTypes = getManageableUserTypes()
  if (manageableTypes.size > 0 && !isAdmin.value) {
    // 如果有权限限制且不是管理员，强制设置为可管理的类型
    if (!manageableTypes.has(form.userType)) {
      // 如果当前用户的类型不在可管理范围内，设置为第一个可管理的类型
      form.userType = Array.from(manageableTypes)[0]
    }
  }
  dialogVisible.value = true
}

const handleSave = async () => {
  try {
    if (form.id) {
      await userAPI.update(form.id, form, selectedRole.value)
    } else {
      await userAPI.add(form, selectedRole.value)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    fetchData()
  } catch (e) {
    console.error('保存用户失败:', e)
  }
}

const handleReset = async (id) => {
  try {
    await ElMessageBox.confirm('确认重置密码为 123456？')
    await userAPI.resetPassword(id)
    ElMessage.success('密码已重置')
  } catch (e) {
    if (e !== 'cancel') console.error('重置密码失败:', e)
  }
}

const handleDelete = async (id) => {
  try {
    await ElMessageBox.confirm('确认删除该用户？')
    await userAPI.delete(id)
    ElMessage.success('删除成功')
    fetchData()
  } catch (e) {
    if (e !== 'cancel') console.error('删除用户失败:', e)
  }
}
</script>

<style scoped>
.search-form { margin-bottom: 16px; }
</style>
