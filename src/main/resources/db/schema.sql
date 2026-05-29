CREATE DATABASE IF NOT EXISTS exam_system
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE exam_system;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS exam_record_question_option;
DROP TABLE IF EXISTS exam_record_question;
DROP TABLE IF EXISTS exam_record;
DROP TABLE IF EXISTS exam_question_rule;
DROP TABLE IF EXISTS exam;
DROP TABLE IF EXISTS question_option;
DROP TABLE IF EXISTS question;
DROP TABLE IF EXISTS sys_user;

SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE sys_user (
    id BIGINT NOT NULL COMMENT '主键ID，由后端ASSIGN_ID生成',
    username VARCHAR(50) NOT NULL COMMENT '用户名',
    password VARCHAR(100) NOT NULL COMMENT '密码BCrypt密文',
    real_name VARCHAR(50) NOT NULL COMMENT '真实姓名',
    student_no VARCHAR(50) NULL COMMENT '学号',
    phone VARCHAR(30) NULL COMMENT '手机号',
    email VARCHAR(100) NULL COMMENT '邮箱',
    role VARCHAR(20) NOT NULL COMMENT '角色：STUDENT学生，TEACHER老师，ADMIN管理员',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用，0禁用',
    del_flag TINYINT NOT NULL DEFAULT 0 COMMENT '删除标记：0正常，1删除',
    create_time DATETIME NOT NULL COMMENT '创建时间',
    update_time DATETIME NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户表';

CREATE TABLE question (
    id BIGINT NOT NULL COMMENT '主键ID，由后端ASSIGN_ID生成',
    question_type VARCHAR(20) NOT NULL COMMENT '题型：SINGLE单选，MULTIPLE多选，JUDGE判断，FILL填空',
    title TEXT NOT NULL COMMENT '题干',
    difficulty VARCHAR(20) NOT NULL COMMENT '难度：EASY简单，NORMAL普通，HARD困难',
    score DECIMAL(6,2) NOT NULL DEFAULT 0.00 COMMENT '默认分值',
    answer TEXT NOT NULL COMMENT '标准答案',
    analysis TEXT NULL COMMENT '答案解析',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用，0禁用',
    create_user_id BIGINT NOT NULL COMMENT '创建人ID',
    del_flag TINYINT NOT NULL DEFAULT 0 COMMENT '删除标记：0正常，1删除',
    create_time DATETIME NOT NULL COMMENT '创建时间',
    update_time DATETIME NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_question_type (question_type),
    KEY idx_difficulty (difficulty),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='题目表';

CREATE TABLE question_option (
    id BIGINT NOT NULL COMMENT '主键ID，由后端ASSIGN_ID生成',
    question_id BIGINT NOT NULL COMMENT '题目ID',
    option_key VARCHAR(10) NOT NULL COMMENT '选项标识，如A、B、TRUE、FALSE',
    option_content TEXT NOT NULL COMMENT '选项内容',
    sort_no INT NOT NULL DEFAULT 0 COMMENT '排序号',
    del_flag TINYINT NOT NULL DEFAULT 0 COMMENT '删除标记：0正常，1删除',
    create_time DATETIME NOT NULL COMMENT '创建时间',
    update_time DATETIME NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_question_id (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='题目选项表';

CREATE TABLE exam (
    id BIGINT NOT NULL COMMENT '主键ID，由后端ASSIGN_ID生成',
    exam_name VARCHAR(100) NOT NULL COMMENT '考试名称',
    description TEXT NULL COMMENT '考试说明',
    start_time DATETIME NOT NULL COMMENT '考试开始时间',
    end_time DATETIME NOT NULL COMMENT '考试结束时间',
    duration_minutes INT NOT NULL COMMENT '考试时长，单位分钟',
    total_score DECIMAL(8,2) NOT NULL DEFAULT 0.00 COMMENT '考试总分',
    pass_score DECIMAL(8,2) NOT NULL DEFAULT 0.00 COMMENT '及格分数',
    status VARCHAR(20) NOT NULL COMMENT '状态：DRAFT草稿，PUBLISHED已发布，FINISHED已结束',
    create_user_id BIGINT NOT NULL COMMENT '创建人ID',
    del_flag TINYINT NOT NULL DEFAULT 0 COMMENT '删除标记：0正常，1删除',
    create_time DATETIME NOT NULL COMMENT '创建时间',
    update_time DATETIME NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_status (status),
    KEY idx_start_end_time (start_time, end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='考试表';

CREATE TABLE exam_question_rule (
    id BIGINT NOT NULL COMMENT '主键ID，由后端ASSIGN_ID生成',
    exam_id BIGINT NOT NULL COMMENT '考试ID',
    question_type VARCHAR(20) NOT NULL COMMENT '题型：SINGLE单选，MULTIPLE多选，JUDGE判断，FILL填空',
    question_count INT NOT NULL COMMENT '抽题数量',
    score_per_question DECIMAL(6,2) NOT NULL COMMENT '每题分数',
    difficulty VARCHAR(20) NULL COMMENT '抽题难度：EASY简单，NORMAL普通，HARD困难，空表示不限',
    del_flag TINYINT NOT NULL DEFAULT 0 COMMENT '删除标记：0正常，1删除',
    create_time DATETIME NOT NULL COMMENT '创建时间',
    update_time DATETIME NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_exam_id (exam_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='考试抽题规则表';

CREATE TABLE exam_record (
    id BIGINT NOT NULL COMMENT '主键ID，由后端ASSIGN_ID生成',
    exam_id BIGINT NOT NULL COMMENT '考试ID',
    student_id BIGINT NOT NULL COMMENT '学生ID',
    status VARCHAR(20) NOT NULL COMMENT '状态：DOING作答中，SUBMITTED已提交，AUTO_SUBMITTED自动提交',
    start_time DATETIME NOT NULL COMMENT '开始考试时间',
    submit_time DATETIME NULL COMMENT '提交时间',
    total_score DECIMAL(8,2) NOT NULL DEFAULT 0.00 COMMENT '实际总分',
    correct_count INT NOT NULL DEFAULT 0 COMMENT '正确题数',
    wrong_count INT NOT NULL DEFAULT 0 COMMENT '错误题数',
    del_flag TINYINT NOT NULL DEFAULT 0 COMMENT '删除标记：0正常，1删除',
    create_time DATETIME NOT NULL COMMENT '创建时间',
    update_time DATETIME NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_exam_student (exam_id, student_id),
    KEY idx_student_id (student_id),
    KEY idx_exam_id (exam_id),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学生考试记录表';

CREATE TABLE exam_record_question (
    id BIGINT NOT NULL COMMENT '主键ID，由后端ASSIGN_ID生成',
    record_id BIGINT NOT NULL COMMENT '考试记录ID',
    exam_id BIGINT NOT NULL COMMENT '考试ID',
    student_id BIGINT NOT NULL COMMENT '学生ID',
    question_id BIGINT NOT NULL COMMENT '原题目ID',
    question_type VARCHAR(20) NOT NULL COMMENT '题型：SINGLE单选，MULTIPLE多选，JUDGE判断，FILL填空',
    question_title TEXT NOT NULL COMMENT '题干快照',
    question_score DECIMAL(6,2) NOT NULL COMMENT '题目分值快照',
    standard_answer TEXT NOT NULL COMMENT '标准答案快照',
    student_answer TEXT NULL COMMENT '学生答案',
    is_correct TINYINT NULL COMMENT '是否正确：1正确，0错误，空表示未判定',
    actual_score DECIMAL(6,2) NOT NULL DEFAULT 0.00 COMMENT '实际得分',
    sort_no INT NOT NULL DEFAULT 0 COMMENT '试卷内排序号',
    del_flag TINYINT NOT NULL DEFAULT 0 COMMENT '删除标记：0正常，1删除',
    create_time DATETIME NOT NULL COMMENT '创建时间',
    update_time DATETIME NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_record_id (record_id),
    KEY idx_exam_student (exam_id, student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学生试卷题目快照表';

CREATE TABLE exam_record_question_option (
    id BIGINT NOT NULL COMMENT '主键ID，由后端ASSIGN_ID生成',
    record_question_id BIGINT NOT NULL COMMENT '试卷题目快照ID',
    option_key VARCHAR(10) NOT NULL COMMENT '选项标识快照',
    option_content TEXT NOT NULL COMMENT '选项内容快照',
    sort_no INT NOT NULL DEFAULT 0 COMMENT '排序号',
    del_flag TINYINT NOT NULL DEFAULT 0 COMMENT '删除标记：0正常，1删除',
    create_time DATETIME NOT NULL COMMENT '创建时间',
    update_time DATETIME NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_record_question_id (record_question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学生试卷选项快照表';
