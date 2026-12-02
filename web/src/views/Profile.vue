<template>
  <div class="layout">
    <div class="card">
      <h2 style="margin-top: 0">个人中心</h2>
      <div class="muted" style="margin-bottom: 12px">账号 {{ me.username }} · {{ roleName(me.role) }}</div>

      <label class="field"><span>昵称</span><input v-model="profile.nickname" /></label>
      <label class="field"><span>手机号</span><input v-model="profile.phone" /></label>
      <div class="row" style="justify-content: flex-end">
        <button class="primary" :disabled="busy" @click="saveProfile">保存资料</button>
      </div>

      <hr style="border: none; border-top: 1px solid var(--line); margin: 18px 0" />

      <h3 style="margin-top: 0">修改密码</h3>
      <label class="field"><span>原密码</span><input v-model="pwd.oldPassword" type="password" /></label>
      <label class="field"><span>新密码（6-20 位）</span><input v-model="pwd.newPassword" type="password" /></label>
      <div class="row" style="justify-content: flex-end">
        <button :disabled="busy" @click="changePassword">修改密码</button>
      </div>

      <hr style="border: none; border-top: 1px solid var(--line); margin: 18px 0" />

      <h3 style="margin-top: 0">成为企业卖家</h3>
      <div v-if="me.role === 1" class="muted">你已经是企业卖家，可以发布企业商品。</div>
      <template v-else>
        <label class="field"><span>企业名称</span><input v-model="apply.companyName" /></label>
        <label class="field"><span>营业执照号</span><input v-model="apply.licenseNo" /></label>
        <label class="field"><span>联系电话</span><input v-model="apply.contactPhone" /></label>
        <div class="row" style="justify-content: flex-end">
          <button class="primary" :disabled="busy" @click="submitApply">提交申请</button>
        </div>
        <div v-if="applications.length" style="margin-top: 12px">
          <div v-for="a in applications" :key="a.id" class="muted" style="font-size: 13px">
            {{ a.companyName }} · {{ a.statusName }} <span v-if="a.rejectReason">（{{ a.rejectReason }}）</span>
          </div>
        </div>
      </template>
    </div>

    <div class="card">
      <div class="between">
        <h3 style="margin: 0">收货地址</h3>
        <button class="ghost" @click="showAddr = !showAddr">{{ showAddr ? '收起' : '新增地址' }}</button>
      </div>

      <div v-if="showAddr" style="margin-top: 12px">
        <label class="field"><span>收货人</span><input v-model="addr.receiver" /></label>
        <label class="field"><span>手机号</span><input v-model="addr.phone" /></label>
        <label class="field"><span>所在地区</span><input v-model="addr.region" placeholder="如 上海市浦东新区" /></label>
        <label class="field"><span>详细地址</span><input v-model="addr.detail" /></label>
        <label class="row" style="gap: 6px; margin-bottom: 10px">
          <input type="checkbox" v-model="addr.isDefault" style="width: 16px" />设为默认地址
        </label>
        <div class="row" style="justify-content: flex-end">
          <button class="primary" @click="saveAddr">保存</button>
        </div>
      </div>

      <div v-if="!addresses.length" class="empty">还没有收货地址</div>
      <div v-for="a in addresses" :key="a.id" class="addr">
        <div class="between">
          <strong>{{ a.receiver }} {{ a.phone }} <span v-if="a.isDefault" class="tag trace">默认</span></strong>
          <button class="ghost danger" @click="removeAddr(a)">删除</button>
        </div>
        <div class="muted">{{ a.region }} {{ a.detail }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { api } from '../api'
import { roleName, state } from '../store'

const me = ref(state.user || {})
const busy = ref(false)
const profile = reactive({ nickname: '', phone: '' })
const pwd = reactive({ oldPassword: '', newPassword: '' })
const apply = reactive({ companyName: '', licenseNo: '', contactPhone: '' })
const applications = ref([])
const addresses = ref([])
const showAddr = ref(false)
const addr = reactive({ receiver: '', phone: '', region: '', detail: '', isDefault: true })

const toast = (m) => window.dispatchEvent(new CustomEvent('app-toast', { detail: m }))

async function load() {
  me.value = await api.get('/api/user/profile')
  state.user = me.value
  profile.nickname = me.value.nickname || ''
  profile.phone = me.value.phone || ''
  addresses.value = await api.get('/api/user/addresses').catch(() => [])
  applications.value = await api.get('/api/user/seller/applications').catch(() => [])
}

async function saveProfile() {
  busy.value = true
  try {
    me.value = await api.put('/api/user/profile', profile)
    state.user = me.value
    toast('资料已保存')
  } catch (e) {
    toast(e.message)
  } finally {
    busy.value = false
  }
}

async function changePassword() {
  busy.value = true
  try {
    await api.put('/api/user/password', pwd)
    pwd.oldPassword = ''
    pwd.newPassword = ''
    toast('密码已修改')
  } catch (e) {
    toast(e.message)
  } finally {
    busy.value = false
  }
}

async function submitApply() {
  busy.value = true
  try {
    await api.post('/api/user/seller/apply', apply)
    toast('申请已提交，等待管理员审核')
    await load()
  } catch (e) {
    toast(e.message)
  } finally {
    busy.value = false
  }
}

async function saveAddr() {
  try {
    await api.post('/api/user/addresses', addr)
    showAddr.value = false
    addresses.value = await api.get('/api/user/addresses')
    toast('地址已保存')
  } catch (e) {
    toast(e.message)
  }
}

async function removeAddr(a) {
  try {
    await api.del('/api/user/addresses/' + a.id)
    addresses.value = await api.get('/api/user/addresses')
  } catch (e) {
    toast(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.layout { display: grid; grid-template-columns: 1.1fr 1fr; gap: 14px; align-items: start; }
.addr { border: 1px solid var(--line); border-radius: 8px; padding: 10px; margin-top: 10px; }
@media (max-width: 860px) { .layout { grid-template-columns: 1fr; } }
</style>
