-- 一键建库：可直接执行 mysql -uroot -p < schema.sql（应用启动时也会自动执行）
CREATE DATABASE IF NOT EXISTS lab_reservation DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE lab_reservation;

-- =====================================================================
-- 高校实验室设备预约与审批系统  建表脚本 (schema.sql)
-- 数据库：MySQL 8.x  引擎：InnoDB  字符集：utf8mb4
-- 共 8 张表：RBAC 5 张（用户、角色、权限、用户角色、角色权限）+ 业务 3 张（实验室、设备、预约单）
-- 脚本可重复执行（IF NOT EXISTS）
-- =====================================================================

CREATE TABLE IF NOT EXISTS sys_user (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    username      VARCHAR(50)  NOT NULL COMMENT '登录用户名',
    password      VARCHAR(100) NOT NULL COMMENT 'BCrypt 加密后的密码',
    nickname      VARCHAR(50)  DEFAULT NULL COMMENT '昵称/姓名',
    email         VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    status        TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 启用，0 禁用',
    token_version INT          NOT NULL DEFAULT 0 COMMENT 'Token 版本号，退出登录或强制下线时 +1',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_user_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

CREATE TABLE IF NOT EXISTS sys_role (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '角色ID',
    code        VARCHAR(50)  NOT NULL COMMENT '角色编码，如 SUPER_ADMIN',
    name        VARCHAR(50)  NOT NULL COMMENT '角色名称',
    description VARCHAR(200) DEFAULT NULL COMMENT '角色描述',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_role_code (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色表';

CREATE TABLE IF NOT EXISTS sys_permission (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '权限ID',
    code        VARCHAR(80)  NOT NULL COMMENT '权限编码，接口级，如 reservation:audit',
    name        VARCHAR(80)  NOT NULL COMMENT '权限名称',
    description VARCHAR(200) DEFAULT NULL COMMENT '权限说明',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_permission_code (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '权限表';

CREATE TABLE IF NOT EXISTS sys_user_role (
    user_id    BIGINT   NOT NULL COMMENT '用户ID',
    role_id    BIGINT   NOT NULL COMMENT '角色ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, role_id),
    KEY idx_user_role_role (role_id),
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户-角色关联表';

CREATE TABLE IF NOT EXISTS sys_role_permission (
    role_id       BIGINT   NOT NULL COMMENT '角色ID',
    permission_id BIGINT   NOT NULL COMMENT '权限ID',
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (role_id, permission_id),
    KEY idx_role_perm_perm (permission_id),
    CONSTRAINT fk_role_perm_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE,
    CONSTRAINT fk_role_perm_perm FOREIGN KEY (permission_id) REFERENCES sys_permission (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色-权限关联表';

CREATE TABLE IF NOT EXISTS lab (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '实验室ID',
    name        VARCHAR(80)  NOT NULL COMMENT '实验室名称',
    location    VARCHAR(120) NOT NULL COMMENT '所在位置',
    capacity    INT          NOT NULL DEFAULT 30 COMMENT '可容纳人数',
    description VARCHAR(255) DEFAULT NULL COMMENT '实验室简介',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_lab_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '实验室表';

CREATE TABLE IF NOT EXISTS equipment (
    id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '设备ID',
    lab_id     BIGINT      NOT NULL COMMENT '所属实验室ID',
    code       VARCHAR(50) NOT NULL COMMENT '设备编号',
    name       VARCHAR(80) NOT NULL COMMENT '设备名称',
    model      VARCHAR(80) DEFAULT NULL COMMENT '设备型号',
    status     VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' COMMENT '设备状态：AVAILABLE 可用，IN_USE 使用中，MAINTENANCE 维修中',
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_equipment_code (code),
    KEY idx_equipment_lab (lab_id),
    CONSTRAINT fk_equipment_lab FOREIGN KEY (lab_id) REFERENCES lab (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '设备表';

CREATE TABLE IF NOT EXISTS reservation (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '预约单ID',
    user_id        BIGINT       NOT NULL COMMENT '申请人ID',
    equipment_id   BIGINT       NOT NULL COMMENT '预约的设备ID',
    lab_id         BIGINT       NOT NULL COMMENT '设备所在实验室ID（冗余字段，便于按实验室筛选）',
    start_time     DATETIME     NOT NULL COMMENT '使用开始时间',
    end_time       DATETIME     NOT NULL COMMENT '使用结束时间',
    purpose        VARCHAR(200) NOT NULL COMMENT '使用用途',
    status         VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING 待审核，APPROVED 已通过，REJECTED 已驳回，IN_USE 使用中，COMPLETED 已完成，CANCELLED 已取消',
    reviewer_id    BIGINT       DEFAULT NULL COMMENT '审核老师ID',
    review_comment VARCHAR(200) DEFAULT NULL COMMENT '审核意见',
    review_time    DATETIME     DEFAULT NULL COMMENT '审核时间',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_reservation_user (user_id),
    KEY idx_reservation_equipment (equipment_id),
    KEY idx_reservation_lab (lab_id),
    KEY idx_reservation_reviewer (reviewer_id),
    KEY idx_reservation_status (status),
    CONSTRAINT fk_reservation_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_reservation_equipment FOREIGN KEY (equipment_id) REFERENCES equipment (id),
    CONSTRAINT fk_reservation_lab FOREIGN KEY (lab_id) REFERENCES lab (id),
    CONSTRAINT fk_reservation_reviewer FOREIGN KEY (reviewer_id) REFERENCES sys_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '设备预约单表';
