<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { getApiBase, setApiBase, pingApi, toast } from '../api'

const router = useRouter()
const input = ref(getApiBase())
const testing = ref(false)

async function test() {
  testing.value = true
  const ok = await pingApi(input.value)
  testing.value = false
  toast(ok ? '连接成功，可以保存' : '连接失败，检查电脑服务与地址')
}

function save() {
  const v = input.value.trim()
  if (!/^https?:\/\/.+/.test(v)) {
    toast('地址要以 http:// 或 https:// 开头')
    return
  }
  setApiBase(v)
  toast('已保存，正在重新加载…')
  setTimeout(() => location.reload(), 500)
}

function reset() {
  setApiBase('')
  toast('已恢复默认地址')
  setTimeout(() => location.reload(), 500)
}
</script>

<template>
  <div class="topbar">
    <span class="back" @click="router.back()">‹</span>
    <span class="title">服务器地址</span>
  </div>

  <div class="card">
    <p style="font-size:13px;line-height:1.7;margin:0 0 12px">
      手机要和运行后端的电脑连同一个 Wi-Fi（或同一个热点）。地址形如
      <code>http://192.168.1.20:8080</code>：IP 是电脑上 <code>ipconfig</code>
      里的 IPv4 地址，端口固定 8080。
    </p>
    <div class="field">
      <label>后端地址</label>
      <input v-model="input" placeholder="http://192.168.1.20:8080" inputmode="url" />
    </div>
    <button class="btn ghost block" :disabled="testing" style="height:42px;margin-bottom:10px" @click="test">
      {{ testing ? '测试中…' : '测试连接' }}
    </button>
    <button class="btn primary block" style="height:44px" @click="save">保存并重连</button>
    <p style="text-align:center;margin:12px 0 0">
      <button class="btn ghost sm" @click="reset">恢复默认地址</button>
    </p>
  </div>

  <div class="card">
    <h3>换了网络打不开怎么办</h3>
    <p style="font-size:13px;line-height:1.7;margin:0">
      电脑换了 Wi-Fi 或重连热点后，局域网 IP 一般会变，App 里保存的旧地址就失效了。
      这时在电脑上执行 <code>ipconfig</code> 看新的 IPv4，回到本页改成
      <code>http://新IP:8080</code>，点“测试连接”再“保存并重连”即可，不用重新装 App。
    </p>
  </div>
</template>
