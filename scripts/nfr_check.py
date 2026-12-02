#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""非功能需求核对脚本：响应时间、并发下单不超卖、健康检查。

用法：python scripts/nfr_check.py [BASE_URL]
输出各指标的实测值，便于填入实验报告的“非功能需求核对”一节。
"""
import json
import statistics
import sys
import threading
import time
import urllib.error
import urllib.request

BASE = sys.argv[1] if len(sys.argv) > 1 else 'http://127.0.0.1:8080'
PASSWORD = '123456'


def call(method, path, body=None, token=None, timeout=30):
    data = json.dumps(body, ensure_ascii=False).encode('utf-8') if body is not None else None
    req = urllib.request.Request(BASE + path, data=data, method=method)
    req.add_header('Content-Type', 'application/json; charset=utf-8')
    if token:
        req.add_header('Authorization', 'Bearer ' + token)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            return json.loads(resp.read().decode('utf-8'))
    except urllib.error.HTTPError as e:
        return {'code': e.code, 'message': 'HTTP %d' % e.code}


def login(user):
    r = call('POST', '/api/user/auth/login', {'username': user, 'password': PASSWORD})
    return r['data']['token'], r['data']['user']


def pct(values, p):
    if not values:
        return 0.0
    values = sorted(values)
    k = max(0, min(len(values) - 1, int(round((p / 100.0) * len(values) + 0.5)) - 1))
    return values[k]


def timeit(fn, rounds):
    xs = []
    for _ in range(rounds):
        t0 = time.perf_counter()
        fn()
        xs.append((time.perf_counter() - t0) * 1000)
    return xs


def main():
    buyer, buyer_info = login('buyer01')
    seller, seller_info = login('seller01')
    admin, _ = login('admin')

    print('== 1. 响应时间（毫秒，20 次采样）==')
    list_ms = timeit(lambda: call('GET', '/api/product/list?page=0&size=10'), 20)
    detail_ms = timeit(lambda: call('GET', '/api/product/detail/1'), 20)
    search_ms = timeit(lambda: call('GET', '/api/product/list?keyword=%E6%95%B0%E7%A0%81'), 20)
    for name, xs in (('商品列表', list_ms), ('商品详情', detail_ms), ('关键字搜索', search_ms)):
        print('  %s：平均 %.1f，P95 %.1f，最大 %.1f' % (name, statistics.mean(xs), pct(xs, 95), max(xs)))

    # 创建一个库存充足的商品用于下单耗时测量
    r = call('POST', '/api/product', {
        'title': 'NFR 计时商品 %d' % int(time.time()), 'description': '非功能需求核对用',
        'category': '数码', 'price': 10.00, 'itemCondition': 3, 'type': 1, 'stock': 50, 'coverUrl': ''
    }, seller)
    product = r['data']
    call('POST', '/api/admin/product/%d/audit' % product['id'], {'approve': True}, admin)

    create_ms = []
    pay_ms = []
    for _ in range(10):
        t0 = time.perf_counter()
        r = call('POST', '/api/order', {
            'productId': product['id'], 'quantity': 1, 'receiver': '小明',
            'phone': '13800000004', 'region': '江苏省南京市', 'detail': '玄武区某某街 8 号'
        }, buyer)
        create_ms.append((time.perf_counter() - t0) * 1000)
        oid = r['data']['id']
        t0 = time.perf_counter()
        call('POST', '/api/order/%d/pay' % oid, {}, buyer)
        pay_ms.append((time.perf_counter() - t0) * 1000)
    print('  创建订单：平均 %.1f，P95 %.1f，最大 %.1f' % (statistics.mean(create_ms), pct(create_ms, 95), max(create_ms)))
    print('  支付订单：平均 %.1f，P95 %.1f，最大 %.1f' % (statistics.mean(pay_ms), pct(pay_ms, 95), max(pay_ms)))

    print('\n== 2. 并发下单不超卖（库存 1，30 个并发请求）==')
    r = call('POST', '/api/product', {
        'title': 'NFR 并发商品 %d' % int(time.time()), 'description': '库存 1，验证不超卖',
        'category': '数码', 'price': 5.00, 'itemCondition': 2, 'type': 1, 'stock': 1, 'coverUrl': ''
    }, seller)
    p2 = r['data']
    call('POST', '/api/admin/product/%d/audit' % p2['id'], {'approve': True}, admin)

    results = []
    lock = threading.Lock()
    barrier = threading.Barrier(30)

    def worker():
        barrier.wait()
        rr = call('POST', '/api/order', {
            'productId': p2['id'], 'quantity': 1, 'receiver': '小明',
            'phone': '13800000004', 'region': '江苏省南京市', 'detail': '玄武区某某街 8 号'
        }, buyer)
        with lock:
            results.append(rr.get('code'))

    threads = [threading.Thread(target=worker) for _ in range(30)]
    t0 = time.perf_counter()
    for t in threads:
        t.start()
    for t in threads:
        t.join()
    elapsed = (time.perf_counter() - t0) * 1000
    ok = sum(1 for c in results if c == 0)
    fail = len(results) - ok
    detail = call('GET', '/api/product/detail/%d' % p2['id'])
    print('  成功下单 %d 单，失败 %d 单，耗时 %.0f ms' % (ok, fail, elapsed))
    print('  商品最终状态：%s，剩余库存 %s' % (detail['data']['product']['statusName'],
                                       detail['data']['product']['stock']))
    print('  结论：%s' % ('不超卖，通过' if ok == 1 else '存在超卖，未通过'))

    print('\n== 3. 服务健康检查 ==')
    ports = [('user-service', 8081, '/api/user/health'), ('product-service', 8082, '/api/product/health'),
             ('order-service', 8083, '/api/order/health'), ('payment-service', 8084, '/api/payment/health'),
             ('logistics-service', 8085, '/api/logistics/health'), ('aftersale-service', 8086, '/api/aftersale/health'),
             ('chat-service', 8087, '/api/chat/health')]
    for name, port, path in ports:
        url = 'http://127.0.0.1:%d%s' % (port, path)
        try:
            with urllib.request.urlopen(url, timeout=5) as resp:
                body = json.loads(resp.read().decode('utf-8'))
            state = body.get('data', {}).get('status', '?')
        except Exception as e:  # noqa: BLE001
            state = 'DOWN(%s)' % type(e).__name__
        print('  %-20s %s' % (name, state))
    try:
        with urllib.request.urlopen('http://127.0.0.1:8080/api/product/health', timeout=5) as resp:
            gw = json.loads(resp.read().decode('utf-8'))
        print('  %-20s %s' % ('gateway(转发)', gw.get('data', {}).get('status', '?')))
    except Exception as e:  # noqa: BLE001
        print('  %-20s DOWN(%s)' % ('gateway(转发)', type(e).__name__))

    print('\n== 4. 账号与数据说明 ==')
    print('  买家 %s(id=%d) 卖家 %s(id=%d)' % (buyer_info['username'], buyer_info['id'],
                                          seller_info['username'], seller_info['id']))
    return 0


if __name__ == '__main__':
    sys.exit(main())
