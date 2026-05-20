<script setup>

import {useRoute} from "vue-router";
import {reactive, ref} from "vue";
import {
  ArrowLeft,
  ChatLineSquare,
  ChatRound,
  Delete,
  EditPen,
  Female,
  Male,
  Pointer,
  Star
} from "@element-plus/icons-vue";
import { QuillDeltaToHtmlConverter } from 'quill-delta-to-html';
import Card from "@/components/Card.vue";
import router from "@/router";
import TopicTag from "@/components/TopicTag.vue";
import InteractButton from "@/components/InteractButton.vue";
import {ElMessage} from "element-plus";
import {useStore} from "@/store";
import TopicEditor from "@/components/TopicEditor.vue";
import TopicCommentEditor from "@/components/TopicCommentEditor.vue";
import {
  apiForumComments,
  apiForumCommentsDelete,
  apiForumInteract,
  apiForumTopic,
  apiForumUpdateTopic
} from "@/net/api/forum";

const route = useRoute()
const store = useStore()
const tid = route.params.tid
const topic = reactive({
  data: null,
  like: false,
  collect: false,
  comments: null,
  page: 1
})
const edit = ref(false)
const comment = reactive( {
  show: false,
  text: '',
  quote: null
})
const init = () => apiForumTopic(tid, data => {
  topic.data = data
  topic.like = data.interact.like
  topic.collect = data.interact.collect
  loadComments(1)
})
init()

function convertToHtml(content) {
  const ops = JSON.parse(content).ops
  const converter = new QuillDeltaToHtmlConverter(ops, { inlineStyles: true });
  return converter.convert();
}

function interact(type, message) {
  apiForumInteract(tid, type, topic, message)
}

function updateTopic(editor) {
  apiForumUpdateTopic({
    id: tid,
    type: editor.type.id,
    title: editor.title,
    content: editor.text
  }, () => {
    ElMessage.success('成功更新帖子')
    edit.value = false
    init()
  })
}

function loadComments(page) {
  topic.comments = null
  topic.page = page
  apiForumComments(tid, page - 1, data => topic.comments = data)
}

function onCommentAdd() {
  comment.show = false
  loadComments(Math.floor(++topic.data.comments / 10) + 1)
}

function deleteComment(id) {
  apiForumCommentsDelete(id, () => {
    ElMessage.success('成功删评')
    loadComments(topic.page)
  })
}
</script>

