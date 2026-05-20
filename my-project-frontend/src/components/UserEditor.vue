<script setup>

import {EditPen} from "@element-plus/icons-vue";
import {ElMessage} from "element-plus";
import {apiUserDetailTotal, apiUserList, apiUserSave} from "@/net/api/user";
import {reactive} from "vue";

const props = defineProps({
  userTable: Object
})
const editor = reactive({
  id: 0,
  display: false,
  temp: {},
  loading: false,
})

defineExpose({ openUserEditor })

function saveUserDetail() {
  editor.display = false
  apiUserSave(editor.temp, () => {
    const user = props.userTable.data.find(user => user.id === editor.id)
    Object.assign(user, editor.temp)
    ElMessage.success('成功保存')
  })
}
function openUserEditor(user) {
  editor.id = user.id
  editor.display = true
  editor.loading = true
  apiUserDetailTotal(editor.id, data => {
    editor.temp = { ...data, ...user }
    editor.loading = false
  })
}
</script>

<template>
  <el-drawer v-model="editor.display">
    <template #header>
      <div>
        <div style="font-weight: bold">
          <el-icon><EditPen/></el-icon> 编辑用户信息
        </div>
        <div style="font-size: 14px">点击保存</div>
      </div>
    </template>
    <div v-loading="editor.loading" element-loading-text="正在加载，请稍后..." style="height: 100%">
      <el-form label-position="top" v-if="!editor.loading">
        <el-form-item label="用户名">
          <el-input v-model="editor.temp.username"/>
        </el-form-item>
        <el-form-item label="电子邮箱">
          <el-input v-model="editor.temp.email"/>
        </el-form-item>
        <div style="margin-top: 9px; color: gray; font-size: 13px">
          注册时间：{{ new Date(editor.temp.registerTime).toLocaleString() }}
        </div>
        <el-divider/>
        <el-form-item label="性别">
          <el-radio-group v-model="editor.temp.detail.gender">
            <el-radio :label="0">男</el-radio>
            <el-radio :label="1">女</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="电话号码">
          <el-input v-model="editor.temp.detail.phone"/>
        </el-form-item>
        <el-form-item label="QQ">
          <el-input v-model="editor.temp.detail.qq"/>
        </el-form-item>
        <el-form-item label="微信">
          <el-input v-model="editor.temp.detail.wx"/>
        </el-form-item>
        <el-form-item label="个人简介">
          <el-input type="textarea" :rows="5" v-model="editor.temp.detail.desc"/>
        </el-form-item>
        <el-divider/>
        <div style="flex: 1">
          <div>隐私设置</div>
          <div>
            <el-checkbox v-model="editor.temp.privacy.phone">
              公开展示电话号码
            </el-checkbox>
          </div>
          <div>
            <el-checkbox v-model="editor.temp.privacy.email">
              公开展示电子邮箱
            </el-checkbox>
          </div>
          <div>
            <el-checkbox v-model="editor.temp.privacy.qq">
              公开展示QQ
            </el-checkbox>
          </div>
          <div>
            <el-checkbox v-model="editor.temp.privacy.wx">
              公开展示微信
            </el-checkbox>
          </div>
          <div>
            <el-checkbox v-model="editor.temp.privacy.gender">
              公开展示性别
            </el-checkbox>
          </div>
        </div>
      </el-form>
    </div>

    <template #footer>
      <div style="text-align: center">
        <el-button type="success" @click="saveUserDetail">保存</el-button>
        <el-button type="info" @click="editor.display = false">取消</el-button>
      </div>
    </template>
  </el-drawer>
</template>

<style scoped>

</style>