# 在线考试系统前端

## 1. 项目简介

本项目是在线考试系统的前端工程，基于 Vue 3 + Vite + TypeScript 开发，配合 Spring Boot 后端完成管理员出题、组卷、发布考试、学生作答、成绩查看和考试记录统计等核心流程。

当前前端已覆盖：

- 登录与角色路由控制
- 管理端题库管理
- 管理端考试管理
- 管理端学生管理
- 管理端考试记录与统计概览
- 学生端考试列表
- 学生答题、保存答案、提交考试
- 学生成绩结果与逐题明细查看

## 2. 技术栈

- Vue 3
- Vite
- TypeScript
- Element Plus
- Pinia
- Vue Router
- Axios

## 3. 功能模块

### 通用能力

- 登录页
- token 本地持久化
- Axios 请求封装
- 自动追加 `Authorization: Bearer token`
- 后端统一返回结构处理
- 401 自动退出并跳转登录
- 管理端 / 学生端路由权限拦截
- 开发环境 Vite 代理，解决本地跨域

### 管理端

- 首页快捷入口
- 题库管理
  - 分页查询
  - 条件筛选
  - 新增、编辑、删除、详情
- 考试管理
  - 分页查询
  - 新增、编辑、详情
  - 发布考试
  - 结束考试
  - 跳转考试记录
- 学生管理
  - 查询、分页
  - 新增、编辑
  - 启用 / 禁用
  - 重置密码
  - 删除
- 考试记录与成绩查看
  - 查看某场考试的学生记录
  - 查看记录详情和逐题答案
  - 当前接口数据范围内的统计概览

### 学生端

- 首页快捷入口
- 我的考试
  - 已发布考试列表
  - 条件查询
  - 分页
  - 开始考试
- 答题页
  - 单选、多选、判断、填空
  - 倒计时
  - 保存答案
  - 提交考试
- 成绩结果页
  - 成绩汇总
  - 是否通过
  - 提交时间
  - 每道题答题明细

## 4. 后端启动方式

后端是独立的 Spring Boot 项目，默认服务地址：

```text
http://localhost:8080
```

在后端项目根目录完成数据库配置后，可按后端项目提供的方式启动。Windows 环境常见命令如下：

```powershell
.\mvnw.cmd spring-boot:run
```

如果项目已经打包，也可以先构建再运行：

```powershell
.\mvnw.cmd clean package -DskipTests
java -jar target/*.jar
```

实际 jar 文件名以对应后端项目产物为准。

## 5. 前端启动方式

### 安装依赖

```powershell
npm install
```

### 启动开发环境

```powershell
npm run dev
```

前端开发地址：

```text
http://127.0.0.1:5173
```

### 构建生产包

```powershell
npm run build
```

### 开发环境代理

当前 `.env.development` 配置为：

```text
VITE_API_BASE_URL=/api
```

Vite 会把：

```text
/api/*
```

代理到：

```text
http://localhost:8080/*
```

例如前端请求：

```text
/api/auth/login
```

会被代理为：

```text
http://localhost:8080/auth/login
```

## 6. 数据库初始化说明

当前前端仓库不包含数据库脚本。

数据库初始化需要在后端项目中完成，通常包括：

1. 创建数据库。
2. 执行后端提供的建表 SQL。
3. 执行初始化数据 SQL。
4. 检查后端配置文件中的数据库地址、账号、密码是否正确。
5. 启动后端服务并确认 `http://localhost:8080` 可访问。

如需演示完整流程，数据库中至少需要准备：

- 管理员账号
- 教师账号
- 学生账号
- 必要的题库、考试或可由前端新增的数据

## 7. 测试账号

项目约定的测试账号：

| 角色 | 用户名 | 密码 |
| --- | --- | --- |
| 管理员 | `admin` | `123456` |
| 教师 | `teacher` | `123456` |
| 学生 | `student` | `123456` |

权限约定：

- `ADMIN`、`TEACHER` 进入管理端
- `STUDENT` 进入学生端

## 8. 管理端演示流程

1. 打开登录页：

```text
http://127.0.0.1:5173/login
```

2. 使用 `admin / 123456` 登录。
3. 进入题库管理：

```text
/admin/questions
```