<template>
  <div class="topic-page" v-if="topic.data">
    <div class="topic-main" style="position: sticky; top: 0; z-index: 9">
      <card style="display: flex; width: 100%">
        <el-button :icon="ArrowLeft" type="info" size="small"
                    plain round @click="router.push('/index')">返回</el-button>
        <div style="text-align: center; flex: 1">
          <topic-tag :type="topic.data.type"/>
          <span style="font-weight: bold; margin-left: 6px">{{topic.data.title}}</span>
        </div>
      </card>
    </div>
    <div class="topic-main">
      <div class="topic-main-left">
        <el-avatar :src="topic.data.type === 4 ? undefined : store.avatarUserUrl(topic.data.user.avatar)" :size="80"/>
        <div>
          <div style="font-size: 19px; font-weight: bold">
            {{topic.data.type === 4 ? '匿名用户1' : topic.data.user.username}}
            <template v-if="topic.data.type !== 4">
              <span style="color: hotpink" v-if="topic.data.user.gender === 1">
                <el-icon><Female/></el-icon>
              </span>
              <span style="color: dodgerblue" v-if="topic.data.user.gender === 0">
                <el-icon><Male/></el-icon>
              </span>
            </template>
          </div>
          <div class="desc" v-if="topic.data.type !== 4">{{topic.data.user.email}}</div>
        </div>
        <template v-if="topic.data.type !== 4">
          <el-divider style="margin: 9px 0"/>
          <div style="text-align: left; margin:0 6px">
            <div class="desc">微信：{{topic.data.user.wx || '已隐藏或未填写'}}</div>
            <div class="desc">QQ：{{topic.data.user.qq || '已隐藏或未填写'}}</div>
            <div class="desc">电话：{{topic.data.user.phone || '已隐藏或未填写'}}</div>
          </div>
          <el-divider style="margin: 9px 0"/>
          <div class="desc margin:0 6px">简介：{{topic.data.user.desc || '已隐藏或未填写'}}</div>
        </template>
      </div>
      <div class="topic-main-right">
        <div class="topic-content" v-html="convertToHtml(topic.data.content)"></div>
        <el-divider/>
        <div style="font-size: 12px; color: gray; text-align: right">
          <div>发帖时间：{{new Date(topic.data.time).toLocaleString()}}</div>
        </div>
        <div style="text-align: right; margin-top: 32px">
          <interact-button name="编辑" color="dodgerblue" :check="false"
                           @check="edit = true"
                           v-if="store.user.id === topic.data.user.id">
            <el-icon><EditPen/></el-icon>
          </interact-button>
          <interact-button name="点赞" check-name="已点赞" color="pink" :check="topic.like"
                           @check="interact('like', '点赞')"
                           style="margin-left: 19px">
            <el-icon><Pointer/></el-icon>
          </interact-button>
          <interact-button name="收藏" check-name="已收藏" color="orange" :check="topic.collect"
                           @check="interact('collect', '收藏')"
                           style="margin-left: 19px">
            <el-icon><Star/></el-icon>
          </interact-button>
        </div>
      </div>
    </div>
    <transition name="el-fade-in-linear" mode="out-in">
      <div v-if="topic.comments">
        <div class="topic-main" style="margin-top: 9px" v-for="item in topic.comments">
          <div class="topic-main-left">
            <el-avatar :src="topic.data.type === 4 ? undefined : store.avatarUserUrl(item.user.avatar)" :size="80"/>
            <div>
              <div style="font-size: 19px; font-weight: bold">
                {{item.user.username}}
                <template v-if="topic.data.type !== 4">
                  <span style="color: hotpink" v-if="item.user.gender === 1">
                    <el-icon><Female/></el-icon>
                  </span>
                  <span style="color: dodgerblue" v-if="item.user.gender === 0">
                    <el-icon><Male/></el-icon>
                  </span>
                </template>
              </div>
              <div class="desc" v-if="topic.data.type !== 4">{{item.user.email}}</div>
            </div>
            <template v-if="topic.data.type !== 4">
              <el-divider style="margin: 9px 0"/>
              <div style="text-align: left; margin:0 6px">
                <div class="desc">微信：{{item.user.wx || '已隐藏或未填写'}}</div>
                <div class="desc">QQ：{{item.user.qq || '已隐藏或未填写'}}</div>
                <div class="desc">电话：{{item.user.phone || '已隐藏或未填写'}}</div>
              </div>
            </template>
          </div>
          <div class="topic-main-right">
            <div style="font-size: 12px; color: gray">
              <div>评论时间：{{new Date(item.time).toLocaleString()}}</div>
            </div>
            <div v-if="item.quote" class="comment-quote">
              回复：{{item.quote}}
            </div>
            <div class="topic-content" v-html="convertToHtml(item.content)"></div>
            <div style="text-align: right">
              <el-link :icon="ChatRound" @click="comment.show = true; comment.quote = item"
                        type="info">&nbsp;回复评论</el-link>
              <el-link :icon="Delete" type="danger" v-if="item.user.id === store.user.id"
                        style="margin-left: 19px" @click="deleteComment(item.id)">&nbsp;删除评论</el-link>
            </div>
          </div>
        </div>
        <div style="width: fit-content; margin: 19px auto">
          <el-pagination background layout="prev, pager, next"
                         v-model:current-page="topic.page" @current-change="loadComments"
                         :total="topic.data.comments" :page-size="10" hide-on-single-page/>
        </div>
      </div>
    </transition>
    <topic-editor :show="edit" @close="edit = false" v-if="topic.data && store.forum.types"
                  :default-type="topic.data.type" :default-text="topic.data.content"
                  :default-title="topic.data.title" submit-button="更新帖子内容" :submit="updateTopic"/>
    <topic-comment-editor :show="comment.show" @close="comment.show = false" :tid="tid"
                          :quote="comment.quote" @comment="onCommentAdd"/>
    <div class="add-comment" @click="comment.show = true; comment.quote = null">
      <el-icon><ChatLineSquare/></el-icon>
    </div>
  </div>
</template>

<style scoped>
.comment-quote {
  font-size: 12px;
  color: gray;
  background-color: rgba(94, 94, 94, 0.3);
  padding: 9px;
  margin-top: 9px;
  border-radius: 6px;
}
.add-comment {
  position: fixed;
  bottom: 20px;
  right: 20px;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  font-size: 25px;
  color: var(--el-color-primary);
  text-align: center;
  line-height: 45px;
  background: var(--el-bg-color-overlay);
  box-shadow: var(--el-box-shadow-light);

  &:hover {
    background: var(--el-border-color-extra-light);
    cursor: pointer;
  }
}

.topic-page {
  display: flex;
  flex-direction: column;
  gap: 9px;
  padding: 9px 0;
}
.topic-main {
  display: flex;
  border-radius: 6px;
  margin: 0 auto;
  background-color: var(--el-bg-color);
  width: 947px;

  .topic-main-left {
    width: 148px;
    padding: 9px;
    text-align: center;
    border-right: solid 1px var(--el-border-color);

    .desc {
      font-size: 12px;
      color: gray;
    }
  }
  .topic-main-right {
    width: 738px;
    padding: 9px 23px;
    display: flex;
    flex-direction: column;

    .topic-content {
      font-size: 14px;
      line-height: 19px;
      opacity: 0.947;
      flex: 1;
    }
  }
}
</style>