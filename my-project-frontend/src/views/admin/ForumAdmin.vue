<script setup>

import {reactive, ref, watchEffect} from "vue";
import {apiForumTopicAllList, apiForumTopicDelete, apiForumTopicTop, apiForumTypes} from "@/net/api/forum";
import {User} from "@element-plus/icons-vue";
import {useStore} from "@/store";
import {ElMessage, ElMessageBox} from "element-plus";

const store = useStore();
const topicList = reactive({
  list: [],
  page: 1,
  size: 10,
  total: 0
})
const types = ref([])
const findType = type => types.value.find(item => item.id === type)
const deleteTopic = id => {
  ElMessageBox.confirm(`请确认删除帖子，此操作不可逆`, '删除帖子', {
    callback: value => {
      if (value === "confirm") {
        apiForumTopicDelete(id, () => {
          refreshList()
          ElMessage.success('成功删除帖子');
        })
      }
    }
  })
}
const topTopic = (tid, status) => {
  apiForumTopicTop({ tid, status }, data => {
    ElMessage.success(status ? '成功置顶帖子' : '成功取消置顶帖子');
    refreshList()
  })
}
const refreshList = () => {
  apiForumTopicAllList(topicList.page, topicList.size, data => {
    topicList.list = data.list;
    topicList.total = data.total;
  })
}
watchEffect(() => refreshList())

apiForumTypes(data => types.value = data)
</script>

<template>
  <div class="forum-admin">
    <div class="title">
      <el-icon><User/></el-icon>
      校园互动交流平台帖子列表
    </div>
    <div class="desc">
      此处管理校园互动交流平台的帖子
    </div>
    <el-table :data="topicList.list" height="325">
      <el-table-column prop="id" label="ID" width="79" align="center"/>
      <el-table-column prop="title" label="标题" width="400" show-overflow-tooltip/>
      <el-table-column label="帖子类型" width="160">
        <template #default="{ row }">
          <div class="topic-type">
            <div class="type-dot" :style="{ backgroundColor: findType(row.type)?.color ?? '#bababa' }"></div>
            <div>{{ findType(row.type)?.name ?? '未知类型' }}</div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="作者" width="160">
        <template #default="{ row }">
          <div class="topic-username">
            <el-avatar :size="32" :src="store.avatarUserUrl(row.avatar)"/>
            <div>{{ row.username }}</div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="time" label="创建时间" width="160" align="center"
                       :formatter="row => new Date(row.time).toLocaleString()"/>
      <el-table-column label="操作" width="160" fixed="right" align="center">
        <template #default="{ row }">
          <el-button size="small" type="success" @click="topTopic(row.id, false)" v-if="row.top">取消</el-button>
          <el-button size="small" type="success" @click="topTopic(row.id, true)" plain v-else>置顶</el-button>
          <el-button size="small" type="danger" plain @click="deleteTopic(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <div class="pagination">
      <el-pagination :total="topicList.total"
                     v-model:current-page="topicList.page"
                     v-model:page-size="topicList.size"
                     layout="total, sizes, prev, pager, next, jumper"/>
    </div>
  </div>
</template>

<style lang="less" scoped>
.forum-admin{
  .title {
    font-weight: bold;
  }
  .desc {
    color: darkgray;
    font-size: 14px;
    margin-bottom: 20px;
  }
  .topic-username {
    height: 32px;
    display: flex;
    align-items: center;
    gap: 16px;
  }
  .pagination {
    margin-top: 20px;
    display: flex;
  }
  .topic-type {
    gap: 9px;
    display: flex;
    align-items: center;
    .type-dot {
      height: 6px;
      width: 6px;
      border-radius: 50%;
    }
  }
}
</style>