<script setup>

import {EditPen, Unlock, User} from "@element-plus/icons-vue";
import {apiUserDetailTotal, apiUserList, apiUserModifyPassword, apiUserSave} from "@/net/api/user";
import {reactive, ref, watchEffect} from "vue";
import {useStore} from "@/store";
import UserEditor from "@/components/UserEditor.vue";
import {ElMessage, ElMessageBox} from "element-plus";
const store = useStore();
const userTable = reactive({
  page: 1,
  size: 10,
  total: 0,
  data: []
})
const editorRef = ref();

function changePassword( id, username ) {
  ElMessageBox.prompt(`请确认将要对用户 ${username} 修改密码`, '修改密码', {
    inputPattern: /^.{6,20}$/,
    inputErrorMessage: '密码长度必须在6-20字符之间',
    callback: ({ action, value }) => {
      if (action === 'confirm') {
        apiUserModifyPassword({id, newPassword: value}, () =>
          ElMessage.success('成功修改密码')
        )
      }
    }
  })
}
watchEffect(() => apiUserList(userTable.page, userTable.size, data => {
  userTable.total = data.total;
  userTable.data = data.list
}))
</script>

<template>
  <div class="user-admin">
    <div class="title">
      <el-icon><User/></el-icon>
      校园互动交流平台用户列表
    </div>
    <div class="desc">
      此处管理用户的账号信息
    </div>
    <el-table :data="userTable.data" height="325">
      <el-table-column prop="id" label="ID" width="79"/>
      <el-table-column label="用户名" width="169">
        <template #default="{ row }">
          <div class="table-username">
            <el-avatar :size="32" :src="store.avatarUserUrl(row.avatar)"/>
            <div>{{ row.username }}</div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="角色" width="80" align="center">
        <template #default="{ row }">
          <el-tag type="danger" v-if="row.role === 'admin'">管理员</el-tag>
          <el-tag v-else>用户</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="email" label="电子邮箱" width="325" show-overflow-tooltip/>
      <el-table-column label="注册时间" width="325" show-overflow-tooltip>
        <template #default="{ row }">
          {{ new Date(row.registerTime).toLocaleString() }}
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" fixed="right" width="220">
        <template #default="{ row }">
          <el-button type="warning" size="small" :icon="Unlock"
                     @click="changePassword(row.id, row.username)"
                     :disabled="row.role === 'admin'">修改密码</el-button>
          <el-button type="primary" size="small" :icon="EditPen"
                     @click="editorRef.openUserEditor(row)"
                     :disabled="row.role === 'admin'">编辑信息</el-button>
        </template>
      </el-table-column>
    </el-table>
    <div class="pagination">
      <el-pagination :total="userTable.total"
                     v-model:current-page="userTable.page"
                     v-model:page-size="userTable.size"
                     layout="total, sizes, prev, pager, next, jumper"/>
    </div>
    <user-editor :user-table="userTable" ref="editorRef"/>
  </div>
</template>

<style lang="less" scoped>
.user-admin {
  .title {
    font-weight: bold;
  }
  .desc {
    color: darkgray;
    font-size: 14px;
    margin-bottom: 20px;
  }
  .table-username {
    height: 32px;
    display: flex;
    align-items: center;
    gap: 16px;
  }
  .pagination {
    margin-top: 20px;
    display: flex;
  }

  :deep(.el-drawer__header) {
    margin-bottom: 0;
  }
}
</style>