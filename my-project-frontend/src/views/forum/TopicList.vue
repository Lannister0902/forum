<script setup>

import Card from "@/components/Card.vue";
import LightCard from "@/components/LightCard.vue";
import {
  Clock,
  Compass,
  DataBoard,
  Document,
  Edit,
  EditPen,
  Link,
  Microphone,
  Picture,
  Pointer, Star, StarFilled
} from "@element-plus/icons-vue";
import {computed, onMounted, reactive, ref, watch} from "vue";
import TopicEditor from "@/components/TopicEditor.vue";
import {useStore} from "@/store";
import {useRoute} from "vue-router";
import axios from "axios";
import router from "@/router";
import TopicTag from "@/components/TopicTag.vue";
import TopicCollectList from "@/components/TopicCollectList.vue";
import {apiForumTopicList, apiForumTopTopics} from "@/net/api/forum";

const store = useStore()
const route = useRoute()
const editor = ref(false)
const topics = reactive({
  list: [],
  type: computed(() => route.params.id || '0'),
  page: 0,
  end: false,
  top: []
})
const collects = ref(false)
const today = computed(() => {
  const date = new Date;
  return `${date.getFullYear()} 年 ${date.getMonth() + 1} 月 ${date.getDate()} 日`
})

function updateList() {
  if(topics.end) return
  apiForumTopicList(topics.page, topics.type, data => {
    if(data) {
      data.forEach(d => topics.list.push(d))
      // 追加数据到列表
      topics.page++
    }
    if(!data || data.length < 10)
      topics.end = true
  })
}

function onTopicCreate() {
  editor.value = false
  resetList()
}

function resetList() {
  topics.page = 0
  topics.end = false
  topics.list = []
  updateList()
}

watch(() => topics.type, () => resetList(), { immediate: true })

onMounted(() => {
  apiForumTopTopics(data => topics.top = data)
})
</script>

