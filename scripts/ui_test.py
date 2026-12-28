# -*- coding: utf-8 -*-
"""Playwright UI 全流程验证 + 截图（需要后端 8080 与前端 5173 已启动，数据库为初始种子数据）"""
import os
import sys
from playwright.sync_api import sync_playwright

BASE = 'http://127.0.0.1:5173/#'
OUT = r'docs/screenshots'
os.makedirs(OUT, exist_ok=True)
errors = []
steps = []


def shot(page, name):
    page.wait_for_timeout(450)
    page.screenshot(path=os.path.join(OUT, name))


def wait_flash(page):
    page.wait_for_selector('.alert.success', timeout=8000)
    page.wait_for_timeout(300)


def login(page, username, password):
    page.goto(BASE + '/login')
    page.wait_for_selector('.auth-card')
    page.fill('input[autocomplete=username]', username)
    page.fill('input[type=password]', password)
    page.click('button:has-text("登 录")')
    page.wait_for_url('**/reservations', timeout=8000)
    page.wait_for_selector('table.table tbody tr')


def logout(page):
    page.click('button:has-text("退出登录")')
    page.wait_for_url('**/login', timeout=8000)


with sync_playwright() as p:
    browser = p.chromium.launch(channel='msedge', headless=True)
    ctx = browser.new_context(viewport={'width': 1440, 'height': 900})
    page = ctx.new_page()
    page.on('pageerror', lambda e: errors.append('pageerror: ' + str(e)))
    page.on('console', lambda m: errors.append('console: ' + m.text) if m.type == 'error' else None)
    page.on('dialog', lambda d: d.accept())

    # 1 登录页 / 注册页
    page.goto(BASE + '/login')
    page.wait_for_selector('.auth-card')
    shot(page, '01_login.png')
    page.click('text=立即注册')
    page.wait_for_selector('text=新用户注册')
    shot(page, '02_register.png')

    # 2 学生：列表 + 提交预约
    login(page, 'student', 'student123')
    shot(page, '03_student_reservations.png')
    page.click('button:has-text("提交预约")')
    page.wait_for_selector('.modal')
    page.wait_for_timeout(600)
    page.select_option('.modal select', '6')
    page.fill('.modal input[type=datetime-local] >> nth=0', '2027-02-10T09:00')
    page.fill('.modal input[type=datetime-local] >> nth=1', '2027-02-10T11:00')
    page.fill('.modal textarea', '嵌入式课程设计实验')
    shot(page, '04_student_create_modal.png')
    page.click('.modal button:has-text("提交申请")')
    wait_flash(page)
    steps.append('学生提交预约成功')
    shot(page, '05_student_created.png')
    logout(page)

    # 3 老师：审核通过
    login(page, 'teacher', 'teacher123')
    page.wait_for_timeout(300)
    shot(page, '06_teacher_reservations.png')
    first_row = page.locator('table.table tbody tr').first
    first_row.locator('button:has-text("通过")').click()
    page.wait_for_selector('.modal')
    page.fill('.modal textarea', '同意，请按时使用')
    shot(page, '07_teacher_audit_modal.png')
    page.click('.modal button:has-text("确定通过")')
    wait_flash(page)
    steps.append('老师审核通过')
    shot(page, '08_teacher_audited.png')
    logout(page)

    # 4 设备管理员：领用、归还、设备管理、实验室
    login(page, 'keeper', 'keeper123')
    page.wait_for_timeout(300)
    first_row = page.locator('table.table tbody tr').first
    first_row.locator('button:has-text("领用")').click()
    wait_flash(page)
    steps.append('设备管理员办理领用')
    shot(page, '09_keeper_use.png')
    first_row = page.locator('table.table tbody tr').first
    first_row.locator('button:has-text("归还")').click()
    wait_flash(page)
    steps.append('设备管理员办理归还')
    shot(page, '10_keeper_complete.png')
    page.click('a:has-text("设备管理")')
    page.wait_for_selector('table.table tbody tr')
    page.wait_for_timeout(500)
    shot(page, '11_equipments.png')
    page.click('a:has-text("实验室管理")')
    page.wait_for_selector('table.table tbody tr')
    page.wait_for_timeout(500)
    shot(page, '12_labs.png')
    logout(page)

    # 5 超级管理员：用户、角色、权限
    login(page, 'admin', 'admin123')
    page.click('a:has-text("用户管理")')
    page.wait_for_selector('table.table tbody tr')
    page.wait_for_timeout(500)
    shot(page, '13_users.png')
    page.locator('table.table tbody tr').nth(3).locator('button:has-text("分配角色")').click()
    page.wait_for_selector('.modal')
    page.wait_for_timeout(400)
    shot(page, '14_user_roles_modal.png')
    page.click('.modal button:has-text("取消")')
    page.click('a:has-text("角色管理")')
    page.wait_for_selector('table.table tbody tr')
    page.wait_for_timeout(500)
    shot(page, '15_roles.png')
    page.locator('table.table tbody tr', has_text='STUDENT').locator('button:has-text("分配权限")').click()
    page.wait_for_selector('.modal')
    page.wait_for_timeout(400)
    shot(page, '16_role_perms_modal.png')
    page.click('.modal button:has-text("取消")')
    page.click('a:has-text("我的权限")')
    page.wait_for_timeout(500)
    shot(page, '17_admin_profile.png')
    logout(page)

    # 6 学生视角的权限页
    login(page, 'student', 'student123')
    page.click('a:has-text("我的权限")')
    page.wait_for_timeout(500)
    shot(page, '18_student_profile.png')

    # 7 Swagger 文档
    sp = ctx.new_page()
    sp.on('pageerror', lambda e: errors.append('swagger pageerror: ' + str(e)))
    sp.goto('http://127.0.0.1:8080/swagger-ui.html')
    sp.wait_for_selector('.swagger-ui', timeout=15000)
    sp.wait_for_timeout(2500)
    sp.screenshot(path=os.path.join(OUT, '19_swagger.png'))

    browser.close()

real_errors = [e for e in errors if 'favicon' not in e.lower()]
print('steps:', steps)
print('errors:', len(real_errors))
for e in real_errors[:20]:
    print('  ', e)
if real_errors:
    sys.exit(1)
