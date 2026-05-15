USE exam_system;

SET NAMES utf8mb4;

-- 初始化账号明文密码均为 123456；password 字段保存 BCrypt 密文。
INSERT INTO sys_user (id, username, password, real_name, role, status, del_flag, create_time, update_time) VALUES
(1, 'admin', '$2b$10$arP4lwzjCu3ptaMgfwzhe.nJMeHUHjCWQ3Ydt9MW91j.m62uRFa1.', '系统管理员', 'ADMIN', 1, 0, NOW(), NOW()),
(2, 'teacher', '$2b$10$arP4lwzjCu3ptaMgfwzhe.nJMeHUHjCWQ3Ydt9MW91j.m62uRFa1.', '测试老师', 'TEACHER', 1, 0, NOW(), NOW()),
(3, 'student', '$2b$10$arP4lwzjCu3ptaMgfwzhe.nJMeHUHjCWQ3Ydt9MW91j.m62uRFa1.', '测试学生', 'STUDENT', 1, 0, NOW(), NOW());

INSERT INTO question (id, question_type, title, difficulty, score, answer, analysis, status, create_user_id, del_flag, create_time, update_time) VALUES
(1001, 'SINGLE', 'Java 中用于定义类的关键字是？', 'EASY', 2.00, 'A', 'class 用于定义类。', 1, 2, 0, NOW(), NOW()),
(1002, 'SINGLE', 'Spring Boot 默认内嵌的 Servlet 容器通常是？', 'EASY', 2.00, 'B', 'Spring Boot Web 默认使用 Tomcat。', 1, 2, 0, NOW(), NOW()),
(1003, 'SINGLE', 'MySQL 中用于查询数据的关键字是？', 'EASY', 2.00, 'C', 'SELECT 用于查询数据。', 1, 2, 0, NOW(), NOW()),
(1004, 'SINGLE', 'HTTP 状态码 404 表示什么？', 'EASY', 2.00, 'D', '404 表示资源不存在。', 1, 2, 0, NOW(), NOW()),
(1005, 'SINGLE', '下列哪个注解通常用于声明 Spring 组件？', 'NORMAL', 2.00, 'A', '@Component 用于声明 Spring 管理的组件。', 1, 2, 0, NOW(), NOW()),
(2001, 'MULTIPLE', '下列哪些是 Java 基本数据类型？', 'EASY', 4.00, 'A,B,D', 'int、boolean、double 都是基本数据类型。', 1, 2, 0, NOW(), NOW()),
(2002, 'MULTIPLE', '下列哪些属于 HTTP 请求方法？', 'EASY', 4.00, 'A,C,D', 'GET、POST、DELETE 都是常见 HTTP 请求方法。', 1, 2, 0, NOW(), NOW()),
(2003, 'MULTIPLE', '下列哪些是 Spring 常用注解？', 'NORMAL', 4.00, 'A,B,C', '@Service、@Repository、@Controller 都是 Spring 常用注解。', 1, 2, 0, NOW(), NOW()),
(3001, 'JUDGE', 'Java 是一种面向对象编程语言。', 'EASY', 2.00, 'TRUE', 'Java 支持封装、继承、多态等面向对象特性。', 1, 2, 0, NOW(), NOW()),
(3002, 'JUDGE', 'MySQL 的主键字段必须使用自增。', 'EASY', 2.00, 'FALSE', '主键可以由应用程序生成，不必须自增。', 1, 2, 0, NOW(), NOW()),
(3003, 'JUDGE', 'Spring Security 可以用于认证和授权。', 'NORMAL', 2.00, 'TRUE', 'Spring Security 提供认证与授权能力。', 1, 2, 0, NOW(), NOW()),
(4001, 'FILL', 'MyBatis-Plus 中用于标识主键字段的注解是____。', 'EASY', 3.00, '@TableId', '@TableId 用于标识主键字段。', 1, 2, 0, NOW(), NOW()),
(4002, 'FILL', 'SQL 中删除表结构的语句关键字是____。', 'NORMAL', 3.00, 'DROP', 'DROP TABLE 用于删除表结构。', 1, 2, 0, NOW(), NOW()),
(4003, 'FILL', 'JWT 的全称是 JSON Web ____。', 'NORMAL', 3.00, 'Token', 'JWT 是 JSON Web Token 的缩写。', 1, 2, 0, NOW(), NOW());

