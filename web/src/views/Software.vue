<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <div class="topbar">
    <span class="back" @click="router.back()">‹</span>
    <span class="title">软件说明</span>
  </div>

  <div class="card">
    <h2 style="margin:0 0 6px;font-size:18px">支持订单溯源的二手交易平台</h2>
    <p style="color:#8d949f;font-size:13px;margin:0">
      面向校园与社区场景的二手交易应用：买家可以放心买，卖家可以更容易证明商品来源。
    </p>
  </div>

  <div class="card">
    <h3>订单溯源是怎么做的</h3>
    <p style="font-size:13px;line-height:1.7;margin:0">
      个人卖家在上架二手商品时，可以关联自己此前购买「企业商品」的历史订单，作为商品来源的可验证凭证。
      关联成功后商品会显示「已溯源」标识，买家在详情页可以看到源订单信息，从而判断商品是否为正品。
      同一张订单只能作为一件商品的溯源凭证，且必须是本人已完成、且商品为企业商品的订单。
    </p>
  </div>

  <div class="card">
    <h3>四个主要入口</h3>
    <div style="font-size:13px;line-height:1.9">
      <div><strong>买</strong>：搜索、按标签与成色筛选、查看商品详情并下单。</div>
      <div><strong>卖</strong>：发布与管理自己的商品，处理卖出订单的发货与售后。</div>
      <div><strong>聊天</strong>：与买家/卖家沟通商品细节，聊天记录供客服判定售后时查看。</div>
      <div><strong>我的</strong>：订单、喜欢、地址、企业卖家申请、售后与管理入口。</div>
    </div>
  </div>

  <div class="card">
    <h3>交易流程</h3>
    <ol style="font-size:13px;line-height:1.9;padding-left:18px;margin:0">
      <li>买家下单生成「待付款」订单，系统同时锁定商品库存。</li>
      <li>支付成功后订单变为「待发货」，卖家填写快递单号发货。</li>
      <li>买家确认收货后订单「已完成」，可以评价商品与卖家。</li>
      <li>如遇问题，请在订单中填写售后原因并上传图片。客服可查看该笔交易的详情和相关聊天，再判定「仅退款 / 退货退款 / 驳回」。</li>
      <li>退货退款获批后，买家在「我的 → 售后与纠纷」填写寄回单号，卖家在「卖 → 卖家售后」收到退货后确认，平台再退款。</li>
    </ol>
  </div>

  <div class="card">
    <h3>演示账号</h3>
    <div style="font-size:13px;line-height:1.8">
      <div>买家：buyer01 / 123456</div>
      <div>卖家：seller01、seller02 / 123456</div>
      <div>客服：kefu / 123456</div>
      <div>管理员：admin / 123456</div>
    </div>
    <p style="color:#8d949f;font-size:12px;margin:8px 0 0">
      以上为课程演示数据，正式使用请自行注册账号并修改密码。
    </p>
  </div>

  <div class="card">
    <h3>版本</h3>
    <p style="font-size:13px;margin:0;color:#8d949f">v1.1 · Web 端与 Android 端共用同一套界面与后端服务</p>
  </div>
</template>
