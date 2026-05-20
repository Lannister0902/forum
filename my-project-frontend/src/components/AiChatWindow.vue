<script setup>
import {ref} from "vue";
import {CloseBold} from "@element-plus/icons-vue";
import {apiChatWithAi} from "@/net/api/ai";
import MarkdownIt from "markdown-it";

const isOpen = ref(false);
const inputText = ref('')
const chatLoading = ref(false)
const messages = ref([])
const md = new MarkdownIt()
const renderMarkdown = (text) => {
  return md.render(text)
}
const sendMessage = () => {
  if(inputText.value) {
    messages.value.push({
      type: 'user',
      text: inputText.value,
      timestamp: new Date()
    })
    inputText.value = ''
    chatLoading.value = true
    messages.value.push({
      type: 'assistant',
      text: ' ',
      timestamp: new Date()
    })
    const context = [ ...messages.value ]
    context.length -= 1
    apiChatWithAi(context, text => {
      messages.value[messages.value.length - 1].text += text
    },() => {
      messages.value[messages.value.length - 1].text = '生成失败'
      chatLoading.value = false
    }, () => {
      chatLoading.value = false
    })
  }
}
</script>

<template>
  <div class="ai-chat-window">
    <button v-if="!isOpen" @click="isOpen = true" class="chat-button">
      <span>🤖</span>
    </button>
    <div v-else class="chat-window">
      <div class="chat-window__header">
        <h3>校园AI</h3>
        <button @click="isOpen = false" class="close-btn">
          <el-icon><CloseBold/></el-icon>
        </button>
      </div>
      <div class="chat-window__messages">
        <div v-for="(message, index) in messages" :key="index" :class="[`message-${message.type}`]">
          <div class="message-text" v-if="message.type === 'user'">
            {{message.text}}
          </div>
          <div class="message-text markdown-body" v-if="message.type === 'assistant'"
               v-html="renderMarkdown(message.text)">
          </div>
        </div>
      </div>
      <div class="chat-window__input">
        <input v-model="inputText" @keydown.enter="sendMessage" type="text" placeholder="请输入文本...">
        <button @click="sendMessage" class="send-btn">发送</button>
      </div>
    </div>
  </div>
</template>

<style lang="less" scoped>
.ai-chat-window {
  position: fixed;
  bottom: 158px;
  right: 20px;
  z-index: 947;

  .chat-button {
    width: 40px;
    height: 40px;
    border-radius: 50%;
    background-color: #667eea;
    border: none;
    box-shadow: var(--el-box-shadow-light);
    color: white;
    cursor: pointer;
    font-size: 18px;
    transition: transform .3s ease;

    &:hover{
      transform: scale(0.947);
    }
  }

  .chat-window {
    width: 325px;
    height: 479px;
    border-radius: 6px;
    box-shadow: var(--el-box-shadow-light);
    background-color: white;
    display: flex;
    flex-direction: column;
    animation: slideUp .3s ease;
    overflow: hidden;

    .chat-window__header{
      color: white;
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 12px 16px;
      background-color: #667eea;

      h3 {
        margin: 0;
        font-size: 16px;
      }

      .close-btn {
        background: none;
        border: none;
        color: white;
        font-size: 19px;
        cursor: pointer;
        padding: 0;
        width: 32px;
        height: 32px;
      }
    }

    .chat-window__messages {
      flex: 1;
      padding: 14px;
      overflow-y: auto;
      display: flex;
      flex-direction: column;
      gap: 9px;
      background: #f5f5f5;

      .dark & {
        color: #cccccc;
        background: #232323;
      }

      .message-user, .message-assistant {
        width: fit-content;
        max-width: 80%;

        .message-text {
          font-size: 14px;
          padding: 9px 14px;
          border-radius: 9px;
          word-wrap: break-word;
          background: white;

          .dark & {
            background: #030902;
          }

          .streaming-text {
            margin: 0;
            font-family: inherit;
            white-space: pre-wrap;
            word-wrap: break-word;
          }
        }
      }

      .message-assistant {
        align-self: flex-start;
      }

      .message-user {
        align-self: flex-end;
      }
    }

    .chat-window__input {
      padding: 16px;
      background: white;
      border-top: 1px solid var(--el-border-color-dark);
      display: flex;
      gap: 9px;

      .dark & {
        background: #1a1a1a;
      }

      .send-btn {
        background: #667eea;
        border: none;
        color: white;
        font-size: 14px;
        cursor: pointer;
        padding: 9px 19px;
        border-radius: 6px;
        transition: opacity .3s ease;

        &:hover {
          opacity: 0.947;
        }
      }

      input {
        flex: 1;
        border-radius: 6px;
        border: 1px solid #e0e0e0;
        padding: 9px 14px;
        font-size: 14px;
        outline: none;

        .dark & {
          border-color: #3c3c3c;
        }

        &:focus {
          border-color: #667eea;
        }
      }
    }
  }
}

@keyframes slideUp {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
</style>

<style lang="less">
.markdown-body {
  p:first-child {
    margin-top: 0;
  }
  p:last-child {
    margin-bottom: 0;
  }
}
</style>