<template>
  <div style="display: flex; margin: 30px auto; gap: 30px; max-width: 947px; padding: 0 20px">
    <div style="flex: 1">
      <light-card style="margin-top: 9px; display: flex; flex-direction: column; gap: 9px">
        <div v-for="item in topics.top" class="top-topic"
             @click="router.push(`/index/topic-detail/${item.id}`)">
          <el-tag type="info" size="small">置顶</el-tag>
          <div>{{item.title}}</div>
          <div>{{new Date(item.time).toLocaleString()}}</div>
        </div>
      </light-card>
      <transition name="el-fade-in" model="out-in">
        <div v-if="topics.list.length">
          <!-- 使用 Element Plus 的 `v-infinite-scroll` 指令实现无限滚动，用户滚到底部时自动请求下一页数据，新数据直接追加到列表底部 -->
          <!-- 配合Forum.vue的 `<keep-alive>` 缓存组件，从帖子详情页返回时保留已加载的数据和滚动位置 -->
          <div style="margin-top: 9px; display: flex; flex-direction: column; gap: 9px"
               v-infinite-scroll="updateList">
            <light-card v-for="item in topics.list" v-if="store.forum.types.length" class="topic-card"
                        @click="router.push('/index/topic-detail/' + item.id)">
              <div style="display: flex">
                <div v-if="item.type !== 4">
                  <el-avatar :size="32" :src="store.avatarUserUrl(item.avatar)"/>
                </div>
                <div :style="{ marginLeft: item.type !== 4 ? '9px' : '0', transform: 'translateY(-2px)' }">
                  <div style="font-size: 14px; font-weight: bold">{{item.type === 4 ? '匿名用户' : item.username}}</div>
                  <div style="font-size: 12px; color: gray">
                    <el-icon><Clock/></el-icon>
                    <div style="margin-left: 3px; display: inline-block; transform: translateY(-2px)">
                      {{new Date(item.time).toLocaleString()}}
                    </div>
                  </div>
                </div>
              </div>
              <div style="margin-top: 6px">
                <topic-tag :type="item.type"/>
                <span style="font-weight: bold; margin-left: 6px">{{item.title}}</span>
              </div>
              <div class="topic-content">{{item.text}}</div>
              <div style="display: grid; grid-template-columns: repeat(3, 1fr); grid-gap:  9px">
                <el-image class="topic-image" v-for="img in item.images.slice(0, 3)" :src="img" fit="cover"></el-image>
              </div>
              <div style="display: flex; gap: 19px; font-size: 12px; margin-top: 9px; opacity: 0.799">
                <div>
                  <el-icon style="vertical-align: middle"><Pointer/></el-icon> {{item.like}} 点赞
                </div>
                <div>
                  <el-icon style="vertical-align: middle"><Star/></el-icon> {{item.collect}} 收藏
                </div>
              </div>
            </light-card>
          </div>
        </div>
      </transition>
    </div>
    <div style="width: 190px">
      <div style="position: sticky; top: 30px">
        <light-card>
          <div class="create-topic" @click="editor = true">
            <el-icon><EditPen/></el-icon> 发布帖子...
          </div>
          <div style="margin-top: 9px; display: flex; gap: 12px; font-size: 19px; color: gray">
            <el-icon><Edit/></el-icon>
            <el-icon><Document/></el-icon>
            <el-icon><Compass/></el-icon>
            <el-icon><Picture/></el-icon>
            <el-icon><Microphone/></el-icon>
          </div>
        </light-card>
        <div style="margin-top: 9px">
          <light-card>
            <div class="collect-list-button" @click="collects = true">
              <span><el-icon><StarFilled/></el-icon>查看收藏列表</span>
            </div>
          </light-card>
        </div>
        <light-card style="margin-top: 9px">
          <div style="font-weight: bold">
            <el-icon><DataBoard/></el-icon>
            论坛告示
          </div>
          <el-divider style="margin: 9px 0"/>
          <div style="font-size: 14px; margin: 10px; color: gray">
            “五一”劳动节假期将至，根据学校安排，2026年5月1日至5月5日放假调休，共5天。
            希望全体同学合理规划假期生活，度过一个平安健康、愉快祥和的“五一”劳动节假期！
          </div>
        </light-card>
        <light-card style="margin-top: 9px">
          <div class="info-text">
            <div>当前日期</div>
            <div>{{today}}</div>
          </div>
        </light-card>
        <div style="font-size: 14px; margin-top: 9px; color: gray">
          <el-icon><Link/></el-icon>
          友情链接
          <el-divider style="margin: 9px 0"/>
        </div>
      </div>
    </div>
    <topic-editor :show="editor" @success="onTopicCreate" @close="editor = false"/>
    <topic-collect-list :show="collects" @close="collects = false"/>
  </div>
</template>

<style lang="less" scoped>
.collect-list-button {
  font-size: 14px;
  display: flex;
  justify-content: space-between;
  transition: .3s;

  &:hover {
    cursor: pointer;
    opacity: 0.799;
  }
}
.top-topic {
  display: flex;

  div:first-of-type {
    font-size: 14px;
    margin-left: 9px;
    font-weight: bold;
    opacity: 0.799;
    transition: color .3s;

    &:hover {
      color: gray;
    }
  }
  div:nth-of-type(2) {
    flex: 1;
    color: gray;
    font-size: 12px;
    text-align: right;
  }
  &:hover {
    cursor: pointer;
  }
}

.topic-card {
  padding: 19px;
  transition: scale .3s;

  &:hover {
    scale: 0.947;
    cursor: pointer;
  }

  .topic-content {
    font-size: 14px;
    color: gray;
    margin: 6px 0;
    display: -webkit-box;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 5;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .topic-image {
    width: 100%;
    height: 100%;
    max-height: 95px;
    border-radius: 6px;
  }
}

.info-text {
  display:flex;
  justify-content: space-between;
  color: gray;
  font-size: 14px
}

.create-topic {
  background-color: #cccccc;
  color: gray;
  border-radius: 6px;
  height: 32px;
  font-size: 14px;
  line-height: 32px;
  padding: 0 9px;

  &:hover {
    cursor: pointer;
  }
}

.dark .create-topic {
  background-color: #232323;
}
</style>