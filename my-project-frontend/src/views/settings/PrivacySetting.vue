<script setup>

import Card from "@/components/Card.vue";
import {Lock, View, Setting, Select} from "@element-plus/icons-vue";
import {onMounted, reactive, ref} from "vue";
import {ElMessage} from "element-plus";
import {apiUserChangePassword, apiUserPrivacy, apiUserPrivacySave} from "@/net/api/user";

const form = reactive({
  password: '',
  new_password: '',
  new_password_repeat: ''
})
const validatePassword = (_, value, callback) => {
  if (value === '') {
    callback(new Error('请再次输入密码'))
  } else if (value !== form.new_password) {
    callback(new Error("两次输入的密码不一致"))
  } else {
    callback()
  }
}
const rules = {
  password: [
    { required: true, message: '请输入原密码', trigger: 'blur' },
  ],
  new_password: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码的长度必须在6-20个字符之间', trigger: ['blur', 'change'] },
  ],
  new_password_repeat: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: validatePassword, trigger: ['blur', 'change'] },
  ]
}

const formRef = ref()
const valid = ref(false)
const onValidate = (prop, isValid) => valid.value = isValid

function resetPassword(){
  formRef.value.validate(valid => {
    if(valid){
      apiUserChangePassword(form, () => {
        ElMessage.success('成功修改密码')
        formRef.value.resetFields();
      })
    }
  })
}

const saving = ref(true)
const privacy = reactive({
  phone: false,
  wx: false,
  qq: false,
  email: false,
  gender: false
})

function savePrivacy(type, status) {
  apiUserPrivacySave({ type, status }, saving)
}

onMounted(() => {
  apiUserPrivacy(data => {
    Object.assign(privacy, data)
    saving.value = false;
  })
})
</script>

<template>
  <div style="margin: auto; max-width: 799px">
    <div style="margin-top: 30px">
      <card :icon="View" title="隐私设置" desc="是否展示个人信息" v-loading="saving">
        <div class="checkbox-list">
          <el-checkbox @change="savePrivacy('phone', privacy.phone)" v-model="privacy.phone">公开展示电话号码</el-checkbox>
          <el-checkbox @change="savePrivacy('email', privacy.email)" v-model="privacy.email">公开展示电子邮箱</el-checkbox>
          <el-checkbox @change="savePrivacy('wx', privacy.wx)" v-model="privacy.wx">公开展示微信</el-checkbox>
          <el-checkbox @change="savePrivacy('qq', privacy.qq)" v-model="privacy.qq">公开展示QQ</el-checkbox>
          <el-checkbox @change="savePrivacy('gender', privacy.gender)" v-model="privacy.gender">公开展示性别</el-checkbox>
        </div>
      </card>
      <card style="margin: 30px 0" :icon="Setting" title="修改密码" desc="请牢记新密码">
        <el-form :rules="rules" :model="form" ref="formRef" @validate="onValidate" label-width="95px" style="margin: 20px">
          <el-form-item label="当前密码" prop="password">
            <el-input type="password" :prefix-icon="Lock" v-model="form.password"
                      placeholder="当前密码" maxlength="20"/>
          </el-form-item>
          <el-form-item label="新密码" prop="new_password">
            <el-input type="password" :prefix-icon="Lock" v-model="form.new_password"
                      placeholder="新密码" maxlength="20"/>
          </el-form-item>
          <el-form-item label="确认新密码" prop="new_password_repeat">
            <el-input type="password" :prefix-icon="Lock" v-model="form.new_password_repeat"
                      placeholder="确认新密码" maxlength="20"/>
          </el-form-item>
          <div style="text-align: center">
            <el-button @click="resetPassword" :icon="Select" type="success">立即修改密码</el-button>
          </div>
        </el-form>
      </card>
    </div>
  </div>
</template>

<style scoped>
.checkbox-list {
  margin: 15px 0 0 15px;
  display: flex;
  flex-direction: column;
}
</style>