INSERT INTO question_option (id, question_id, option_key, option_content, sort_no, del_flag, create_time, update_time) VALUES
(100101, 1001, 'A', 'class', 1, 0, NOW(), NOW()),
(100102, 1001, 'B', 'interface', 2, 0, NOW(), NOW()),
(100103, 1001, 'C', 'enum', 3, 0, NOW(), NOW()),
(100104, 1001, 'D', 'package', 4, 0, NOW(), NOW()),
(100201, 1002, 'A', 'Jetty', 1, 0, NOW(), NOW()),
(100202, 1002, 'B', 'Tomcat', 2, 0, NOW(), NOW()),
(100203, 1002, 'C', 'Undertow', 3, 0, NOW(), NOW()),
(100204, 1002, 'D', 'Netty', 4, 0, NOW(), NOW()),
(100301, 1003, 'A', 'INSERT', 1, 0, NOW(), NOW()),
(100302, 1003, 'B', 'UPDATE', 2, 0, NOW(), NOW()),
(100303, 1003, 'C', 'SELECT', 3, 0, NOW(), NOW()),
(100304, 1003, 'D', 'DELETE', 4, 0, NOW(), NOW()),
(100401, 1004, 'A', '请求成功', 1, 0, NOW(), NOW()),
(100402, 1004, 'B', '服务器异常', 2, 0, NOW(), NOW()),
(100403, 1004, 'C', '未授权', 3, 0, NOW(), NOW()),
(100404, 1004, 'D', '资源不存在', 4, 0, NOW(), NOW()),
(100501, 1005, 'A', '@Component', 1, 0, NOW(), NOW()),
(100502, 1005, 'B', '@Table', 2, 0, NOW(), NOW()),
(100503, 1005, 'C', '@Override', 3, 0, NOW(), NOW()),
(100504, 1005, 'D', '@Getter', 4, 0, NOW(), NOW()),
(200101, 2001, 'A', 'int', 1, 0, NOW(), NOW()),
(200102, 2001, 'B', 'boolean', 2, 0, NOW(), NOW()),
(200103, 2001, 'C', 'String', 3, 0, NOW(), NOW()),
(200104, 2001, 'D', 'double', 4, 0, NOW(), NOW()),
(200201, 2002, 'A', 'GET', 1, 0, NOW(), NOW()),
(200202, 2002, 'B', 'FETCH', 2, 0, NOW(), NOW()),
(200203, 2002, 'C', 'POST', 3, 0, NOW(), NOW()),
(200204, 2002, 'D', 'DELETE', 4, 0, NOW(), NOW()),
(200301, 2003, 'A', '@Service', 1, 0, NOW(), NOW()),
(200302, 2003, 'B', '@Repository', 2, 0, NOW(), NOW()),
(200303, 2003, 'C', '@Controller', 3, 0, NOW(), NOW()),
(200304, 2003, 'D', '@Entity', 4, 0, NOW(), NOW()),
(300101, 3001, 'TRUE', '正确', 1, 0, NOW(), NOW()),
(300102, 3001, 'FALSE', '错误', 2, 0, NOW(), NOW()),
(300201, 3002, 'TRUE', '正确', 1, 0, NOW(), NOW()),
(300202, 3002, 'FALSE', '错误', 2, 0, NOW(), NOW()),
(300301, 3003, 'TRUE', '正确', 1, 0, NOW(), NOW()),
(300302, 3003, 'FALSE', '错误', 2, 0, NOW(), NOW());
