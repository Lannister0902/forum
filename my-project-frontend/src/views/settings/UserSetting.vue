<script setup>

import Card from "@/components/Card.vue";
import {Eleme, Select, User} from "@element-plus/icons-vue";
import {useStore} from "@/store";
import {computed, onMounted, reactive, ref} from "vue";
import {ElMessage} from "element-plus";
import {accessHeader} from "@/net";
import axios from "axios";
import {apiAuthAskCode, apiUserDetail, apiUserDetailSave, apiUserModifyEmail} from "@/net/api/user";

const store = useStore()
const registerTime = computed(() => new Date(store.user.registerTime).toLocaleString())

const desc = ref()
const baseFormRef = ref()
const emailFormRef = ref()

const baseForm = reactive({
  username: '',
  gender: '' ,
  phone: '',
  qq: '',
  wx: '',
  desc: ''
})

const emailForm = reactive({
  email: '',
  code: ''
})

const validateUsername = (_, value, callback) => {
  if (value === '') {
    callback(new Error('请输入用户名'))
  } else if(!/^[a-zA-Z0-9\u4e00-\u9fa5]+$/.test(value)){
    callback(new Error('用户名不能包含特殊字符，只能是中文/英文'))
  } else {
    callback()
  }
}

const rules = {
  username: [
    { validator: validateUsername, trigger: ['blur', 'change'] },
    { min: 2, max: 8, message: '用户名的长度必须在2-8个字符之间', trigger: ['blur', 'change'] },
  ],
  email: [
    { required: true, message: '请输入邮件地址', trigger: 'blur' },
    {type: 'email', message: '请输入合法的电子邮件地址', trigger: ['blur', 'change']}
  ]
}

const loading = reactive({
  form: true,
  base: false
})

function saveDetails() {
  baseFormRef.value.validate(isValid => {
    if(isValid) {
      loading.base = true
      apiUserDetailSave(baseForm, () => {
        ElMessage.success('信息保存成功')
        store.user.username = baseForm.username
        desc.value = baseForm.desc
        loading.base = false
      }, message => {
        ElMessage.warning(message)
        loading.base = false
      })
    }
  })
}

const coldTime = ref(0)
const isEmailValid = ref(true)
const onValidate = (prop, isValid) => {
  if(prop === 'email')
    isEmailValid.value = isValid
}
function sendEmailCode() {
  emailFormRef.value.validate(isValid => {
    if(isValid) {
      apiAuthAskCode(emailForm.email, coldTime, 'modify')
    }
  })
}

function modifyEmail(){
  emailFormRef.value.validate(isValid => {
    if(isValid) {
      apiUserModifyEmail(emailForm, () => {
        ElMessage.success('成功修改邮箱')
        store.user.email = emailForm.email
        emailForm.code = ''
      })
    }
  })
}

function beforeAvatarUpload(rawFile) {
  if (rawFile.type !== 'image/jpeg' && rawFile.type !== 'image/png') {
    ElMessage.error('头像只支持JPG/PNG格式')
    return false
  } else if (rawFile.size > 1024 * 1024) {
    ElMessage.error('头像图片大小不能超过1MB')
    return false
  }
  return true
}

function uploadSuccess(response) {
  ElMessage.success('上传成功')
  store.user.avatar = response.data
}

onMounted(() => {
  apiUserDetail(data => {
    baseForm.username = store.user.username
    baseForm.desc = desc.value = data.desc
    Object.assign(baseForm, data)
    emailForm.email = store.user.email
    loading.form = false
  })
})
</script>

<template>
  <div style="display: flex; max-width: 947px; margin: auto">
    <div class="settings-left">
      <div style="position: sticky; top: 20px">
        <card>
          <div style="text-align: center; padding: 6px 16px 0 16px">
            <div>
              <el-avatar :size="95"
                         :src="store.avatarUrl"/>
              <div style="margin: 6px 0">
                <el-upload
                    :action="axios.defaults.baseURL + '/api/image/avatar'"
                    :show-file-list="false"
                    :before-upload="beforeAvatarUpload"
                    :on-success="uploadSuccess"
                    :headers="accessHeader()">
                  <el-button size="small" round>修改头像</el-button>
                </el-upload>
              </div>
              <div style="font-weight: bold">你好，{{store.user.username}}</div>
            </div>
            <el-divider style="margin: 10px 0"/>
            <div style="font-size: 15px; color: gray; padding: 10px">
              {{ desc || '该用户很懒，没有填写个人简介' }}
            </div>
          </div>
        </card>
        <card style="margin-top: 10px; font-size:16px">
          <div>注册时间：{{registerTime}}</div>
          <div style="color: gray">欢迎加入论坛！</div>
        </card>
      </div>
    </div>
    <div class="settings-right">
      <card :icon="User" title="账户信息" desc="编辑个人信息，可在隐私设置中选择是否展示" v-loading="loading.form">
        <el-form :model="baseForm" :rules="rules" ref="baseFormRef" label-position="top" style="margin: 0 6px 6px 6px">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="baseForm.username" maxlength="10"/>
          </el-form-item>
          <el-form-item label="性别">
            <el-radio-group v-model="baseForm.gender">
              <el-radio :label="0">男</el-radio>
              <el-radio :label="1">女</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="电话号码" prop="phone">
            <el-input v-model="baseForm.phone" maxlength="11"/>
          </el-form-item>
          <el-form-item label="QQ" prop="qq">
            <el-input v-model="baseForm.qq" maxlength="10"/>
          </el-form-item>
          <el-form-item label="微信" prop="wx">
            <el-input v-model="baseForm.wx" maxlength="20"/>
          </el-form-item>
          <el-form-item label="简介" prop="desc">
            <el-input v-model="baseForm.desc" type="textarea" :rows="5" maxlength="200"/>
          </el-form-item>
          <div>
            <el-button :icon="Select" @click="saveDetails" :loading="loading.base" type="success">保存</el-button>
          </div>
        </el-form>
      </card>
      <card style="margin-top: 10px" :icon="Eleme" title="邮箱设置" desc="修改绑定的电子邮箱">
        <el-form :rules="rules" @validate="onValidate" :model="emailForm" ref="emailFormRef"
                 label-position="top" style="margin: 0 6px 6px 6px">
          <el-form-item label="电子邮箱" prop="email">
            <el-input  v-model="emailForm.email"/>
          </el-form-item>
          <el-form-item prop="code">
            <el-row style="width: 100%" :gutter="10">
              <el-col :span="18">
                <el-input placeholder="获取并输入验证码" v-model="emailForm.code"/>
              </el-col>
              <el-col :span="6">
                <el-button type="success" style="width: 100%" :disabled="!isEmailValid || coldTime > 0"
                           @click="sendEmailCode" plain>{{ coldTime > 0 ? `请等待 ${coldTime} 秒` : "获取验证码" }}</el-button>
              </el-col>
            </el-row>
          </el-form-item>
          <div>
            <el-button :icon="Select" type="success" @click="modifyEmail">保存</el-button>
          </div>
        </el-form>
      </card>
    </div>
  </div>
</template>

<style scoped>
.settings-left {
  width: 300px;
  margin: 20px 0 20px 30px;
}

.settings-right {
  flex: 1;
  margin: 20px;
}

</style>