4. 新增若干题目，覆盖单选、多选、判断、填空等题型。
5. 进入考试管理：

```text
/admin/exams
```

6. 新增考试并配置抽题规则。
7. 发布考试。
8. 进入学生管理：

```text
/admin/students
```

9. 创建学生账号，或维护现有学生状态。
10. 学生完成考试后，回到考试管理列表点击“考试记录”。
11. 在记录页查看：
    - 学生考试记录
    - 成绩汇总
    - 当前页统计概览
    - 单条记录详情和逐题答案

## 9. 学生端演示流程

1. 打开登录页：

```text
http://127.0.0.1:5173/login
```

2. 使用 `student / 123456` 登录。
3. 进入我的考试：

```text
/student/exams
```

4. 找到已发布考试并点击“开始考试”。
5. 进入答题页：

```text
/student/exams/records/{recordId}/paper
```

6. 完成作答后点击“保存答案”。
7. 点击“提交考试”。
8. 提交成功后进入结果页：

```text
/student/exams/records/{recordId}/result
```

9. 查看成绩汇总和逐题答题明细。

## 10. 常见问题

### 1. 登录时报跨域错误

当前开发环境应使用 Vite 代理。

请确认：

- `.env.development` 为 `VITE_API_BASE_URL=/api`
- `vite.config.ts` 中存在 `/api` 代理到 `http://localhost:8080`
- 修改环境变量后已重启前端开发服务

### 2. 页面提示“后端服务连接失败”

通常表示后端未启动，或接口地址配置不正确。

请确认：

- 后端已监听 `8080`
- 前端代理目标仍是 `http://localhost:8080`
- 后端数据库连接正常

### 3. 登录后无法访问某些页面

系统有角色访问控制：

- 学生不能访问 `/admin/*`
- 管理员和教师不能访问 `/student/*`

### 4. 大 ID 显示或跳转异常

后端 Long ID 已按字符串返回，前端也按 `string` 处理。

如果接口又返回超大数值型 ID，可能重新出现精度丢失问题，需要优先检查后端 JSON 序列化配置。

### 5. 考试开始或提交失败

前端会直接展示后端返回的 message。

常见原因：

- 考试未到开始时间
- 考试已结束
- 考试已提交
- 当前账号没有权限

### 6. 成绩页没有题目明细

前端已兼容常见字段结构。如果页面提示接口未返回题目明细，需要检查后端成绩结果接口是否返回题目列表。

## 11. 项目目录说明

```text
exam-system-frontend
├─ src
│  ├─ api
│  │  ├─ request.ts              # Axios 基础封装
│  │  ├─ question.ts             # 管理端题库接口
│  │  ├─ exam.ts                 # 管理端考试接口
│  │  ├─ adminStudent.ts         # 管理端学生接口
│  │  ├─ adminExamRecord.ts      # 管理端考试记录接口
│  │  └─ studentExam.ts          # 学生考试流程接口
│  ├─ layouts
│  │  ├─ AdminLayout.vue
│  │  └─ StudentLayout.vue
│  ├─ router
│  │  └─ index.ts
│  ├─ stores
│  │  └─ user.ts
│  ├─ styles
│  │  └─ base.css
│  ├─ types
│  │  ├─ auth.ts
│  │  ├─ question.ts
│  │  ├─ exam.ts
│  │  ├─ adminStudent.ts
│  │  ├─ adminExamRecord.ts
│  │  └─ studentExam.ts
│  ├─ utils
│  │  └─ display.ts
│  ├─ views
│  │  ├─ LoginView.vue
│  │  ├─ admin
│  │  │  ├─ AdminHomeView.vue
│  │  │  ├─ QuestionManageView.vue
│  │  │  ├─ ExamManageView.vue
│  │  │  ├─ StudentManageView.vue
│  │  │  └─ AdminExamRecordListView.vue
│  │  └─ student
│  │     ├─ StudentHomeView.vue
│  │     ├─ StudentExamListView.vue
│  │     ├─ StudentExamPaperView.vue
│  │     └─ StudentExamResultView.vue
│  ├─ App.vue
│  └─ main.ts
├─ .env.development
├─ package.json
├─ tsconfig.json
└─ vite.config.ts
```

