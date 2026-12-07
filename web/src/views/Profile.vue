<script setup>
import { onMounted, reactive, ref } from 'vue'
import { get, post, put, toast } from '../api'
import { state, loadMe } from '../store'

const form = reactive({ nickname: '', phone: '' })
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const addresses = ref([])
const editing = ref(null)
const addr = reactive({ receiver: '', phone: '', region: '', detail: '', isDefault: false })
const showAddr = ref(false)

async function load() {
  try {
    const me = await get('/api/user/profile')
    form.nickname = me.nickname || ''
    form.phone = me.phone || ''
    addresses.value = await get('/api/user/addresses')
  } catch (e) {
    toast(e.message)
  }
}

async function saveProfile() {
  try {
    await put('/api/user/profile', { nickname: form.nickname.trim(), phone: form.phone.trim() })
    await loadMe()
    toast('已保存')
  } catch (e) {
    toast(e.message)
  }
}

async function changePwd() {
  if (pwd.newPassword.length < 6) return toast('新密码至少 6 位')
  if (pwd.newPassword !== pwd.confirm) return toast('两次输入的新密码不一致')
  try {
    await put('/api/user/password', { oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    pwd.oldPassword = pwd.newPassword = pwd.confirm = ''
    toast('密码已修改')
  } catch (e) {
    toast(e.message)
  }
}

function openAddr(a) {
  editing.value = a ? a.id : null
  Object.assign(addr, {
    receiver: a ? a.receiver : '',
    phone: a ? a.phone : '',
    region: a ? a.region : '',
    detail: a ? a.detail : '',
    isDefault: a ? !!a.isDefault : addresses.value.length === 0
  })
  showAddr.value = true
}

async function saveAddr() {
  if (!addr.receiver || !addr.phone || !addr.region || !addr.detail) return toast('请填写完整地址')
  try {
    if (editing.value) await put('/api/user/addresses/' + editing.value, { ...addr })
    else await post('/api/user/addresses', { ...addr })
    showAddr.value = false
    addresses.value = await get('/api/user/addresses')
    toast('已保存')
  } catch (e) {
    toast(e.message)
  }
}

onMounted(load)
</script>

<template>
  <div class="topbar">
    <span class="back" @click="$router.back()">‹</span>
    <span class="title">个人信息设置</span>
  </div>

  <div class="card">
    <h3>基本资料</h3>
    <div class="field">
      <label>昵称</label>
      <input v-model="form.nickname" placeholder="展示给买家的名字" />
    </div>
    <div class="field">
      <label>手机号</label>
      <input v-model="form.phone" placeholder="企业卖家申请与订单联系会用到这里" />
    </div>
    <div class="field">
      <label>用户名（不可修改）</label>
      <input :value="state.user ? state.user.username : ''" disabled />
    </div>
    <button class="btn primary block" @click="saveProfile">保存资料</button>
  </div>

  <div class="card">
    <div style="display:flex;justify-content:space-between;align-items:center">
      <h3 style="margin:0">收货地址</h3>
      <button class="btn sm ghost" @click="openAddr(null)">＋ 新增</button>
    </div>
    <div v-if="!addresses.length" class="empty" style="padding:16px 0">还没有收货地址</div>
    <div v-for="a in addresses" :key="a.id" class="row" style="padding:10px 0" @click="openAddr(a)">
      <div class="grow">
        <div style="font-size:13px;font-weight:600">
          {{ a.receiver }} {{ a.phone }}
          <span v-if="a.isDefault" class="tag trace" style="margin-left:4px">默认</span>
        </div>
        <div style="font-size:12px;color:#8d949f">{{ a.region }} {{ a.detail }}</div>
      </div>
      <span class="right">编辑 ›</span>
    </div>
  </div>

  <div class="card">
    <h3>修改密码</h3>
    <div class="field">
      <label>原密码</label>
      <input v-model="pwd.oldPassword" type="password" />
    </div>
    <div class="field">
      <label>新密码</label>
      <input v-model="pwd.newPassword" type="password" placeholder="至少 6 位" />
    </div>
    <div class="field">
      <label>确认新密码</label>
      <input v-model="pwd.confirm" type="password" />
    </div>
    <button class="btn ghost block" @click="changePwd">修改密码</button>
  </div>

  <div v-if="showAddr" style="position:fixed;inset:0;background:rgba(0,0,0,.45);z-index:60;display:flex;align-items:flex-end" @click.self="showAddr = false">
    <div style="width:100%;max-width:520px;margin:0 auto;background:#fff;border-radius:16px 16px 0 0;padding:16px">
      <h3 style="margin:0 0 10px">{{ editing ? '编辑地址' : '新增地址' }}</h3>
      <div class="field"><label>收货人</label><input v-model="addr.receiver" /></div>
      <div class="field"><label>手机号</label><input v-model="addr.phone" /></div>
      <div class="field"><label>所在地区</label><input v-model="addr.region" placeholder="如 江苏省南京市玄武区" /></div>
      <div class="field"><label>详细地址</label><input v-model="addr.detail" placeholder="街道、门牌号" /></div>
      <label style="display:flex;align-items:center;gap:6px;margin-bottom:12px;font-size:13px">
        <input type="checkbox" v-model="addr.isDefault" /> 设为默认地址
      </label>
      <button class="btn primary block" @click="saveAddr">保存</button>
    </div>
  </div>
</template>
