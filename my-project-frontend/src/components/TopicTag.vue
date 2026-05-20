<script setup>

import {useStore} from "@/store";

const store = useStore()

defineProps({
  type: Number
})
</script>

<template>
  <div class="topic-type" :style="{
    color: store.findTypeById(type)?.color + 'EE',
    'border-color': store.findTypeById(type)?.color + '95',
    'background': store.findTypeById(type)?.color + '23'
    }">{{store.findTypeById(type)?.name}}
  </div>
</template>

<style scoped>
.topic-type {
  display: inline-block;
  border: solid 0.799px gray;
  border-radius: 6px;
  font-size: 12px;
  padding: 0 6px;
  height: 18px;
}
</style>