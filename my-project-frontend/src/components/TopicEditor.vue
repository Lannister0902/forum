<script setup>
import {Document, Select} from "@element-plus/icons-vue";
import {computed, reactive, ref} from "vue";
import {Delta, Quill, QuillEditor} from "@vueup/vue-quill";
import ImageResize from "quill-image-resize-vue";
import { ImageExtend, QuillWatch } from "quill-image-super-solution-module";
import '@vueup/vue-quill/dist/vue-quill.snow.css';
import axios from "axios";
import {accessHeader} from "@/net";
import {ElMessage} from "element-plus";
import ColorDot from "@/components/ColorDot.vue";
import {useStore} from "@/store";
import {apiForumTopicCreate} from "@/net/api/forum";

const store = useStore()

const props = defineProps({
  show: Boolean,
  defaultTitle: {
    default: '',
    type: String
  },
  defaultText: {
    default: '',
    type: String
  },
  defaultType: {
    default: null,
    type: Number
  },
  submitButton: {
    default: '立即发表',
    type: String
  },
  submit: {
    default: (editor, success) => {
      apiForumTopicCreate({
        type: editor.type.id,
        title: editor.title,
        content: editor.text
      }, () => {
        ElMessage.success("帖子成功发表")
        success()
      })
    },
    type: Function
  }
})

const emit = defineEmits(['close', 'success'])

const refEditor = ref()

const editor = reactive({
  type: null,
  title: '',
  text: '',
  loading: false
})

function initEditor() {
  if(props.defaultText)
    editor.text = new Delta(JSON.parse(props.defaultText))
  else
    refEditor.value.setContents('', 'user')
  editor.title = props.defaultTitle
  editor.type = findTypeById(props.defaultType)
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

const contentLength = computed(() => deltaToText(editor.text).length)

function findTypeById(id) {
  for (let type of store.forum.types) {
    if(type.id === id)
      return type
  }
}

function submitTopic() {
  const text = deltaToText(editor.text)
  if(text.length > 10000) {
    ElMessage.warning('字数超过10000字限制')
    return
  }
  if(!editor.title) {
    ElMessage.warning('标题不能为空')
    return
  }
  if(!editor.type) {
    ElMessage.warning('帖子类型不能为空')
    return
  }
  props.submit(editor, () => emit('success'))
}

Quill.register('modules/imageResize', ImageResize)
Quill.register('modules/imageExtend', ImageExtend)

const editorOption = {
  modules: {
    toolbar: {
      container: [
        "bold", "italic", "underline", "strike", "clean",
        {color: []}, {'background': []},
        {size: ["small", false, "large", "huge"]},
        {header: [1, 2, 3, 4, 5, 6, false]},
        {list: "ordered"}, {list: "bullet"}, {align: []},
        "blockquote", "code-block", "link", "image",
        {indent: '-1'}, {indent: '+1'}
      ],
      handlers: {
        'image': function () {
          QuillWatch.emit(this.quill.id)
        }
      }
    },
    imageResize: {
      modules: [ 'Resize', 'DisplaySize' ]
    },
    imageExtend: {
      action: axios.defaults.baseURL + '/api/image/cache',
      name: 'file',
      size: 10,
      loading: true,
      accept: 'image/png, image/jpeg',
      response: (resp) => {
        if(resp.data) {
          return axios.defaults.baseURL + '/images' + resp.data
        } else {
          ElMessage.warning(resp.message || '图片上传失败')
          return null;
        }
      },
      methods: 'POST',
      headers: xhr => {
        xhr.setRequestHeader('Authorization', accessHeader().Authorization);
      },
      start: () => editor.uploading = true,
      success: () => {
        ElMessage.success('图片上传成功')
        editor.uploading = false
      },
      error: () => {
        ElMessage.warning('图片上传失败，请联系管理员')
        editor.uploading = false
      },
      sizeError: () => {
        ElMessage.warning('图片体积不能超过10MB')
        editor.uploading = false
      }
    }
  }
}

</script>

<template>
  <el-drawer :model-value="show"
             direction="btt"
             @open="initEditor"
             :close-on-click-modal="false"
             :size="666"
             @close="emit('close')">
    <template #header>
      <div>
        <div style="font-weight: bold">发布新帖</div>
        <div style="font-size: 14px">网络不是法外之地，请遵守法律法规，文明上网</div>
      </div>
    </template>
    <div style="display: flex; gap: 9px">
      <div style="width: 160px">
        <el-select placeholder="请选择主题..." value-key="id" v-model="editor.type" :disabled="!store.forum.types.length">
          <el-option v-for="item in store.forum.types.filter(type => type.id > 0)" :value="item" :label="item.name">
            <div>
              <color-dot :color="item.color"/>
              <span style="margin-left: 32px">{{item.name}}</span>
            </div>
          </el-option>
        </el-select>
      </div>
      <div style="flex: 1">
        <el-input v-model="editor.title" placeholder="请输入帖子标题..." :prefix-icon="Document"
                  style="height: 100%" maxlength="30"/>
      </div>
    </div>
    <div style="margin-top: 9px; font-size: 12px; color: gray">
      <color-dot :color="editor.type ? editor.type.color : '#DEDEDE'"/>
      <span style="margin-left: 8px">{{editor.type ? editor.type.desc : '请选择帖子类型'}}</span>
    </div>
    <div style="margin-top: 16px; height: 445px; overflow: hidden; border-radius: 6px"
         v-loading="editor.uploading" element-loading-text="正在上传图片，请稍后...">
      <quill-editor v-model:content="editor.text" style="height: calc(100% - 45px)"
                    content-type="delta" ref="refEditor"
                    placeholder="想聊点什么？" :options="editorOption"/>
    </div>
    <div style="display: flex; justify-content: space-between; margin-top: 9px">
      <div style="color: gray; font-size: 12px">
        当前字数{{ contentLength }} 最大支持10000字
      </div>
      <div>
        <el-button type="success" :icon="Select" @click="submitTopic" plain>{{ submitButton }}</el-button>
      </div>
    </div>
  </el-drawer>
</template>

<style scoped>
:deep(.el-drawer__header) {
  margin: 0;
}
</style>

<style>
.el-drawer {
  width: 799px !important;
  margin: auto;
  border-radius: 9px 9px 9px 9px;
}
</style>