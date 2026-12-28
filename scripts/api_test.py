# -*- coding: utf-8 -*-
"""接口全链路自测脚本：python scripts/api_test.py （后端已启动、数据库为初始种子数据时运行）"""
import sys
import time
import requests

BASE = "http://localhost:8080"
results = []
failures = []


def check(name, cond, detail=""):
    results.append((name, bool(cond), detail))
    if not cond:
        failures.append((name, detail))
    print(("PASS " if cond else "FAIL ") + name + ((" | " + str(detail)) if detail else ""))


def call(method, path, token=None, body=None):
    headers = {}
    if token:
        headers["Authorization"] = "Bearer " + token
    r = requests.request(method, BASE + path, headers=headers, json=body, timeout=20)
    try:
        data = r.json()
    except Exception:
        data = {"_raw": r.text}
    return r.status_code, data


def login(username, password):
    code, data = call("POST", "/api/auth/login", body={"username": username, "password": password})
    token = data.get("data", {}).get("token") if code == 200 else None
    return code, data, token


def main():
    suffix = str(int(time.time()))[-6:]

    # ---------- 1. 认证：注册 ----------
    new_user = "stu_" + suffix
    code, data = call("POST", "/api/auth/register", body={"username": new_user, "password": "abc12345", "nickname": "测试学生"})
    check("注册成功并默认分配 STUDENT 角色", code == 200 and data["data"]["username"] == new_user, (code, data))
    code, data = call("POST", "/api/auth/register", body={"username": new_user, "password": "abc12345"})
    check("重复用户名注册返回 409", code == 409 and "已存在" in data["message"], (code, data))
    code, data = call("POST", "/api/auth/register", body={"username": "u_" + suffix, "password": "abcdef"})
    check("密码不含数字被后端校验拦截（400）", code == 400, (code, data))
    code, data = call("POST", "/api/auth/register", body={"username": "u_" + suffix, "password": "123"})
    check("密码长度不足被后端校验拦截（400）", code == 400, (code, data))
    code, data = call("POST", "/api/auth/register", body={"username": "ab", "password": "abc12345"})
    check("用户名格式非法被拦截（400）", code == 400, (code, data))
    check("注册返回不含密码字段", "password" not in str(data))

    code, data, t_new = login(new_user, "abc12345")
    check("新注册用户可登录", code == 200 and t_new is not None)
    code, data = call("GET", "/api/auth/me", token=t_new)
    check("新用户 /me 只有 STUDENT 角色", code == 200 and data["data"]["roles"] == ["STUDENT"], data)
    new_user_id = data["data"]["id"]

    # ---------- 2. 认证：登录 / 退出 ----------
    code, data = call("POST", "/api/auth/login", body={"username": "admin", "password": "wrongpass1"})
    check("密码错误返回 401 且提示统一", code == 401 and data["message"] == "用户名或密码错误", (code, data))
    code, data = call("POST", "/api/auth/login", body={"username": "no_such_user", "password": "wrongpass1"})
    check("用户不存在返回相同提示", code == 401 and data["message"] == "用户名或密码错误", (code, data))

    code, data, t_admin = login("admin", "admin123")
    check("admin 登录成功（SUPER_ADMIN）", code == 200 and "SUPER_ADMIN" in data["data"]["user"]["roles"], code)
    code, data, t_teacher = login("teacher", "teacher123")
    check("teacher 登录成功（LAB_TEACHER）", code == 200 and data["data"]["user"]["roles"] == ["LAB_TEACHER"], code)
    code, data, t_keeper = login("keeper", "keeper123")
    check("keeper 登录成功（EQUIPMENT_ADMIN）", code == 200 and data["data"]["user"]["roles"] == ["EQUIPMENT_ADMIN"], code)
    code, data, t_student = login("student", "student123")
    check("student 登录成功（STUDENT）", code == 200 and data["data"]["user"]["roles"] == ["STUDENT"], code)
    code, data, t_student2 = login("student2", "student123")
    check("student2 登录成功（STUDENT）", code == 200, code)
    code, data = call("GET", "/api/auth/me", token=t_student)
    check("student /me 返回角色和权限列表", code == 200 and len(data["data"]["permissions"]) == 10, data["data"].get("roles"))

    code, data = call("GET", "/api/reservations")
    check("未携带 Token 访问返回 401", code == 401)
    code, data = call("GET", "/api/reservations", token="invalid.token.value")
    check("非法 Token 访问返回 401", code == 401)

    code, data = call("POST", "/api/auth/logout", token=t_student2)
    check("student2 退出登录成功", code == 200, (code, data))
    code, data = call("GET", "/api/auth/me", token=t_student2)
    check("退出后旧 Token 调用接口返回 401", code == 401, (code, data))
    code, data, t_student2 = login("student2", "student123")
    check("退出后可重新登录并获得新 Token", code == 200 and t_student2 is not None)

    # ---------- 3. RBAC：无权限返回 403 ----------
    code, data = call("GET", "/api/users", token=t_student)
    check("学生访问用户管理接口返回 403", code == 403, (code, data))
    code, data = call("POST", "/api/reservations/1/audit", token=t_student, body={"approved": True})
    check("学生调用审核接口返回 403", code == 403, (code, data))
    code, data = call("POST", "/api/labs", token=t_student, body={"name": "X", "location": "Y", "capacity": 10})
    check("学生新增实验室返回 403", code == 403, (code, data))
    code, data = call("DELETE", "/api/equipments/1", token=t_student)
    check("学生删除设备返回 403", code == 403, (code, data))
    code, data = call("GET", "/api/users", token=t_teacher)
    check("老师访问用户管理接口返回 403", code == 403, (code, data))
    code, data = call("POST", "/api/reservations/2/use", token=t_teacher)
    check("老师办理领用返回 403（无 reservation:use）", code == 403, (code, data))
    code, data = call("POST", "/api/equipments", token=t_teacher, body={"labId": 1, "code": "X-1", "name": "X"})
    check("老师新增设备返回 403", code == 403, (code, data))
    code, data = call("DELETE", "/api/reservations/1", token=t_keeper)
    check("设备管理员删除他人预约单返回 403", code == 403, (code, data))

    # ---------- 4. 数据归属（防水平越权） ----------
    code, data = call("GET", "/api/reservations/5", token=t_student)
    check("学生查看他人预约单详情返回 403", code == 403, (code, data))
    code, data = call("PUT", "/api/reservations/5", token=t_student,
                      body={"equipmentId": 1, "startTime": "2027-03-01 09:00:00", "endTime": "2027-03-01 11:00:00", "purpose": "越权测试"})
    check("学生修改他人预约单返回 403", code == 403, (code, data))
    code, data = call("POST", "/api/reservations/5/cancel", token=t_student)
    check("学生取消他人预约单返回 403", code == 403, (code, data))
    code, data = call("DELETE", "/api/reservations/5", token=t_student)
    check("学生删除他人预约单返回 403", code == 403, (code, data))
    code, data = call("GET", "/api/reservations", token=t_student)
    ids = [r["id"] for r in data["data"]["records"]]
    check("学生列表只能看到自己的预约单", code == 200 and 5 not in ids and all(r["userId"] == 4 for r in data["data"]["records"]), ids)

    # ---------- 5. 业务：分页与筛选 ----------
    code, data = call("GET", "/api/reservations?page=0&size=2", token=t_teacher)
    d = data.get("data", {})
    check("预约单分页：size=2 返回 2 条且 total=5", code == 200 and len(d.get("records", [])) == 2 and d.get("total") == 5, d.get("total"))
    code, data = call("GET", "/api/reservations?status=APPROVED", token=t_teacher)
    check("预约单按状态筛选 APPROVED", code == 200 and all(r["status"] == "APPROVED" for r in data["data"]["records"]) and data["data"]["total"] >= 1, data["data"]["total"])
    code, data = call("GET", "/api/reservations?keyword=GPU", token=t_teacher)
    check("预约单关键字搜索（设备名称 GPU）", code == 200 and data["data"]["total"] >= 1, data["data"]["total"])
    code, data = call("GET", "/api/equipments?labId=1&status=AVAILABLE&page=0&size=10", token=t_student)
    check("设备按实验室+状态筛选并分页", code == 200 and all(r["labId"] == 1 and r["status"] == "AVAILABLE" for r in data["data"]["records"]) and data["data"]["total"] == 2, data["data"]["total"])
    code, data = call("GET", "/api/equipments?keyword=EQ-EMB&page=0&size=1", token=t_student)
    check("设备关键字搜索+分页 size=1", code == 200 and len(data["data"]["records"]) == 1 and data["data"]["total"] == 2, data["data"]["total"])
    code, data = call("GET", "/api/users?keyword=student&status=1", token=t_admin)
    check("用户分页关键字+状态筛选", code == 200 and data["data"]["total"] >= 2 and data["data"]["page"] == 0, data["data"]["total"])

    # ---------- 6. 跨角色状态流转 ----------
    code, data = call("POST", "/api/reservations", token=t_student,
                      body={"equipmentId": 5, "startTime": "2027-02-01 09:00:00", "endTime": "2027-02-01 11:00:00", "purpose": "自动测试预约"})
    check("学生提交预约成功（PENDING）", code == 200 and data["data"]["status"] == "PENDING", (code, data))
    rid = data["data"]["id"]

    code, data = call("POST", "/api/reservations", token=t_student,
                      body={"equipmentId": 5, "startTime": "2027-02-01 10:00:00", "endTime": "2027-02-01 12:00:00", "purpose": "时间冲突"})
    check("同一设备时间重叠的预约被拒绝（409）", code == 409, (code, data))
    code, data = call("POST", "/api/reservations", token=t_student,
                      body={"equipmentId": 5, "startTime": "2027-02-01 12:00:00", "endTime": "2027-02-01 09:00:00", "purpose": "时间倒挂"})
    check("结束时间早于开始时间被拒绝（400）", code == 400, (code, data))
    code, data = call("POST", "/api/reservations", token=t_student,
                      body={"equipmentId": 5, "startTime": "2020-01-01 09:00:00", "endTime": "2020-01-01 11:00:00", "purpose": "过去时间"})
    check("开始时间早于当前时间被拒绝（400）", code == 400, (code, data))
    code, data = call("POST", "/api/reservations", token=t_student, body={"equipmentId": 7, "startTime": "2027-02-02 09:00:00", "endTime": "2027-02-02 11:00:00", "purpose": "维修设备"})
    check("维修中的设备不可预约（409）", code == 409, (code, data))
    code, data = call("POST", "/api/reservations", token=t_keeper, body={})
    check("参数校验：空请求体返回 400", code == 400, (code, data))

    code, data = call("PUT", "/api/reservations/" + str(rid), token=t_student,
                      body={"equipmentId": 5, "startTime": "2027-02-01 14:00:00", "endTime": "2027-02-01 16:00:00", "purpose": "自动测试预约（已修改）"})
    check("学生修改本人待审核预约成功", code == 200 and data["data"]["purpose"].endswith("已修改）"), (code, data))

    code, data = call("POST", "/api/reservations/" + str(rid) + "/use", token=t_keeper)
    check("非法跳转：PENDING 直接领用被拒绝（409）", code == 409, (code, data))
    code, data = call("POST", "/api/reservations/" + str(rid) + "/complete", token=t_keeper)
    check("非法跳转：PENDING 直接归还被拒绝（409）", code == 409, (code, data))
    code, data = call("POST", "/api/reservations/" + str(rid) + "/audit", token=t_keeper, body={"approved": True})
    check("设备管理员无权审核（403）", code == 403, (code, data))

    code, data = call("POST", "/api/reservations/" + str(rid) + "/audit", token=t_teacher, body={"approved": True, "comment": "同意使用"})
    check("老师审核通过（PENDING → APPROVED）", code == 200 and data["data"]["status"] == "APPROVED" and data["data"]["reviewerName"] == "王老师", (code, data))
    code, data = call("POST", "/api/reservations/" + str(rid) + "/audit", token=t_teacher, body={"approved": True})
    check("重复审核被拒绝（409）", code == 409, (code, data))
    code, data = call("PUT", "/api/reservations/" + str(rid), token=t_student,
                      body={"equipmentId": 5, "startTime": "2027-02-01 14:00:00", "endTime": "2027-02-01 16:00:00", "purpose": "已通过后修改"})
    check("已通过的预约单不允许再修改（409）", code == 409, (code, data))
    code, data = call("DELETE", "/api/reservations/" + str(rid), token=t_student)
    check("已通过的预约单不允许删除（409）", code == 409, (code, data))

    code, data = call("POST", "/api/reservations/" + str(rid) + "/complete", token=t_keeper)
    check("非法跳转：APPROVED 直接归还被拒绝（409）", code == 409, (code, data))
    code, data = call("POST", "/api/reservations/" + str(rid) + "/use", token=t_keeper)
    check("设备管理员办理领用（APPROVED → IN_USE）", code == 200 and data["data"]["status"] == "IN_USE", (code, data))
    code, data = call("GET", "/api/equipments/5", token=t_keeper)
    check("领用后设备状态变为 IN_USE", code == 200 and data["data"]["status"] == "IN_USE", data["data"]["status"])
    code, data = call("POST", "/api/reservations/" + str(rid) + "/cancel", token=t_student)
    check("使用中的预约单不允许取消（409）", code == 409, (code, data))
    code, data = call("POST", "/api/reservations/" + str(rid) + "/complete", token=t_keeper)
    check("设备管理员办理归还（IN_USE → COMPLETED）", code == 200 and data["data"]["status"] == "COMPLETED", (code, data))
    code, data = call("GET", "/api/equipments/5", token=t_keeper)
    check("归还后设备状态恢复 AVAILABLE", code == 200 and data["data"]["status"] == "AVAILABLE", data["data"]["status"])
    code, data = call("POST", "/api/reservations/" + str(rid) + "/cancel", token=t_student)
    check("已完成的预约单不允许取消（409）", code == 409, (code, data))

    # 取消流程
    code, data = call("POST", "/api/reservations", token=t_student,
                      body={"equipmentId": 6, "startTime": "2027-02-03 09:00:00", "endTime": "2027-02-03 11:00:00", "purpose": "待取消预约"})
    rid2 = data["data"]["id"]
    code, data = call("POST", "/api/reservations/" + str(rid2) + "/cancel", token=t_student)
    check("学生取消本人待审核预约（PENDING → CANCELLED）", code == 200 and data["data"]["status"] == "CANCELLED", (code, data))
    code, data = call("POST", "/api/reservations/" + str(rid2) + "/audit", token=t_teacher, body={"approved": True})
    check("已取消的预约单不允许审核（409）", code == 409, (code, data))

    # 驳回流程 + 删除
    code, data = call("POST", "/api/reservations", token=t_student,
                      body={"equipmentId": 6, "startTime": "2027-02-04 09:00:00", "endTime": "2027-02-04 11:00:00", "purpose": "待驳回预约"})
    rid3 = data["data"]["id"]
    code, data = call("POST", "/api/reservations/" + str(rid3) + "/audit", token=t_teacher, body={"approved": False, "comment": "时间不合适"})
    check("老师驳回预约（PENDING → REJECTED）", code == 200 and data["data"]["status"] == "REJECTED", (code, data))
    code, data = call("DELETE", "/api/reservations/" + str(rid3), token=t_student)
    check("已驳回的预约单不允许删除（409）", code == 409, (code, data))

    code, data = call("POST", "/api/reservations", token=t_student,
                      body={"equipmentId": 6, "startTime": "2027-02-05 09:00:00", "endTime": "2027-02-05 11:00:00", "purpose": "待删除预约"})
    rid4 = data["data"]["id"]
    code, data = call("DELETE", "/api/reservations/" + str(rid4), token=t_student)
    check("学生删除本人待审核预约成功", code == 200, (code, data))
    code, data = call("GET", "/api/reservations/" + str(rid4), token=t_student)
    check("删除后预约单不存在（404）", code == 404, (code, data))

    # ---------- 7. RBAC 管理接口 + 权限即时生效 ----------
    code, data = call("POST", "/api/labs", token=t_student, body={"name": "测试实验室" + suffix, "location": "实训楼C101", "capacity": 20, "description": "越权"})
    check("修改权限前学生新增实验室 403", code == 403, (code, data))
    code, data = call("GET", "/api/roles?keyword=STUDENT", token=t_admin)
    student_role = data["data"]["records"][0]
    perm_ids = [p["id"] for p in student_role["permissions"]]
    all_perms = call("GET", "/api/permissions", token=t_admin)[1]["data"]
    lab_create_id = [p["id"] for p in all_perms if p["code"] == "lab:create"][0]

    code, data = call("PUT", "/api/roles/" + str(student_role["id"]) + "/permissions", token=t_admin, body={"permissionIds": perm_ids + [lab_create_id]})
    check("管理员给 STUDENT 角色增加 lab:create 权限", code == 200 and any(p["code"] == "lab:create" for p in data["data"]["permissions"]), code)
    code, data = call("POST", "/api/labs", token=t_student, body={"name": "测试实验室" + suffix, "location": "实训楼C101", "capacity": 20, "description": "权限即时生效"})
    check("权限修改后学生（未重新登录）立即可以新增实验室", code == 200, (code, data))
    tmp_lab_id = data.get("data", {}).get("id")
    code, data = call("PUT", "/api/roles/" + str(student_role["id"]) + "/permissions", token=t_admin, body={"permissionIds": perm_ids})
    check("管理员收回 STUDENT 的 lab:create 权限", code == 200 and not any(p["code"] == "lab:create" for p in data["data"]["permissions"]), code)
    code, data = call("GET", "/api/reservations", token=t_student)
    code2, data2 = call("POST", "/api/labs", token=t_student, body={"name": "回收后测试" + suffix, "location": "实训楼C102", "capacity": 20})
    check("权限收回后学生新增实验室重新返回 403", code2 == 403, (code2, data2))
    if tmp_lab_id:
        code, data = call("DELETE", "/api/labs/" + str(tmp_lab_id), token=t_admin)
        check("管理员删除测试实验室成功", code == 200, (code, data))

    # 角色管理
    code, data = call("POST", "/api/roles", token=t_admin, body={"code": "ASSISTANT_" + suffix[:4], "name": "助教", "description": "临时角色", "permissionIds": [24, 25]})
    check("管理员新增角色成功", code == 200 and len(data["data"]["permissions"]) == 2, (code, data))
    new_role_id = data["data"]["id"]
    code, data = call("PUT", "/api/roles/" + str(new_role_id), token=t_admin, body={"name": "助教（已修改）", "description": "临时角色"})
    check("管理员修改角色成功", code == 200 and data["data"]["name"] == "助教（已修改）", (code, data))
    code, data = call("PUT", "/api/roles/" + str(new_role_id) + "/permissions", token=t_admin, body={"permissionIds": [24, 25, 14, 15]})
    check("管理员给角色分配权限成功", code == 200 and len(data["data"]["permissions"]) == 4, (code, data))
    code, data = call("DELETE", "/api/roles/" + str(new_role_id), token=t_admin)
    check("管理员删除空角色成功", code == 200, (code, data))
    code, data = call("GET", "/api/roles?keyword=STUDENT", token=t_admin)
    student_role_id = data["data"]["records"][0]["id"]
    code, data = call("DELETE", "/api/roles/" + str(student_role_id), token=t_admin)
    check("删除仍有用户的角色被拒绝（409）", code == 409, (code, data))
    code, data = call("DELETE", "/api/roles/1", token=t_admin)
    check("内置角色 SUPER_ADMIN 不允许删除（400）", code == 400, (code, data))

    # 用户管理
    code, data = call("POST", "/api/users", token=t_admin,
                      body={"username": "staff_" + suffix, "password": "pass1234", "nickname": "新老师", "email": "t@lab.edu.cn", "roleIds": [2]})
    check("管理员新增用户（分配 LAB_TEACHER 角色）", code == 200 and data["data"]["roles"] == ["LAB_TEACHER"] and "password" not in data["data"], (code, data))
    uid = data["data"]["id"]
    code, data = call("PUT", "/api/users/" + str(uid), token=t_admin, body={"nickname": "新老师改", "email": "t2@lab.edu.cn"})
    check("管理员修改用户信息", code == 200 and data["data"]["nickname"] == "新老师改", (code, data))
    code, data = call("PUT", "/api/users/" + str(uid) + "/roles", token=t_admin, body={"roleIds": [2, 3]})
    check("管理员给用户分配多个角色", code == 200 and sorted(data["data"]["roles"]) == ["EQUIPMENT_ADMIN", "LAB_TEACHER"], (code, data))
    code, data = call("GET", "/api/users/" + str(uid), token=t_admin)
    check("管理员查询用户详情", code == 200 and data["data"]["username"] == "staff_" + suffix, (code, data))

    code, data = call("PATCH", "/api/users/" + str(uid) + "/status", token=t_admin, body={"status": 0})
    check("管理员禁用用户", code == 200 and data["data"]["status"] == 0, (code, data))
    code, data = call("POST", "/api/auth/login", body={"username": "staff_" + suffix, "password": "pass1234"})
    check("被禁用用户登录被拒绝（403）", code == 403, (code, data))
    code, data = call("PATCH", "/api/users/" + str(uid) + "/status", token=t_admin, body={"status": 1})
    check("管理员重新启用用户", code == 200 and data["data"]["status"] == 1, (code, data))

    code, data = call("DELETE", "/api/users/1", token=t_admin)
    check("不能删除当前登录用户（400）", code == 400, (code, data))
    code, data = call("DELETE", "/api/users/" + str(uid), token=t_admin)
    check("管理员删除无预约记录的用户成功", code == 200, (code, data))
    code, data = call("DELETE", "/api/users/4", token=t_admin)
    check("删除有预约记录的用户被拒绝（409）", code == 409, (code, data))

    # ---------- 8. 设备 / 实验室 CRUD ----------
    code, data = call("POST", "/api/labs", token=t_admin, body={"name": "临时实验室" + suffix, "location": "实训楼D101", "capacity": 25, "description": "CRUD 测试"})
    check("管理员新增实验室", code == 200, (code, data))
    lab_id = data["data"]["id"]
    code, data = call("PUT", "/api/labs/" + str(lab_id), token=t_admin, body={"name": "临时实验室" + suffix, "location": "实训楼D102", "capacity": 30, "description": "已修改"})
    check("管理员修改实验室", code == 200 and data["data"]["location"] == "实训楼D102", (code, data))
    code, data = call("POST", "/api/labs", token=t_admin, body={"name": "临时实验室" + suffix, "location": "X", "capacity": 10})
    check("实验室名称重复被拒绝（409）", code == 409, (code, data))
    code, data = call("POST", "/api/labs", token=t_admin, body={"name": "", "location": "X", "capacity": 0})
    check("实验室参数校验失败（400）", code == 400, (code, data))
    code, data = call("DELETE", "/api/labs/1", token=t_admin)
    check("删除仍有设备的实验室被拒绝（409）", code == 409, (code, data))

    code, data = call("POST", "/api/equipments", token=t_keeper, body={"labId": lab_id, "code": "EQ-T-" + suffix, "name": "测试设备", "model": "T-100"})
    check("设备管理员新增设备", code == 200 and data["data"]["status"] == "AVAILABLE" and data["data"]["labName"].startswith("临时实验室"), (code, data))
    eq_id = data["data"]["id"]
    code, data = call("PUT", "/api/equipments/" + str(eq_id), token=t_keeper, body={"labId": lab_id, "code": "EQ-T-" + suffix, "name": "测试设备（改）", "model": "T-200", "status": "MAINTENANCE"})
    check("设备管理员修改设备", code == 200 and data["data"]["status"] == "MAINTENANCE", (code, data))
    code, data = call("POST", "/api/equipments", token=t_keeper, body={"labId": lab_id, "code": "EQ-T-" + suffix, "name": "重复编号"})
    check("设备编号重复被拒绝（409）", code == 409, (code, data))
    code, data = call("DELETE", "/api/labs/" + str(lab_id), token=t_admin)
    check("删除仍有设备的实验室被拒绝（409）", code == 409, (code, data))
    code, data = call("DELETE", "/api/equipments/" + str(eq_id), token=t_keeper)
    check("设备管理员删除设备", code == 200, (code, data))
    code, data = call("DELETE", "/api/labs/" + str(lab_id), token=t_admin)
    check("删除空实验室成功", code == 200, (code, data))
    code, data = call("DELETE", "/api/equipments/1", token=t_keeper)
    check("删除有预约记录的设备被拒绝（409）", code == 409, (code, data))

    # ---------- 9. 其他 ----------
    code, data = call("GET", "/api/labs/99999", token=t_admin)
    check("访问不存在的资源返回 404", code == 404, (code, data))
    code, data = call("GET", "/api/not-exist", token=t_admin)
    check("不存在的接口返回 404 JSON", code == 404 and data.get("code") == 404, (code, data))
    code, data = call("PATCH", "/api/reservations/" + str(rid), token=t_student, body={})
    check("不支持的请求方法返回 405", code == 405, (code, data))

    # 新注册用户清理（无预约记录可直接删除）
    code, data = call("DELETE", "/api/users/" + str(new_user_id), token=t_admin)
    check("清理测试注册用户", code == 200, (code, data))

    print("\n===== 共 %d 项，通过 %d 项，失败 %d 项 =====" % (len(results), len(results) - len(failures), len(failures)))
    if failures:
        for name, detail in failures:
            print("FAILED:", name, detail)
        sys.exit(1)


if __name__ == "__main__":
    main()
