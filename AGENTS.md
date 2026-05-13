# 在线考试系统前端开发说明

## 项目背景

本项目是一个在线考试系统前端，后端已经基于 Spring Boot + MyBatis-Plus 完成。

前端技术栈要求：

- Vue 3
- Vite
- TypeScript
- Element Plus
- Pinia
- Vue Router
- Axios

前端项目目录建议：

- src/api：接口请求封装
- src/router：路由配置
- src/stores：Pinia 状态
- src/views：页面
- src/layouts：布局
- src/components：公共组件
- src/utils：工具方法
- src/types：类型定义

## 后端基础信息

后端本地地址：

```text
http://localhost:8080
统一返回格式：

{
  "code": 200,
  "message": "成功",
  "data": {}
}

登录后所有需要鉴权的接口都要带：

Authorization: Bearer token

token 来源：

POST /auth/login 返回 data.token
用户角色

系统有三个角色：

ADMIN：管理员
TEACHER：老师
STUDENT：学生

权限约定：

ADMIN、TEACHER 进入管理端
STUDENT 进入学生端
未登录跳转登录页
token 失效时清除登录状态并跳转登录页
已有测试账号
admin / 123456
teacher / 123456
student / 123456
登录接口
POST /auth/login

请求：

{
  "username": "admin",
  "password": "123456"
}

返回 data 示例：

{
  "token": "xxx",
  "userId": 1,
  "username": "admin",
  "realName": "系统管理员",
  "role": "ADMIN"
}

当前用户接口：

GET /auth/current-user
题库接口

管理端题库：

GET    /admin/questions/page
POST   /admin/questions
GET    /admin/questions/{id}
PUT    /admin/questions/{id}
DELETE /admin/questions/{id}

学生题库：

GET /student/questions/page
GET /student/questions/{id}

注意：学生题库接口不能展示标准答案 answer。

题型：

SINGLE    单选题
MULTIPLE  多选题
JUDGE     判断题
FILL      填空题

难度：

EASY    简单
NORMAL  普通
HARD    困难
考试管理接口

管理端考试：

POST /admin/exams
PUT /admin/exams/{id}
GET /admin/exams/{id}
GET /admin/exams/page
POST /admin/exams/{id}/publish
POST /admin/exams/{id}/finish

考试状态：

DRAFT      草稿
PUBLISHED  已发布
FINISHED   已结束

创建考试请求字段：

{
  "examName": "Java 基础考试",
  "description": "Java 基础知识测试",
  "startTime": "2026-05-12T00:00:00",
  "endTime": "2026-05-13T23:59:59",
  "durationMinutes": 60,
  "passScore": 60,
  "rules": [
    {
      "questionType": "SINGLE",
      "questionCount": 3,
      "scorePerQuestion": 2,
      "difficulty": "EASY"
    }
  ]
}

注意：当前后端时间格式可以使用 ISO 格式：

2026-05-12T00:00:00

如果后端后续支持，也可以使用：

2026-05-12 00:00:00
学生考试接口

学生考试列表：

GET /student/exams/page
GET /student/exams/{id}

开始考试：

POST /student/exams/{examId}/start

获取当前试卷：

GET /student/exams/records/{recordId}/paper

保存答案：

PUT /student/exams/records/{recordId}/answers

请求：

{
  "answers": [
    {
      "recordQuestionId": 2054222438801674241,
      "studentAnswer": "A"
    }
  ]
}

提交考试：

POST /student/exams/records/{recordId}/submit

查看学生自己的考试结果：

GET /student/exams/records/{recordId}/result

注意：

答题页和获取当前试卷接口不能展示 standardAnswer
成绩结果接口可以展示 standardAnswer
保存答案只保存，不判分
提交考试后才判分
管理端成绩接口

成绩列表：

GET /admin/exams/{examId}/records/page

成绩详情：

GET /admin/exams/records/{recordId}

管理端成绩详情允许展示 standardAnswer。

前端页面规划

第一阶段先做基础框架：

登录页
路由守卫
Axios 封装
Pinia 用户状态
管理端布局
学生端布局

第二阶段管理端页面：

题库管理
考试管理
成绩管理

第三阶段学生端页面：

学生考试列表
答题页面
考试结果页面
编码要求
使用 Vue 3 Composition API。
使用 TypeScript。
使用 Element Plus。
API 请求统一封装在 src/api 下。
不要把请求散落在页面里。
token 存 localStorage。
Axios 请求拦截器自动添加 Authorization。
Axios 响应拦截器处理 code 非 200 的情况。
401 时清除 token 并跳转登录页。
路由根据角色控制访问。
不要硬编码大量接口地址，统一使用 VITE_API_BASE_URL。
页面先保证功能可用，样式简洁即可。
本地开发要求

启动命令：

npm install
npm run dev

环境变量：

VITE_API_BASE_URL=http://localhost:8080
禁止事项
不要修改后端代码。
不要重新设计接口路径。
不要臆造后端没有的接口。
不要把 standardAnswer 展示在答题页面。
不要在前端判分。
不要在前端保存标准答案。
不要生成 mock 后端。
不要使用复杂 UI 框架以外的重型依赖。
不要一次性实现全部页面，按步骤实现。