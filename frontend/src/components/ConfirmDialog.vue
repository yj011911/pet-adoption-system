<template>
  <div :class="['confirm-overlay', active ? 'active' : '']">
    <div :class="['confirm-box', withInput ? 'with-input' : '']">
      <div class="confirm-icon">{{ icon }}</div>
      <div class="confirm-msg">{{ message }}</div>
      <textarea
        v-if="withInput"
        v-model="inputText"
        class="confirm-input"
        :placeholder="inputPlaceholder"
        rows="4"
        maxlength="200"
      ></textarea>
      <div class="confirm-buttons">
        <button class="btn btn-outline" @click="resolve(false)">取消</button>
        <button class="btn btn-primary" @click="resolve(true)">确定</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'

const active = ref(false)
const message = ref('')
const icon = ref('⚠️')
const withInput = ref(false)
const inputText = ref('')
const inputPlaceholder = ref('')
let resolver = null

function show(msg, ic = '⚠️') {
  message.value = msg
  icon.value = ic
  withInput.value = false
  active.value = true
  return new Promise(resolve => { resolver = resolve })
}

// 带文本输入框的确认框，返回 { confirmed, text }
function prompt(msg, ic = '✉️', placeholder = '') {
  message.value = msg
  icon.value = ic
  withInput.value = true
  inputText.value = ''
  inputPlaceholder.value = placeholder
  active.value = true
  return new Promise(resolve => { resolver = resolve })
}

function resolve(value) {
  active.value = false
  if (resolver) {
    if (withInput.value) {
      resolver({ confirmed: value, text: inputText.value.trim() })
    } else {
      resolver(value)
    }
    resolver = null
  }
}

defineExpose({ show, prompt })
</script>

<style scoped>
/* 带输入框时弹窗加宽，留出更舒适的输入空间 */
.confirm-box.with-input {
  width: 520px;
  max-width: 92vw;
}
.confirm-input {
  width: 100%;
  margin: 8px 0 16px;
  padding: 10px 12px;
  border: 1px solid var(--border, #E8ECF1);
  border-radius: 8px;
  background: var(--card-bg, #fff);
  color: inherit;
  font-size: 14px;
  font-family: inherit;
  line-height: 1.6;
  min-height: 96px;
  resize: vertical;
  box-sizing: border-box;
}
.confirm-input:focus {
  outline: none;
  border-color: var(--primary, #4A90D9);
}
</style>
