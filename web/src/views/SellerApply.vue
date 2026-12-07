<script setup>
import { onMounted, reactive, ref } from 'vue'
import { get, post, toast } from '../api'
import { state, loadMe } from '../store'

const form = reactive({ companyName: '', licenseNo: '', contactPhone: '' })
const list = ref([])
const loading = ref(false)

const statusText = { 0: '待审核', 1: '已通过', 2: '已驳回' }

async function load() {
  loading.value = true
  try {
    list.value = await get('/api/user/seller/applications')
    if (state.user && state.user.phone) form.contactPhone = state.user.phone
  } catch (e) {
    toast(e.message)
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (!form.companyName.trim()) return toast('请填写企业名称')
  if (!form.licenseNo.trim()) return toast('请填写营业执照编号')
  if (!form.contactPhone.trim()) return toast('请填写联系电话（可在个人信息设置里先保存手机号）')
  try {
    await post('/api/user/seller/apply', {
      companyName: form.companyName.trim(),
      licenseNo: form.licenseNo.trim(),
      contactPhone: form.contactPhone.trim()
    })
    toast('已提交，等待管理员审核')
    await load()
    await loadMe()
  } catch (e) {
    toast(e.message)
  }
}

onMounted(load)
</script>

<template>
  <div class="topbar">
    <span class="back" @click="$router.back()">‹</span>
    <span class="title">成为企业卖家</span>
  </div>

  <div class="card" style="background:#fff7f3">
    <div style="font-size:13px;color:#8a4b2a">
      企业卖家可以发布「企业商品」并获得企业标识；申请信息需与「个人信息设置」中的手机号一致，便于管理员核对。
    </div>
  </div>

  <div class="card">
    <h3>提交申请</h3>
    <div class="field"><label>企业名称</label><input v-model="form.companyName" placeholder="营业执照上的名称" /></div>
    <div class="field"><label>营业执照编号</label><input v-model="form.licenseNo" placeholder="统一社会信用代码" /></div>
    <div class="field"><label>联系电话</label><input v-model="form.contactPhone" placeholder="接收审核结果通知" /></div>
    <button class="btn primary block" @click="submit">提交审核</button>
  </div>

  <div class="card">
    <h3>我的申请记录</h3>
    <div v-if="!list.length" class="empty" style="padding:16px 0">还没有提交过申请</div>
    <div v-for="a in list" :key="a.id" class="row" style="padding:10px 0">
      <div class="grow">
        <div style="font-size:13px;font-weight:600">{{ a.companyName }}</div>
        <div style="font-size:12px;color:#8d949f">{{ a.licenseNo }}</div>
        <div v-if="a.rejectReason" style="font-size:12px;color:#d4380d">驳回原因：{{ a.rejectReason }}</div>
      </div>
      <span class="tag" :class="{ trace: a.status === 1, warn: a.status === 2 }">{{ statusText[a.status] }}</span>
    </div>
  </div>
</template>
