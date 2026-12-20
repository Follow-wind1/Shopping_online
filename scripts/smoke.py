#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""端到端接口冒烟测试（黑盒）：所有请求都经网关，覆盖主流程与关键异常分支。

用法：
    python scripts/smoke.py                       # 默认 http://127.0.0.1:8080
    python scripts/smoke.py http://10.0.0.5:8080
    python scripts/smoke.py --html reports/smoke-report.html
                                                  # 额外生成可视化报告并可用浏览器打开

前置：MySQL 已建库、8 个服务已启动（scripts/start-server.bat），种子账号密码 123456。
成功时退出码 0，任一断言失败退出码 1。
"""
import html
import json
import os
import sys
import time
import urllib.error
import urllib.request

ARGS = [a for a in sys.argv[1:]]
HTML_OUT = None
if '--html' in ARGS:
    i = ARGS.index('--html')
    HTML_OUT = ARGS[i + 1] if i + 1 < len(ARGS) else 'smoke-report.html'
    del ARGS[i:i + 2]
BASE = ARGS[0] if ARGS else 'http://127.0.0.1:8080'
PASSWORD = '123456'
FAILS = []
CHECKS = 0
RESULTS = []      # [(分组, 名称, 是否通过, 详情)]
GROUP = ['']      # 当前分组
START_TS = time.time()


def call(method, path, body=None, token=None, timeout=20):
    data = json.dumps(body, ensure_ascii=False).encode('utf-8') if body is not None else None
    req = urllib.request.Request(BASE + path, data=data, method=method)
    req.add_header('Content-Type', 'application/json; charset=utf-8')
    if token:
        req.add_header('Authorization', 'Bearer ' + token)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            return json.loads(resp.read().decode('utf-8'))
    except urllib.error.HTTPError as e:
        return {'code': e.code, 'message': 'HTTP ' + str(e.code)}


# 1x1 透明 PNG，用于冒烟测试上传
PNG_1PX = bytes.fromhex(
    '89504e470d0a1a0a0000000d49484452000000010000000108060000001f15c489'
    '0000000a49444154789c63000100000500010d0a2db40000000049454e44ae426082')
CRLF = chr(13) + chr(10)


def upload(token, filename='smoke.png'):
    """以 multipart/form-data 上传一张图片，返回 /uploads/xxx.png 或 None。"""
    boundary = '----smokeboundary%d' % int(__import__('time').time() * 1000)
    head = '--' + boundary + CRLF
    disp = 'Content-Disposition: form-data; name="file"; filename="' + filename + '"' + CRLF
    parts = [
        head.encode(),
        disp.encode(),
        b'Content-Type: image/png' + CRLF.encode(),
        CRLF.encode(),
        PNG_1PX,
        (CRLF + '--' + boundary + '--' + CRLF).encode(),
    ]
    req = urllib.request.Request(BASE + '/api/product/upload', data=b''.join(parts), method='POST')
    req.add_header('Content-Type', 'multipart/form-data; boundary=' + boundary)
    if token:
        req.add_header('Authorization', 'Bearer ' + token)
    try:
        with urllib.request.urlopen(req, timeout=20) as resp:
            r = json.loads(resp.read().decode('utf-8'))
            return r['data']['url'] if r.get('code') == 0 else None
    except urllib.error.HTTPError:
        return None


def apply_case(token, order_id, reason='与描述不符，申请退款', images=(PNG_1PX,)):
    boundary = '----case%d' % time.time_ns()
    parts = []
    for name, value in [('orderId', order_id), ('reason', reason), ('type', 0)]:
        parts.extend([('--' + boundary).encode(),
                      ('Content-Disposition: form-data; name="%s"' % name).encode(), b'', str(value).encode()])
    for image in images:
        parts.extend([('--' + boundary).encode(), b'Content-Disposition: form-data; name="images"; filename="proof.png"',
                      b'Content-Type: image/png', b'', image])
    parts.extend([('--' + boundary + '--').encode(), b''])
    req = urllib.request.Request(BASE + '/api/aftersale', data=CRLF.encode().join(parts), headers={
        'Authorization': 'Bearer ' + token, 'Content-Type': 'multipart/form-data; boundary=' + boundary})
    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            return json.loads(resp.read())
    except urllib.error.HTTPError as e:
        return {'code': e.code, 'message': 'HTTP ' + str(e.code)}


def read_proof(token, rid, index):
    req = urllib.request.Request(BASE + '/api/aftersale/%d/images/%d' % (rid, index),
                                 headers={'Authorization': 'Bearer ' + token})
    with urllib.request.urlopen(req, timeout=10) as resp:
        if resp.headers.get_content_type() == 'image/png':
            return resp.read() == PNG_1PX
        return json.loads(resp.read()).get('code')


def check(name, cond, detail=''):
    global CHECKS
    CHECKS += 1
    ok = bool(cond)
    RESULTS.append((GROUP[0], name, ok, '' if ok else str(detail)))
    if ok:
        print('  [PASS] %s' % name)
    else:
        print('  [FAIL] %s %s' % (name, detail))
        FAILS.append(name)


def login(user):
    r = call('POST', '/api/user/auth/login', {'username': user, 'password': PASSWORD})
    if r.get('code') != 0:
        raise SystemExit('登录失败：%s -> %s' % (user, r))
    return r['data']['token'], r['data']['user']


def section(title):
    GROUP[0] = title
    print('\n== %s ==' % title)


def main():
    section('登录与鉴权')
    buyer, buyer_info = login('buyer01')
    seller, seller_info = login('seller01')
    kefu, _ = login('kefu')
    check('普通用户登录', buyer_info['role'] == 0)
    check('企业卖家登录', seller_info['role'] == 1)
    check('未登录访问受保护接口被拒', call('GET', '/api/user/profile').get('code') == 401)

    section('商品浏览与搜索')
    r = call('GET', '/api/product/list?page=0&size=5')
    check('商品列表可用', r.get('code') == 0 and r['data']['total'] >= 1, r.get('message'))
    cat = call('GET', '/api/product/categories')
    check('分类接口可用', cat.get('code') == 0 and len(cat['data']) > 0)

    section('卖家上架 → 管理员审核')
    admin, _ = login('admin')
    img = upload(seller)
    check('卖家可上传商品图片', img is not None and img.startswith('/uploads/'), img)
    r = call('POST', '/api/product', {
        'title': '冒烟测试商品 %s' % str(int(__import__('time').time())),
        'description': '自动化冒烟测试创建，可忽略。',
        'category': '数码', 'price': 88.00, 'itemCondition': 2, 'type': 1, 'stock': 5,
        'images': [img], 'tags': ['数码', '电脑']
    }, seller)
    check('企业卖家可提交企业商品（待审核）', r.get('code') == 0 and r['data']['status'] == 0, r.get('message'))
    product = r['data']
    r = call('POST', '/api/admin/product/%d/audit' % product['id'], {'approve': True}, admin)
    check('管理员审核通过后商品上架', r.get('code') == 0 and r['data']['status'] == 1, r.get('message'))

    section('下单 → 支付 → 发货 → 收货 → 评价')
    r = call('POST', '/api/order', {
        'productId': product['id'], 'quantity': 1,
        'receiver': '小明', 'phone': '13800000004', 'region': '江苏省南京市', 'detail': '玄武区某某街 8 号',
        'remark': '冒烟测试'
    }, buyer)
    check('创建订单成功（待付款）', r.get('code') == 0 and r['data']['status'] == 0, r.get('message'))
    order = r['data']
    r = call('POST', '/api/order/%d/pay' % order['id'], {}, buyer)
    check('支付后进入待发货', r.get('code') == 0 and r['data']['status'] == 1, r.get('message'))
    r = call('POST', '/api/order/%d/ship' % order['id'], {'company': '顺丰速运', 'trackingNo': 'SF' + str(order['id'])}, seller)
    check('卖家发货后进入待收货', r.get('code') == 0 and r['data']['status'] == 2, r.get('message'))
    r = call('GET', '/api/logistics/%d' % order['id'], token=buyer)
    check('发货后生成物流记录', r.get('code') == 0 and r['data'].get('trackingNo'), r.get('message'))
    r = call('POST', '/api/order/%d/confirm' % order['id'], {}, buyer)
    check('确认收货后已完成', r.get('code') == 0 and r['data']['status'] == 3, r.get('message'))
    r = call('POST', '/api/product/reviews', {
        'orderId': order['id'], 'productId': product['id'], 'rating': 5, 'content': '成色与描述一致，发货很快。'
    }, buyer)
    check('已完成订单可评价', r.get('code') == 0, r.get('message'))

    section('售后流程与权限')
    r2 = call('POST', '/api/order', {
        'productId': product['id'], 'quantity': 1,
        'receiver': '小明', 'phone': '13800000004', 'region': '江苏省南京市', 'detail': '玄武区某某街 8 号'
    }, buyer)
    order2 = r2['data']
    call('POST', '/api/order/%d/pay' % order2['id'], {}, buyer)
    check('缺少图片不能申请售后', apply_case(buyer, order2['id'], images=()).get('code') == 400)
    check('空白原因不能申请售后', apply_case(buyer, order2['id'], reason='   ').get('code') == 400)
    check('拒绝无效图片', apply_case(buyer, order2['id'], images=(b'not an image',)).get('code') == 400)
    check('旧版仅文字申请不会写入工单', call('POST', '/api/aftersale',
          {'orderId': order2['id'], 'reason': '旧版'}, buyer).get('code') == 400)
    check('无效申请不改变订单状态', call('GET', '/api/order/%d' % order2['id'], token=buyer)['data']['status'] == 1)
    r = apply_case(buyer, order2['id'])
    check('已付款订单可申请售后', r.get('code') == 0, r.get('message'))
    if r.get('code') != 0:
        _write_html()
        return 1
    rid = r['data']['id']
    o = call('GET', '/api/order/%d' % order2['id'], token=buyer)
    check('申请售后后订单进入售后中', o['data']['status'] == 5)
    check('普通用户不能查看售后列表（403）', call('GET', '/api/aftersale/list', token=buyer).get('code') == 403)
    check('买家不能代替卖家确认退货（403）',
          call('POST', '/api/aftersale/%d/confirm-return' % rid, {}, buyer).get('code') == 403)
    r = call('GET', '/api/aftersale/list?status=0', token=kefu)
    check('客服可见待处理工单', r.get('code') == 0 and any(x['id'] == rid for x in r['data']))
    r = call('POST', '/api/aftersale/%d/judge' % rid, {'decision': 'reject', 'remark': '商品描述与实物一致'}, kefu)
    check('客服驳回售后', r.get('code') == 0, r.get('message'))
    o = call('GET', '/api/order/%d' % order2['id'], token=buyer)
    check('驳回后订单恢复待发货', o['data']['status'] == 1)

    section('聊天')
    r = call('POST', '/api/chat/sessions', {'otherUserId': seller_info['id'], 'productId': product['id']}, buyer)
    check('可发起会话', r.get('code') == 0, r.get('message'))
    sid = r['data']['id']
    call('POST', '/api/chat/sessions/%d/messages' % sid, {'content': '还在吗？'}, buyer)
    r = call('GET', '/api/chat/sessions/%d/messages' % sid, token=buyer)
    check('发送后可读取消息', r.get('code') == 0 and len(r['data']) >= 1)
    r = call('GET', '/api/chat/sessions', token=seller)
    check('对方会话列表可见', r.get('code') == 0 and any(s['id'] == sid for s in r['data']))

    section('售后凭证、客服取证与退货签收')
    other, other_info = login('seller02')
    r = apply_case(buyer, order['id'], images=(PNG_1PX, PNG_1PX))
    check('已完成订单可提交两张凭证', r.get('code') == 0 and r['data']['imageCount'] == 2, r.get('message'))
    case_id = r['data']['id']
    path = '/api/aftersale/%d' % case_id
    chat_path = '/api/chat/aftersale/%d/messages' % case_id
    check('拒绝重复申请', apply_case(buyer, order['id']).get('code') == 400)
    check('客服可查看工单和商品明细', call('GET', path, token=kefu)['data']['orderId'] == order['id']
          and call('GET', '/api/order/%d' % order['id'], token=kefu)['data']['items'][0]['productId'] == product['id'])
    check('客服和当事双方可以读取图片', all(read_proof(t, case_id, 1) is True for t in (buyer, seller, kefu)))
    check('无关用户不能读取工单和凭证', call('GET', path, token=other)['code'] == 403
          and read_proof(other, case_id, 0) == 403)
    call('POST', '/api/chat/sessions/%d/messages' % sid, {'content': '请发一下照片'}, seller)
    for data in [{'otherUserId': other_info['id'], 'productId': product['id']},
                 {'otherUserId': seller_info['id'], 'productId': product['id'] + 12345}]:
        unrelated = call('POST', '/api/chat/sessions', data, buyer)['data']['id']
        call('POST', '/api/chat/sessions/%d/messages' % unrelated, {'content': '无关记录'}, buyer)
    r = call('GET', chat_path, token=kefu)
    check('客服仅看到该交易双方的相关聊天', r.get('code') == 0 and
          [m['content'] for m in r['data']] == ['还在吗？', '请发一下照片'], r.get('message'))
    check('客服不能在原会话中发言', call('POST', '/api/chat/sessions/%d/messages' % sid,
          {'content': '测试'}, kefu)['code'] == 403)
    check('普通账号不能使用客服取证接口', call('GET', chat_path, token=buyer)['code'] == 403)
    check('未判定时不能寄回', call('POST', path + '/return-shipment', {'trackingNo': 'SF111'}, buyer)['code'] == 400)
    check('客服判定退货退款', call('POST', path + '/judge', {'decision': 'return'}, kefu)['data']['status'] == 2)
    check('已判定工单不能重复处理', call('POST', path + '/judge', {'decision': 'refund'}, kefu)['code'] == 400)
    check('买家寄出前卖家无法签收', call('POST', path + '/confirm-return', {}, seller)['code'] == 400)
    check('退货单号不能为空', call('POST', path + '/return-shipment', {'trackingNo': '  '}, buyer)['code'] == 400)
    no = {'trackingNo': 'SF-RETURN-' + str(case_id)}
    check('卖家不能代买家提交退货单号', call('POST', path + '/return-shipment', no, seller)['code'] == 403)
    r = call('POST', path + '/return-shipment', no, buyer)
    check('买家填写退货单号', r.get('code') == 0 and r['data']['returnTrackingNo'] == no['trackingNo'])
    check('重复提交不能覆盖单号', call('POST', path + '/return-shipment', {'trackingNo': 'OTHER'}, buyer)['code'] == 400)
    r = call('GET', '/api/aftersale/seller', token=seller)
    check('卖家售后列表可见本单单号', any(a['id'] == case_id and a['returnTrackingNo'] == no['trackingNo'] for a in r['data']))
    check('其他卖家列表不包含本单', all(a['id'] != case_id for a in call('GET', '/api/aftersale/seller', token=other)['data']))
    check('买家、其他商家和平台人员不能代签收', all(call('POST', path + '/confirm-return', {}, t)['code'] == 403
          for t in (buyer, other, kefu, admin)))
    o = call('GET', '/api/order/%d' % order['id'], token=buyer)['data']
    check('签收前订单售后中且尚未退款', o['status'] == 5 and o['payment']['status'] == 1)
    r = call('POST', path + '/confirm-return', {}, seller)
    check('卖家确认退货并退款', r.get('code') == 0 and r['data']['status'] == 1 and r['data']['receivedAt'], r.get('message'))
    o = call('GET', '/api/order/%d' % order['id'], token=buyer)['data']
    check('签收后订单与支付记录均为已退款', o['status'] == 6 and o['payment']['status'] == 3)
    check('不能重复签收', call('POST', path + '/confirm-return', {}, seller)['code'] == 400)
    check('买家可查退货及签收时间', all(call('GET', path, token=buyer)['data'][f] for f in ('returnedAt', 'receivedAt')))
    new_id = apply_case(buyer, order2['id'])['data']['id']
    r = call('POST', '/api/aftersale/%d/judge' % new_id, {'decision': 'refund'}, kefu)
    check('驳回后重新申请仅退款，无需寄回', r.get('code') == 0 and r['data']['status'] == 1
          and call('GET', '/api/order/%d' % order2['id'], token=buyer)['data']['status'] == 6)

    section('管理员能力')
    admin, _ = login('admin')
    r = call('GET', '/api/admin/product/pending', token=admin)
    check('管理员可查待审核商品', r.get('code') == 0, r.get('message'))
    r = call('GET', '/api/admin/seller/applications?status=0', token=admin)
    check('管理员可查企业卖家申请', r.get('code') == 0, r.get('message'))
    r = call('GET', '/api/admin/users', token=admin)
    check('管理员可查用户列表', r.get('code') == 0 and len(r['data']) >= 5)
    check('客服不能进入管理端', call('GET', '/api/admin/users', token=kefu).get('code') == 403)

    print('\n共 %d 项检查，失败 %d 项' % (CHECKS, len(FAILS)))
    if FAILS:
        print('失败项：' + '、'.join(FAILS))
        _write_html()
        return 1
    print('全部通过')
    _write_html()
    return 0


def _write_html():
    """把结果交给 scripts/smoke_html.py 生成可视化报告（无第三方依赖）。"""
    if not HTML_OUT:
        return
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import smoke_html
    smoke_html.write(HTML_OUT, BASE, RESULTS, FAILS, CHECKS, START_TS)


if __name__ == '__main__':
    sys.exit(main())
