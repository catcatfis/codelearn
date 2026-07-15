<template>
  <div class="page-container">
    <div class="page-title">
      <el-icon><User /></el-icon>
      角色管理
    </div>

    <div class="section-card animate-fade-in">
      <div class="section-header">
        <div class="section-title-group">
          <span class="section-title">数据列表</span>
        </div>
        <div class="header-actions">
          <el-button v-if="userStore.hasPermission('role:add')" type="primary" size="small" @click="openDialog()">新增角色</el-button>
        </div>
      </div>

      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="roleName" label="角色名称" />
        <el-table-column prop="roleCode" label="角色编码" />
        <el-table-column prop="description" label="描述" />
        <el-table-column prop="sortOrder" label="排序" width="80" />
        <el-table-column label="操作" width="300">
          <template #default="{ row }">
            <el-button v-if="userStore.hasPermission('role:edit')" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button v-if="userStore.hasPermission('role:edit')" size="small" type="warning" @click="openPermDialog(row)">分配权限</el-button>
            <el-button v-if="userStore.hasPermission('role:delete')" size="small" type="danger" @click="handleDelete(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog :title="dialogTitle" v-model="dialogVisible" width="400px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="角色名称"><el-input v-model="form.roleName" /></el-form-item>
        <el-form-item label="角色编码"><el-input v-model="form.roleCode" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialogVisible = false">取消</el-button><el-button type="primary" @click="handleSave">确定</el-button></template>
    </el-dialog>

    <el-dialog title="分配权限" v-model="permDialogVisible" width="400px" class="perm-assign-dialog">
      <el-tree :data="permTree" show-checkbox node-key="id" ref="permTreeRef" default-expand-all check-strictly
        :props="{ label: 'permName', children: 'children' }" @check="handlePermCheck" />
      <template #footer><el-button @click="permDialogVisible = false">取消</el-button><el-button type="primary" @click="handleAssignPerms">确定</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { User } from '@element-plus/icons-vue'
import { roleAPI, permissionAPI } from '@/api'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'

const userStore = useUserStore()

const tableData = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const dialogTitle = ref('新增角色')
const form = reactive({})
const permDialogVisible = ref(false)
const permTree = ref([])
const permTreeRef = ref(null)
const currentRoleId = ref(null)

const fetchData = async () => {
  try {
    loading.value = true
    const r = await roleAPI.list()
    tableData.value = r.data
    loading.value = false
  } catch (e) {
    loading.value = false
    console.error('获取角色列表失败:', e)
  }
}

onMounted(fetchData)

const openDialog = (row) => {
  dialogTitle.value = row ? '编辑角色' : '新增角色'
  // 重置表单，避免残留上次数据
  Object.assign(form, { id: undefined, roleName: '', roleCode: '', description: '', sortOrder: 0 })
  if (row) {
    Object.assign(form, { id: row.id, roleName: row.roleName, roleCode: row.roleCode, description: row.description, sortOrder: row.sortOrder })
  }
  dialogVisible.value = true
}

const handleSave = async () => {
  try {
    if (form.id) { await roleAPI.update(form.id, form) } else { await roleAPI.add(form) }
    ElMessage.success('保存成功'); dialogVisible.value = false; fetchData()
  } catch (e) {
    console.error('保存角色失败:', e)
  }
}

const handleDelete = async (id) => {
  try {
    await ElMessageBox.confirm('确认删除该角色？')
    await roleAPI.delete(id)
    ElMessage.success('删除成功'); fetchData()
  } catch (e) {
    if (e !== 'cancel') console.error('删除角色失败:', e)
  }
}

// 不控制任何功能的纯分组权限编码（仅作为权限树结构节点，勾选无实际效果）
const GROUP_ONLY_PERMS = ['system:manage', 'course:manage', 'chapter:manage', 'exam:manage', 'data:manage']

const markDisabledNodes = (nodes) => {
  if (!nodes) return
  nodes.forEach(node => {
    if (GROUP_ONLY_PERMS.includes(node.permCode)) {
      node.disabled = true
    }
    if (node.children && node.children.length > 0) {
      markDisabledNodes(node.children)
    }
  })
}

const openPermDialog = async (row) => {
  try {
    if (row.roleCode === 'ROLE_ADMIN') {
      ElMessage.warning('管理员角色拥有所有权限，无需分配')
      return
    }
    currentRoleId.value = row.id
    const treeRes = await permissionAPI.tree()
    const treeData = treeRes.data || []
    markDisabledNodes(treeData)
    permTree.value = treeData
    const permRes = await roleAPI.getPermissions(row.id)
    permDialogVisible.value = true
    setTimeout(() => {
      permTreeRef.value.setCheckedKeys(permRes.data)
      hideDisabledCheckboxes()
    }, 150)
  } catch (e) {
    console.error('获取权限数据失败:', e)
  }
}

// JS辅助：隐藏纯分组权限节点的checkbox（CSS失效时的兜底方案）
const hideDisabledCheckboxes = () => {
  nextTick(() => {
    setTimeout(() => {
      const dialogEl = document.querySelector('.perm-assign-dialog')
      if (!dialogEl) return
      // 找到所有disabled状态的checkbox并隐藏
      const disabledChecks = dialogEl.querySelectorAll('.el-checkbox.is-disabled')
      disabledChecks.forEach(el => {
        el.style.display = 'none'
      })
      // 同时隐藏其所在的tree-node__content前的展开图标旁的空位（备选）
      const disabledInputs = dialogEl.querySelectorAll('.el-checkbox__input.is-disabled')
      disabledInputs.forEach(el => {
        const checkbox = el.closest('.el-checkbox')
        if (checkbox) checkbox.style.display = 'none'
      })
    }, 100)
  })
}

// 自定义勾选逻辑：
// 勾选父节点 → 全选子节点
// 取消父节点 → 取消所有子节点
// 取消子节点 → 不影响父节点
const handlePermCheck = (data, { checkedNodes }) => {
  if (!data.children || !data.children.length) return
  const tree = permTreeRef.value
  const isChecked = checkedNodes.includes(data)
  data.children.forEach(child => {
    tree.setChecked(child.id, isChecked, false)
  })
}

const handleAssignPerms = async () => {
  try {
    // 获取全选节点 + 半选父节点，确保父级菜单权限也被保存
    const checkedKeys = permTreeRef.value.getCheckedKeys()
    const halfCheckedKeys = permTreeRef.value.getHalfCheckedKeys()
    const allKeys = [...checkedKeys, ...halfCheckedKeys]
    await roleAPI.assignPermissions(currentRoleId.value, allKeys)
    ElMessage.success('权限分配成功'); permDialogVisible.value = false
  } catch (e) {
    console.error('分配权限失败:', e)
  }
}
</script>

<style>
/* 隐藏纯分组权限节点的 checkbox（全局样式，限定在 perm-assign-dialog 内） */
.perm-assign-dialog .el-checkbox.is-disabled {
  display: none !important;
}
.perm-assign-dialog .el-checkbox__input.is-disabled {
  display: none !important;
}
.perm-assign-dialog .el-tree-node__content .el-checkbox.is-disabled {
  display: none !important;
}
</style>
