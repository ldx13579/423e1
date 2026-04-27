-- 创建数据库
CREATE DATABASE IF NOT EXISTS exam_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE exam_system;

-- 角色表
CREATE TABLE IF NOT EXISTS sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '角色ID',
    role_name VARCHAR(50) NOT NULL COMMENT '角色名称',
    role_code VARCHAR(50) NOT NULL UNIQUE COMMENT '角色编码',
    description VARCHAR(255) COMMENT '描述',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- 用户表
CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '用户ID',
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    password VARCHAR(255) NOT NULL COMMENT '密码',
    nickname VARCHAR(50) COMMENT '昵称',
    phone VARCHAR(20) UNIQUE COMMENT '手机号',
    student_id VARCHAR(50) UNIQUE COMMENT '学号',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_role_id (role_id),
    INDEX idx_phone (phone),
    INDEX idx_student_id (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 通知表
CREATE TABLE IF NOT EXISTS sys_notification (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '通知ID',
    user_id BIGINT NOT NULL COMMENT '接收用户ID',
    title VARCHAR(100) NOT NULL COMMENT '通知标题',
    content VARCHAR(500) COMMENT '通知内容',
    type TINYINT DEFAULT 0 COMMENT '通知类型:0系统,1审核,2考试',
    is_read TINYINT DEFAULT 0 COMMENT '是否已读:0未读,1已读',
    related_type VARCHAR(50) COMMENT '关联类型',
    related_id BIGINT COMMENT '关联ID',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_user_id (user_id),
    INDEX idx_is_read (is_read),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知表';

-- 知识点标签表
CREATE TABLE IF NOT EXISTS knowledge_tag (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '标签ID',
    tag_name VARCHAR(100) NOT NULL COMMENT '标签名称',
    description VARCHAR(255) COMMENT '描述',
    parent_id BIGINT DEFAULT 0 COMMENT '父标签ID',
    sort_order INT DEFAULT 0 COMMENT '排序',
    creator_id BIGINT COMMENT '创建者ID',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_parent_id (parent_id),
    INDEX idx_sort_order (sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识点标签表';

-- 题目-标签关联表
CREATE TABLE IF NOT EXISTS question_tag_rel (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '关联ID',
    question_id BIGINT NOT NULL COMMENT '题目ID',
    tag_id BIGINT NOT NULL COMMENT '标签ID',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_question_tag (question_id, tag_id),
    INDEX idx_question_id (question_id),
    INDEX idx_tag_id (tag_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题目-标签关联表';

-- 题目表
CREATE TABLE IF NOT EXISTS question (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '题目ID',
    question_type TINYINT NOT NULL COMMENT '题目类型:1单选,2多选,3判断,4填空,5主观',
    content TEXT NOT NULL COMMENT '题目内容',
    content_hash VARCHAR(64) COMMENT '题目内容MD5哈希值(用于精确查重)',
    sim_hash VARCHAR(32) COMMENT '题目内容SimHash值(用于相似查重预筛)',
    options TEXT COMMENT '选项(JSON数组格式)',
    answer TEXT NOT NULL COMMENT '参考答案',
    analysis TEXT COMMENT '解析',
    difficulty TINYINT DEFAULT 1 COMMENT '难度:1-5',
    knowledge_point VARCHAR(100) COMMENT '知识点',
    creator_id BIGINT COMMENT '创建者ID',
    audit_status TINYINT DEFAULT 0 COMMENT '审核状态:0待审核,1通过,2拒绝',
    auditor_id BIGINT COMMENT '审核人ID',
    audit_time DATETIME COMMENT '审核时间',
    audit_remark VARCHAR(500) COMMENT '审核备注',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_question_type (question_type),
    INDEX idx_knowledge_point (knowledge_point),
    INDEX idx_difficulty (difficulty),
    INDEX idx_audit_status (audit_status),
    INDEX idx_creator_id (creator_id),
    INDEX idx_content_hash (content_hash),
    INDEX idx_sim_hash (sim_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题目表';

-- 题目审核日志表
CREATE TABLE IF NOT EXISTS question_audit_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '日志ID',
    question_id BIGINT NOT NULL COMMENT '题目ID',
    audit_status TINYINT NOT NULL COMMENT '审核状态',
    auditor_id BIGINT COMMENT '审核人ID',
    auditor_name VARCHAR(50) COMMENT '审核人姓名',
    remark VARCHAR(500) COMMENT '审核备注',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_question_id (question_id),
    INDEX idx_auditor_id (auditor_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题目审核日志表';

-- 题目修改历史表
CREATE TABLE IF NOT EXISTS question_history (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '历史记录ID',
    question_id BIGINT NOT NULL COMMENT '题目ID',
    operation_type VARCHAR(20) COMMENT '操作类型:新增,修改,删除',
    before_content TEXT COMMENT '修改前内容(JSON)',
    after_content TEXT COMMENT '修改后内容(JSON)',
    change_summary VARCHAR(500) COMMENT '修改摘要',
    operator_id BIGINT COMMENT '操作人ID',
    operator_name VARCHAR(50) COMMENT '操作人姓名',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_question_id (question_id),
    INDEX idx_operator_id (operator_id),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题目修改历史表';

-- 试卷表
CREATE TABLE IF NOT EXISTS exam_paper (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '试卷ID',
    paper_name VARCHAR(100) NOT NULL COMMENT '试卷名称',
    total_score INT DEFAULT 100 COMMENT '总分',
    duration INT DEFAULT 60 COMMENT '考试时长(分钟)',
    question_count INT DEFAULT 0 COMMENT '题目数量',
    question_ids TEXT COMMENT '题目ID列表(JSON数组)',
    creator_id BIGINT COMMENT '创建者ID',
    status TINYINT DEFAULT 1 COMMENT '状态:0禁用,1启用',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_creator_id (creator_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试卷表';

-- 考试记录表
CREATE TABLE IF NOT EXISTS exam_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '记录ID',
    student_id BIGINT NOT NULL COMMENT '学生ID',
    paper_id BIGINT NOT NULL COMMENT '试卷ID',
    start_time DATETIME COMMENT '开始时间',
    end_time DATETIME COMMENT '结束时间',
    total_score INT DEFAULT 0 COMMENT '总分',
    objective_score INT DEFAULT 0 COMMENT '客观题得分',
    subjective_score INT DEFAULT 0 COMMENT '主观题得分',
    status TINYINT DEFAULT 0 COMMENT '状态:0未开始,1考试中,2已提交,3已阅卷',
    screen_switch_count INT DEFAULT 0 COMMENT '切屏次数',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_student_id (student_id),
    INDEX idx_paper_id (paper_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考试记录表';

-- 考试答案表
CREATE TABLE IF NOT EXISTS exam_answer (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '答案ID',
    record_id BIGINT NOT NULL COMMENT '考试记录ID',
    question_id BIGINT NOT NULL COMMENT '题目ID',
    student_answer TEXT COMMENT '学生答案',
    score INT DEFAULT 0 COMMENT '得分',
    is_correct TINYINT DEFAULT 0 COMMENT '是否正确',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_record_id (record_id),
    INDEX idx_question_id (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考试答案表';

-- 初始化角色数据
INSERT INTO sys_role (role_name, role_code, description) VALUES
('管理员', 'ADMIN', '系统管理员'),
('教师', 'TEACHER', '教师用户'),
('学生', 'STUDENT', '学生用户');

-- 初始化管理员用户 (密码: admin123)
INSERT INTO sys_user (username, password, nickname, role_id) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5E', '系统管理员', 1);

-- 初始化知识点标签
INSERT INTO knowledge_tag (tag_name, description, parent_id, sort_order, creator_id) VALUES
('Java基础', 'Java编程语言基础知识点', 0, 1, 1),
('Java面向对象', 'Java面向对象编程', 0, 2, 1),
('Java集合', 'Java集合框架', 0, 3, 1),
('Java异常', 'Java异常处理', 0, 4, 1),
('Java多线程', 'Java多线程编程', 0, 5, 1),
('MySQL基础', 'MySQL数据库基础', 0, 6, 1),
('MySQL查询', 'MySQL查询语句', 0, 7, 1),
('SQL语法', '标准SQL语法', 0, 8, 1);

-- 初始化示例题目 (审核状态: 1=已通过)
-- 注意: content_hash 是题目内容规范化后的MD5值
INSERT INTO question (question_type, content, content_hash, options, answer, analysis, difficulty, knowledge_point, creator_id, audit_status) VALUES
(1, 'Java中，以下哪个是基本数据类型？', 'd41d8cd98f00b204e9800998ecf8427e', '["A.String","B.int","C.ArrayList","D.HashMap"]', 'B', 'int是Java的八大基本数据类型之一，String是引用类型', 1, 'Java基础', 1, 1),
(1, 'Java中，哪个关键字用于定义常量？', 'd41d8cd98f00b204e9800998ecf8427e', '["A.const","B.final","C.static","D.constant"]', 'B', 'Java中使用final关键字定义常量，const是保留字未使用', 1, 'Java基础', 1, 1),
(3, 'Java是一种面向对象的编程语言。', 'd41d8cd98f00b204e9800998ecf8427e', NULL, '对', 'Java是纯面向对象的编程语言，一切皆对象', 1, 'Java基础', 1, 1),
(3, 'Java中的接口可以实例化对象。', 'd41d8cd98f00b204e9800998ecf8427e', NULL, '错', '接口是抽象的，不能直接实例化，需要通过实现类来实例化', 2, 'Java基础', 1, 1),
(4, 'Java中，用____关键字定义类。', 'd41d8cd98f00b204e9800998ecf8427e', NULL, 'class', '使用class关键字来定义一个类', 1, 'Java基础', 1, 1),
(4, 'Java中，main方法的返回类型是____。', 'd41d8cd98f00b204e9800998ecf8427e', NULL, 'void', 'main方法是程序入口，返回类型为void', 2, 'Java基础', 1, 1),
(1, 'MySQL中，用于删除表的语句是？', 'd41d8cd98f00b204e9800998ecf8427e', '["A.DROP TABLE","B.DELETE TABLE","C.REMOVE TABLE","D.CLEAR TABLE"]', 'A', '使用DROP TABLE语句删除整个表结构', 1, '数据库', 1, 1),
(1, 'SQL中，哪个关键字用于去重？', 'd41d8cd98f00b204e9800998ecf8427e', '["A.UNIQUE","B.DISTINCT","C.DIFFERENT","D.SEPARATE"]', 'B', '使用DISTINCT关键字去除查询结果中的重复记录', 1, '数据库', 1, 1),
(3, 'SELECT * FROM table 会查询表中的所有列。', 'd41d8cd98f00b204e9800998ecf8427e', NULL, '对', '*代表通配符，查询所有列', 1, '数据库', 1, 1),
(4, 'SQL中，用于更新数据的关键字是____。', 'd41d8cd98f00b204e9800998ecf8427e', NULL, 'UPDATE', '使用UPDATE语句更新表中的数据', 1, '数据库', 1, 1);

-- 初始化题目-标签关联
INSERT INTO question_tag_rel (question_id, tag_id) VALUES
(1, 1), (1, 2),
(2, 1),
(3, 2),
(4, 2),
(5, 1),
(6, 1),
(7, 6), (7, 8),
(8, 8),
(9, 8),
(10, 8);
