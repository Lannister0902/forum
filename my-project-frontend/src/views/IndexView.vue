<script setup>
import {apiForumTypes} from '@/net/api/forum'
import router from "@/router";
import {computed, inject, ref} from "vue";
import {useRoute} from "vue-router";
import ColorDot from "@/components/ColorDot.vue";
import {
  Bell, Check, Location, Lock, Operation, Search, Tickets, UserFilled
} from "@element-plus/icons-vue";
import LightCard from "@/components/LightCard.vue";
import AiChatWindow from "@/components/AiChatWindow.vue";
import UserInfo from "@/components/UserInfo.vue";
import {apiNotificationDelete, apiNotificationDeleteAll, apiNotificationList} from "@/net/api/user";

const route = useRoute()
const loading = inject('userLoading')
const topicTypes = ref([])
const searchText = ref('')
const notification = ref([])
const loadNotification = () => apiNotificationList(data => notification.value = data)
loadNotification()
const selectedType = computed({
  get: () => route.params.id || '0',
  set: (val) => {
    if (val === '0') {
      router.push('/index')
    } else {
      router.push(`/index/type/${val}`)
    }
  }
})

const userMenu = computed(() => [
  {
    title: '校园互动交流平台', icon: Location, sub: [
      { title: '帖子广场', icon: Tickets, index: '/index' },
      ...topicTypes.value.map(item => ({
        title: item.name,
        color: item.color,
        index: `/index/type/${item.id}`
      }))
    ]
  }, {
    title: '用户设置', icon: Operation, sub: [
      { title: '用户设置', icon: UserFilled, index: '/index/user-setting'  },
      { title: '账户安全', icon: Lock, index: '/index/privacy-setting' }
    ]
  }
])

apiForumTypes(data => {
  topicTypes.value = data
})

function confirmNotification(id, url) {
  apiNotificationDelete(id, () => {
    loadNotification()
    window.open(url)
  })
}

function deleteAllNotification() {
  apiNotificationDeleteAll(loadNotification)
}
</script>

<template>
  <div class="main-content" v-loading="loading" element-loading-text="正在加载，请稍后...">
    <ai-chat-window/>
    <el-container style="height: 100%">
      <el-header class="main-content-header">
        <div style="width: 325px; height: 32px">
          <el-image class="logo" src="/bbs-logo.png"/>
        </div>
        <div style="flex: 1; padding: 0 20px;text-align: center">
          <el-input v-model="searchText" style="width: 100%; max-width: 500px" placeholder="请输入文本...">
            <template #prefix>
              <el-icon><Search/></el-icon>
            </template>
            <template #append>
              <el-select class="search-input-type" v-model="selectedType" style="width: 100px">
                <el-option value="0" label="帖子广场"/>
                <el-option v-for="item in topicTypes" :value="String(item.id)" :label="item.name"/>
              </el-select>
            </template>
          </el-input>
        </div>
        <user-info>
          <el-popover placement="bottom" :width="325" trigger="click">
            <template #reference>
              <el-badge is-dot :hidden="!notification.length">
                <div class="notification">
                  <el-icon><Bell/></el-icon>
                  <div style="font-size: 9px">消息</div>
                </div>
              </el-badge>
            </template>
            <el-empty image-size="79" description="暂时没有新消息" v-if="!notification.length"/>
            <el-scrollbar max-height="325" v-else>
              <light-card v-for="item in notification" class="notification-item"
                          @click="confirmNotification(item.id, item.url)">
                <div>
                  <el-tag size="small" :type="item.type">消息</el-tag>&nbsp;
                  <span style="font-weight: bold">{{item.title}}</span>
                </div>
                <el-divider style="margin: 7px 0 3px 0"/>
                <div style="font-size: 12px; color: gray">
                  {{item.content}}
                </div>
              </light-card>
              <div style="margin-top: 9px">
              </div>
            </el-scrollbar>
            <el-button size="small" type="info" :icon="Check" @click="deleteAllNotification"
                       style="width: 100%" plain>清空所有未读消息</el-button>
          </el-popover>
        </user-info>
      </el-header>
      <el-container>
        <el-aside width="200px">
          <el-scrollbar style="height: calc(100vh - 55px)">
            <el-menu
                router
                :default-active="$route.path"
                :default-openeds="['1','2']"
                style="min-height: calc(100vh - 55px)"
            >
              <el-sub-menu v-for="(menu, index) in userMenu"
                           :index="(index + 1).toString()">
                <template #title>
                  <el-icon><component :is="menu.icon"/></el-icon>
                  <span><b>{{ menu.title }}</b></span>
                </template>
                <el-menu-item v-for="subMenu in menu.sub" :index="subMenu.index">
                  <template #title>
                    <el-icon v-if="subMenu.icon"><component :is="subMenu.icon"/></el-icon>
                    <color-dot v-if="subMenu.color" :color="subMenu.color" style="margin-right: 11px; margin-left: 6px"/>
                    {{ subMenu.title }}
                  </template>
                </el-menu-item>
              </el-sub-menu>
            </el-menu>
          </el-scrollbar>
        </el-aside>
        <el-main class="main-content-page">
          <el-scrollbar style="height: calc(100vh - 55px)">
            <router-view v-slot="{ Component }">
              <transition name="el-fade-in-linear" mode="out-in">
                <component :is="Component" style="height: 100%"/>
              </transition>
            </router-view>
          </el-scrollbar>
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<style lang="less" scoped>
.notification-item {
  transition: .3s;
  &:hover {
    opacity: 0.799;
  }
}

.notification {
  font-size: 19px;
  line-height: 14px;
  text-align: center;
  transition: color .3s;
  &:hover {
    color: gray;
    cursor: pointer;
  }
}

.main-content-page {
  padding: 0;
  background-color: ghostwhite;
}

.dark .main-content-page {
  background-color: #030902;
}

.main-content {
  height: 100vh;
  width: 100vw;
}

.main-content-header {
  border-bottom: solid 1px var(--el-border-color);
  height: 55px;
  display: flex;
  align-items: center;
  box-sizing: border-box;

  .logo {
    height: 32px;
  }

  .user-info {
    display: flex;
    justify-content: flex-end;
    align-items: center;

    .el-avatar:hover {
      cursor: pointer;
    }

    .profile {
      text-align: right;
      margin-right: 20px;

      :first-child {
        font-size: 18px;
        font-weight: bold;
        line-height: 20px;
      }

      :last-child {
        font-size: 10px;
        color: gray;
      }
    }
  }
}
</style>
