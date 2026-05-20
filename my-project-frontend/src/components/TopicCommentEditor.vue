<script setup>
import {Delta, QuillEditor} from "@vueup/vue-quill";
import '@vueup/vue-quill/dist/vue-quill.snow.css';
import {ref} from "vue";
import {ElMessage} from "element-plus";
import {apiForumCommentsSubmit} from "@/net/api/forum";

const props = defineProps( {
  show: Boolean,
  tid: String,
  quote: Object
})
const emit = defineEmits(['close', 'comment'])
const content = ref()
const init = () => content.value = new Delta()
const editorReady = (quill) => {
  quill.root.addEventListener('paste', (e) => {
    const items = e.clipboardData?.items
    if (items) {
      for (const item of items) {
        if (item.type.startsWith('image/')) {
          e.preventDefault()
          ElMessage.warning('评论暂不支持插入图片')
          return
        }
      }
    }
  })
}
function submitComment() {
  if (deltaToText(content.value).length > 2000) {
    ElMessage.warning('字数超出限制')
    return
  }
  apiForumCommentsSubmit({
    tid: props.tid,
    quote: props.quote ? props.quote.id : -1,
    content: JSON.stringify(content.value)
  }, () => {
    ElMessage.success('评论成功发布')
    emit('comment')
  })
}

function deltaToSimpleText(delta) {
  let str = deltaToText(JSON.parse(delta))
  if(str.length > 35)
    str = str.substring(0, 35) + "..."
  return str
}

function deltaToText(delta) {
  if(!delta?.ops) return ""
  let str = ""
  for (let op of delta.ops) {
    if(typeof op.insert === 'string')
      str += op.insert
  }
  return str.replace(/\s/g, "")
}
</script>

<template>
  <div>
    <el-drawer :model-value="show" @close="emit('close')"
               :title="quote ? `回复评论：${deltaToSimpleText(quote.content)}` : '回复帖子'"
               direction="btt" :size="325"
               :close-on-click-modal="false" @open="init">
      <div>
        <div>
          <quill-editor style="height: 179px" v-model:content="content"
          placeholder="网络不是法外之地，请友善交流"
          @ready="editorReady"/>
        </div>
        <div style="margin-top: 9px; display: flex">
          <div style="flex: 1; font-size: 12px; color: gray">
            字数统计：{{deltaToText(content).length}} (最大支持2000字)
          </div>
          <el-button type="success" @click="submitComment" plain>发表评论</el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<style lang="less" scoped>
:deep(.el-drawer) {
  width: 799px;
  margin: 19px auto;
  border-radius: 9px;
}
:deep(.el-drawer__header) {
  margin: 0;
}
:deep(.el-drawer__body) {
  padding: 9px;
}
</style>