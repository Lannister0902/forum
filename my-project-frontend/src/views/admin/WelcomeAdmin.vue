<script setup>

import {User, Tickets} from "@element-plus/icons-vue";
import {useRouter} from "vue-router";

const router = useRouter()
</script>

<template>
  <div class="welcome">
    <div class="welcome-title">欢迎进入后台管理系统</div>
    <div class="welcome-desc">目前暂只支持用户管理与帖子管理，请选择要管理的模块</div>
    <div class="welcome-cards">
      <div class="card" @click="router.push('/admin/user')">
        <el-icon :size="40" color="#409eff"><User/></el-icon>
        <div class="card-title">用户管理</div>
        <div class="card-desc">管理用户账号、编辑信息、重置密码</div>
      </div>
      <div class="card" @click="router.push('/admin/forum')">
        <el-icon :size="40" color="#67c23a"><Tickets/></el-icon>
        <div class="card-title">帖子管理</div>
        <div class="card-desc">管理论坛帖子、置顶、删除</div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.welcome {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding-top: 80px;
}
.welcome-title {
  font-size: 22px;
  font-weight: bold;
}
.welcome-desc {
  color: gray;
  font-size: 14px;
  margin-top: 8px;
  margin-bottom: 40px;
}
.welcome-cards {
  display: flex;
  gap: 32px;
}
.card {
  width: 220px;
  padding: 32px 24px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
  cursor: pointer;
  transition: box-shadow 0.3s, border-color 0.3s;
}
.card:hover {
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.12);
  border-color: #409eff;
}
.card-title {
  font-size: 16px;
  font-weight: bold;
  margin-top: 16px;
}
.card-desc {
  color: gray;
  font-size: 13px;
  margin-top: 8px;
  text-align: center;
}
</style>