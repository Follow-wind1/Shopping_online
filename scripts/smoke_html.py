# -*- coding: utf-8 -*-
"""把冒烟结果写成单文件 HTML（内联样式，双击即可在浏览器打开）。"""
import html
import os
import time

TEMPLATE = """<!doctype html>
<html lang="zh-CN"><meta charset="utf-8">
<title>接口自动化冒烟报告</title>
<style>
 body{margin:0;background:#f4f6f8;font:15px/1.6 "Microsoft YaHei",system-ui,sans-serif;color:#1f2329}
 .wrap{max-width:1000px;margin:0 auto;padding:28px 20px 60px}
 h1{font-size:26px;margin:0 0 6px}
 .sub{color:#646a73;font-size:13px}
 .cards{display:flex;gap:14px;margin:22px 0}
 .card{flex:1;background:#fff;border-radius:12px;padding:16px 18px;box-shadow:0 1px 3px rgba(0,0,0,.06)}
 .card .k{font-size:13px;color:#646a73}
 .card .v{font-size:26px;font-weight:700;margin-top:4px}
 .banner{border-radius:12px;padding:16px 18px;color:#fff;font-size:20px;font-weight:700;margin:6px 0 18px}
 table{width:100%;border-collapse:collapse;background:#fff;border-radius:12px;overflow:hidden;
       box-shadow:0 1px 3px rgba(0,0,0,.06)}
 td{padding:10px 14px;border-bottom:1px solid #eef0f3;font-size:14px;vertical-align:top}
 tr.group td{background:#eef4ff;font-weight:700}
 .gp{float:right;color:#3370ff;font-weight:400;font-size:13px}
 .pill{display:inline-block;min-width:52px;text-align:center;border-radius:20px;padding:2px 8px;
       font-size:12px;font-weight:700;color:#fff}
 .pill.pass{background:#18a058}.pill.fail{background:#d03050}
 .s{width:76px}.d{color:#d03050;font-size:13px}
 .tip{margin-top:22px;color:#646a73;font-size:13px}
 code{background:#eef0f3;padding:1px 6px;border-radius:4px}
</style>
<div class="wrap">
 <h1>接口自动化冒烟测试报告</h1>
 <div class="sub">执行时间 @@WHEN@@ ｜ 环境 @@BASE@@ ｜ 耗时 @@COST@@ s ｜ 脚本 scripts/smoke.py</div>
 <div class="banner" style="background:@@COLOR@@">@@BANNER@@</div>
 <div class="cards">
  <div class="card"><div class="k">断言总数</div><div class="v">@@TOTAL@@</div></div>
  <div class="card"><div class="k">通过</div><div class="v" style="color:#18a058">@@PASSED@@</div></div>
  <div class="card"><div class="k">失败</div><div class="v" style="color:#d03050">@@FAILED@@</div></div>
  <div class="card"><div class="k">通过率</div><div class="v" style="color:@@COLOR@@">@@RATE@@%</div></div>
 </div>
 <table><tbody>
@@ROWS@@
 </tbody></table>
 <div class="tip">演示提示：本页即全部断言结果，可与其他窗口对照讲解；
 重新执行 scripts/run-test.bat 会覆盖本文件。</div>
</div></html>
"""


def write(out_path, base, results, fails, checks, start_ts):
    """results: [(group, name, ok, detail)]"""
    cost = time.time() - start_ts
    passed = checks - len(fails)
    rate = 100.0 * passed / checks if checks else 0.0
    ok_all = not fails
    color = '#18a058' if ok_all else '#d03050'

    groups = []
    for g, _n, _ok, _d in results:
        if g not in groups:
            groups.append(g)

    rows = []
    for g in groups:
        items = [r for r in results if r[0] == g]
        gp = sum(1 for r in items if r[2])
        rows.append('  <tr class="group"><td colspan="3">%s'
                    '<span class="gp">%d / %d</span></td></tr>'
                    % (html.escape(g), gp, len(items)))
        for _g, name, ok, detail in items:
            rows.append('  <tr><td class="s"><span class="pill %s">%s</span></td>'
                        '<td>%s</td><td class="d">%s</td></tr>'
                        % ('pass' if ok else 'fail',
                           'PASS' if ok else 'FAIL',
                           html.escape(name), html.escape(detail)))

    doc = TEMPLATE
    doc = doc.replace('@@WHEN@@', time.strftime('%Y-%m-%d %H:%M:%S'))
    doc = doc.replace('@@BASE@@', html.escape(base))
    doc = doc.replace('@@COST@@', '%.1f' % cost)
    doc = doc.replace('@@COLOR@@', color)
    doc = doc.replace('@@BANNER@@', ('全部 %d 项断言通过' % checks) if ok_all
                      else ('有 %d 项断言失败，见下表' % len(fails)))
    doc = doc.replace('@@TOTAL@@', str(checks))
    doc = doc.replace('@@PASSED@@', str(passed))
    doc = doc.replace('@@FAILED@@', str(len(fails)))
    doc = doc.replace('@@RATE@@', '%.1f' % rate)
    doc = doc.replace('@@ROWS@@', chr(10).join(rows))

    os.makedirs(os.path.dirname(os.path.abspath(out_path)), exist_ok=True)
    with open(out_path, 'w', encoding='utf-8') as fp:
        fp.write(doc)
    print('可视化报告已生成：%s' % os.path.abspath(out_path))
