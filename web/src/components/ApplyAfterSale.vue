<script setup>
import { onBeforeUnmount, ref } from 'vue'
import { compressImage, submitEvidence, toast } from '../api'

const props = defineProps({ orderId: { type: String, required: true } })
const emit = defineEmits(['close', 'applied'])
const type = ref(0)
const reason = ref('')
const images = ref([])
const preparing = ref(false)
const sending = ref(false)
let disposed = false

function close() {
  if (!sending.value) emit('close')
}

async function pick(event) {
  const files = Array.from(event.target.files || [])
  event.target.value = ''
  if (files.length + images.value.length > 4) return toast('最多上传 4 张图片')
  preparing.value = true
  try {
    for (const original of files) {
      if (!['image/jpeg', 'image/png'].includes(original.type)) throw new Error('请选择 JPG 或 PNG 图片')
      const file = await compressImage(original)
      if (disposed) return
      if (!file.size || file.size > 3 * 1024 * 1024) throw new Error('图片为空或超过 3 MB，请换一张')
      images.value.push({ file, url: URL.createObjectURL(file) })
    }
  } catch (e) {
    toast(e.message)
  } finally {
    preparing.value = false
  }
}

function remove(index) {
  URL.revokeObjectURL(images.value[index].url)
  images.value.splice(index, 1)
}

onBeforeUnmount(() => {
  disposed = true
  for (const image of images.value) URL.revokeObjectURL(image.url)
})

async function submit() {
  if (sending.value || preparing.value) return
  if (!reason.value.trim()) return toast('请填写售后原因')
  if (!images.value.length) return toast('请至少上传一张图片')
  sending.value = true
  try {
    await submitEvidence(props.orderId, type.value, reason.value.trim(), images.value.map(i => i.file))
    emit('applied')
  } catch (e) {
    toast(e.message)
  } finally {
    sending.value = false
  }
}
</script>

<template>
  <div class="shade" @click.self="close">
    <form class="sheet" role="dialog" aria-label="申请售后" @submit.prevent="submit">
      <header><strong>申请售后</strong><button type="button" :disabled="sending" @click="close">取消</button></header>
      <div class="field">
        <label for="kind">申请类型</label>
        <select id="kind" v-model.number="type" :disabled="sending">
          <option :value="0">退款</option>
          <option :value="1">投诉</option>
        </select>
      </div>
      <div class="field">
        <label for="reason">售后原因（必填） · {{ reason.length }}/300</label>
        <textarea id="reason" v-model="reason" required maxlength="300" :disabled="sending"
          placeholder="请描述收到的商品有什么问题，例如损坏位置或与描述不符的地方"></textarea>
      </div>
      <strong>图片凭证（必填） · {{ images.length }}/4</strong>
      <p>请上传 1 至 4 张 JPG 或 PNG 图片，单张不超过 3 MB。请遮挡面单上的电话和地址。</p>
      <div class="photos">
        <div v-for="(image, index) in images" :key="image.url" class="photo">
          <img :src="image.url" :alt="'凭证 ' + (index + 1)">
          <button type="button" :disabled="sending" :aria-label="'移除图片 ' + (index + 1)" @click="remove(index)">×</button>
        </div>
        <label v-if="images.length < 4" class="pick">
          <input type="file" accept="image/jpeg,image/png" multiple :disabled="preparing || sending" @change="pick">
          {{ preparing ? '处理中…' : '＋ 添加图片' }}
        </label>
      </div>
      <button class="btn primary block" :disabled="preparing || sending || !reason.trim() || !images.length">
        {{ sending ? '正在提交…' : '提交申请' }}
      </button>
    </form>
  </div>
</template>

<style scoped>
.shade { position:fixed; inset:0; background:#11182780; z-index:60; display:flex; align-items:flex-end; }
.sheet { width:100%; max-width:520px; margin:auto auto 0; max-height:90vh; overflow:auto; background:#fff;
  border-radius:18px 18px 0 0; padding:18px 16px calc(18px + env(safe-area-inset-bottom)); }
header { display:flex; justify-content:space-between; align-items:center; font-size:17px; margin-bottom:14px; }
header button, p { color:#666e7c; font-size:12px; }
p { margin:5px 0 12px; }
.photos { display:grid; grid-template-columns:repeat(4, 1fr); gap:8px; margin-bottom:20px; }
.photo, .pick { position:relative; aspect-ratio:1; border-radius:10px; overflow:hidden; }
.photo img { width:100%; height:100%; object-fit:cover; }
.photo button { position:absolute; top:0; right:0; background:#111827bb; color:white; width:26px; height:26px; border-radius:0 0 0 10px; }
.pick { display:grid; place-items:center; background:#fff6f1; color:#ba4115; font-size:12px; border:1px dashed #fbad8d; }
.pick input { position:absolute; inset:0; width:100%; height:100%; opacity:0; cursor:pointer; }
</style>
