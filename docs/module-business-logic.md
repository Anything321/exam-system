# 在线考试系统模块业务逻辑详细说明

本文档用于说明在线考试系统后端各模块的业务逻辑、关键接口、涉及的数据表、核心校验点和设计原因。适合用于项目复盘、面试讲解、答辩准备和后续维护。

项目整体采用前后端分离架构：

- 后端：Spring Boot + Spring Security + JWT + MyBatis-Plus
- 前端：Vue 3 + TypeScript
- 数据库：MySQL
- 通信方式：REST API
- 统一返回：`Result<T>`
- 分页返回：`PageResult<T>`
- 登录鉴权：JWT
- 主键策略：MyBatis-Plus `ASSIGN_ID`
- Long ID 返回：Jackson 全局转 String，避免前端精度丢失

## 1. 登录与鉴权模块

相关代码：

- `auth.controller.AuthController`
- `auth.service.impl.AuthServiceImpl`
- `common.util.JwtUtil`
- `config.JwtAuthenticationFilter`
- `config.SecurityConfig`
- `common.context.UserContext`
- `common.context.LoginUser`

主要接口：

- `POST /auth/login`
- `GET /auth/current-user`

涉及数据表：

- `sys_user`

### 登录流程

用户在登录页输入用户名和密码后，前端调用 `/auth/login`。

后端处理流程：

1. `AuthController` 接收 `LoginDTO`。
2. `AuthServiceImpl.login()` 根据用户名查询 `sys_user`。
3. 如果用户不存在，返回“用户名或密码错误”。
4. 使用 `PasswordEncoder.matches()` 校验明文密码和数据库中的 BCrypt 密文。
5. 校验用户状态：
   - `status = 1` 才允许登录
   - `del_flag = 0` 才允许登录
6. 调用 `JwtUtil.generateToken()` 生成 JWT。
7. 返回 `LoginVO`，包含：
   - token
   - userId
   - username
   - realName
   - role

### JWT 内容

JWT 中写入以下信息：

- `userId`
- `username`
- `role`
- 签发时间
- 过期时间

这些信息用于后续接口鉴权和获取当前登录用户。

### 请求鉴权流程

除登录接口外，受保护接口都需要请求头：

```http
Authorization: Bearer <token>
```

`JwtAuthenticationFilter` 在请求进入 Controller 前执行：

1. 从请求头读取 `Authorization`。
2. 判断是否是 `Bearer` token。
3. 调用 `JwtUtil.validateToken()` 校验 token 是否有效。
4. 从 token 中解析 `userId`。
5. 根据 `userId` 查询 `sys_user`。
6. 校验用户是否存在、是否启用、是否未删除。
7. 构造 `LoginUser`，写入 `UserContext`。
8. 设置 Spring Security 的 `Authentication`。
9. 请求结束后清理 `UserContext` 和 `SecurityContextHolder`。

### 权限控制

`SecurityConfig` 中按路径控制角色：

- `/auth/login` 放行
- `/auth/current-user` 需要登录
- `/student/**` 只允许 `STUDENT`
- `/admin/**` 默认允许 `TEACHER`、`ADMIN`
- `/admin/students/**` 只允许 `ADMIN`
- 未登录返回 401
- 权限不足返回 403

### 设计原因

使用 JWT 的原因：

- 前后端分离项目更适合无状态认证
- 后端不需要保存 Session
- token 中携带用户角色，方便接口鉴权
- 前端只需要保存 token 并在请求头中携带

## 2. 用户与学生管理模块

相关代码：

- `user.controller.StudentAdminController`
- `user.service.StudentAdminService`
- `user.service.impl.StudentAdminServiceImpl`
- `user.entity.SysUser`
- `user.dto.StudentCreateDTO`
- `user.dto.StudentUpdateDTO`
- `user.dto.StudentStatusDTO`
- `user.dto.StudentQueryDTO`
- `user.vo.StudentVO`

主要接口：

- `GET /admin/students/page`
- `POST /admin/students`
- `PUT /admin/students/{studentId}`
- `PUT /admin/students/{studentId}/status`
- `PUT /admin/students/{studentId}/password/reset`
- `DELETE /admin/students/{studentId}`

涉及数据表：

- `sys_user`

### 业务背景

系统第一版不做开放注册，不允许学生自主注册。学生账号由管理员维护。

这样设计的原因：

- 在线考试系统通常需要统一管理学生身份
- 避免学生随意注册多个账号
- 方便老师或管理员维护班级、账号、状态
- 保证考试记录和学生身份绑定可靠

### 新增学生逻辑

管理员新增学生时：

1. 校验用户名不能为空。
2. 校验用户名唯一。
3. 校验学号唯一。
4. 密码为空时默认 `123456`。
5. 使用 BCrypt 加密密码。
6. 角色固定为 `STUDENT`。
7. 状态为空时默认启用。
8. 保存学号、手机号、邮箱等信息。
9. 写入 `sys_user`。

### 编辑学生逻辑

编辑学生时：

1. 根据 `studentId` 查询用户。
2. 校验用户必须存在。
3. 校验用户角色必须是 `STUDENT`。
4. 不允许修改角色。
5. 不允许修改用户名。
6. 不允许通过编辑接口修改密码。
7. 支持修改：
   - realName
   - studentNo
   - phone
   - email
   - status

### 启用与禁用

通过状态接口修改 `status`：

- `1` 表示启用
- `0` 表示禁用

禁用后的学生不能继续登录。

### 重置密码

重置密码时：

1. 校验目标用户是学生。
2. 不允许操作管理员账号。
3. 密码重置为 `123456`。
4. 使用 BCrypt 加密后保存。

### 删除学生

删除学生采用逻辑删除：

- 设置 `del_flag = 1`
- 不物理删除考试记录

这样可以保留历史考试数据，避免成绩统计和审计数据丢失。

## 3. 管理端题库管理模块

相关代码：

- `question.controller.AdminQuestionController`
- `question.service.QuestionService`
- `question.service.impl.QuestionServiceImpl`
- `question.entity.Question`
- `question.entity.QuestionOption`
- `question.dto.QuestionCreateDTO`
- `question.dto.QuestionUpdateDTO`
- `question.dto.QuestionQueryDTO`
- `question.vo.QuestionVO`
- `question.vo.QuestionOptionVO`

主要接口：

- `POST /admin/questions`
- `PUT /admin/questions/{id}`
- `DELETE /admin/questions/{id}`
- `GET /admin/questions/{id}`
- `GET /admin/questions/page`

涉及数据表：

- `question`
- `question_option`

### 题型设计

系统支持四种题型：

- `SINGLE`：单选题
- `MULTIPLE`：多选题
- `JUDGE`：判断题
- `FILL`：填空题

题型字段使用字符串保存，避免枚举映射复杂化，前后端统一约定枚举值。

### 新增题目逻辑

新增题目时：

1. 校验题型是否合法。
2. 校验难度是否合法。
3. 校验分值大于 0。
4. 校验答案必填。
5. 根据不同题型校验选项和答案。
6. 保存 `question`。
7. 如果是选择题或判断题，保存 `question_option`。
8. 如果是填空题，不保存选项。
9. 使用事务保证题目和选项一致。

### 单选题校验

单选题要求：

- 至少 2 个选项
- 选项 key 不能为空
- 选项内容不能为空
- 选项 key 不能重复
- 答案必须等于某一个选项 key

示例：

- 选项：A、B、C、D
- 答案：A

### 多选题校验

多选题要求：

- 至少 2 个选项
- 答案用英文逗号分隔，例如 `A,C`
- 每个答案都必须存在于选项 key 中
- 保存前去掉多余空格

### 判断题校验

判断题要求：

- 答案只能是 `TRUE` 或 `FALSE`
- 如果前端没有传选项，后端自动生成：
  - `TRUE` 正确
  - `FALSE` 错误

### 填空题校验

填空题要求：

- 答案必填
- 不需要选项
- 即使前端传了选项，后端也不保存

### 删除题目逻辑

删除题目采用逻辑删除：

- 删除 `question`
- 同时删除对应 `question_option`

不会物理删除数据。

## 4. 学生查看题库模块

相关代码：

- `question.controller.StudentQuestionController`
- `question.service.impl.QuestionServiceImpl`
- `question.dto.StudentQuestionQueryDTO`
- `question.vo.StudentQuestionVO`
- `question.vo.StudentQuestionOptionVO`

主要接口：

- `GET /student/questions/page`
- `GET /student/questions/{id}`

涉及数据表：

- `question`
- `question_option`

### 业务逻辑

学生查看题库时，只能看到：

- 未删除题目
- 启用状态题目，即 `status = 1`

分页查询支持：

- 题型筛选
- 难度筛选
- 题干关键词搜索
- 分页参数

### 数据安全

学生查看题库不能返回标准答案。

`StudentQuestionVO` 不包含：

- `answer`
- `createUserId`
- `delFlag`

这样可以避免学生在未考试前直接看到答案。

### 当前注意点

学生端返回了 `analysis` 字段。如果产品设计要求“只有提交后才能看解析”，后续可以从学生题库 VO 中隐藏解析。

## 5. 题目批量导入模块

相关代码：

- `question.controller.QuestionImportController`
- `question.service.QuestionImportService`
- `question.service.impl.QuestionImportServiceImpl`
- `question.importer.QuestionImportParser`
- `question.importer.QuestionExcelRow`
- `question.vo.QuestionImportResultVO`
- `question.vo.QuestionImportFailVO`

主要接口：

- `GET /admin/questions/import/template`
- `POST /admin/questions/import`

涉及数据表：

- `question`
- `question_option`

### 模板下载逻辑

模板下载接口使用 Apache POI 生成 `.xlsx` 文件。

模板表头：

- 题型
- 难度
- 题干
- 分值
- 标准答案
- 解析
- 选项A
- 选项B
- 选项C
- 选项D
- 选项E
- 选项F

接口直接返回文件流，不返回 JSON。

### 导入流程

题目导入流程：

1. 前端上传 `.xlsx` 文件。
2. 后端使用 `WorkbookFactory.create(file.getInputStream())` 读取文件。
3. 默认读取第一个 Sheet。
4. 跳过第一行表头。
5. 空行跳过。
6. 每一行解析成 `QuestionExcelRow`。
7. 每一行独立校验。
8. 校验成功则写入题目和选项。
9. 校验失败则记录失败明细。
10. 最终返回总行数、成功数、失败数和失败列表。

### 部分成功策略

批量导入采用部分成功策略：

- 某一行失败，不影响其他行
- 每一行使用独立事务
- 一行中题目保存成功但选项保存失败时，该行整体回滚
- 不会出现题目存在但选项缺失的半成品

### 题型兼容

导入时支持中文和英文题型：

- `SINGLE`、`单选题`、`单选`
- `MULTIPLE`、`多选题`、`多选`
- `JUDGE`、`判断题`、`判断`
- `FILL`、`填空题`、`填空`

最终统一保存为英文枚举值。

## 6. 管理端考试管理模块

相关代码：

- `exam.controller.AdminExamController`
- `exam.service.ExamService`
- `exam.service.impl.ExamServiceImpl`
- `exam.entity.Exam`
- `exam.entity.ExamQuestionRule`
- `exam.dto.ExamCreateDTO`
- `exam.dto.ExamUpdateDTO`
- `exam.dto.ExamRuleDTO`
- `exam.vo.ExamVO`
- `exam.vo.ExamRuleVO`

主要接口：

- `POST /admin/exams`
- `PUT /admin/exams/{id}`
- `GET /admin/exams/{id}`
- `GET /admin/exams/page`
- `POST /admin/exams/{id}/publish`
- `POST /admin/exams/{id}/finish`

涉及数据表：

- `exam`
- `exam_question_rule`
- `question`

### 创建考试草稿

创建考试时：

1. 校验考试名称不能为空。
2. 校验开始时间和结束时间。
3. 校验开始时间必须早于结束时间。
4. 校验考试时长大于 0。
5. 校验及格分不能小于 0。
6. 校验抽题规则不能为空。
7. 根据抽题规则计算总分。
8. 保存考试，状态为 `DRAFT`。
9. 保存抽题规则。

### 抽题规则

每条规则包含：

- 题型
- 题目数量
- 每题分数
- 难度，可为空

总分计算公式：

```text
totalScore = sum(questionCount * scorePerQuestion)
```

### 修改考试

只有草稿状态考试可以修改。

修改时：

1. 校验考试存在。
2. 校验状态必须是 `DRAFT`。
3. 更新考试基础信息。
4. 删除旧抽题规则。
5. 重建新抽题规则。
6. 重新计算总分。

### 发布考试

发布考试前会校验题库数量是否足够。

校验条件：

- 题型匹配
- 状态启用
- 未删除
- 如果规则指定难度，则难度也必须匹配

如果可用题目数量不足，则不允许发布。

发布成功后：

- 考试状态变为 `PUBLISHED`

### 结束考试

已发布考试可以手动结束。

- `DRAFT` 不允许结束
- `PUBLISHED` 可以结束
- `FINISHED` 重复结束直接返回

## 7. 学生考试列表模块

相关代码：

- `exam.controller.StudentExamController`
- `exam.service.StudentExamService`
- `exam.service.impl.StudentExamServiceImpl`
- `exam.vo.StudentExamVO`
- `exam.vo.StudentExamRuleVO`

主要接口：

- `GET /student/exams/page`
- `GET /student/exams/{id}`

涉及数据表：

- `exam`
- `exam_question_rule`
- `exam_record`

### 可见考试规则

学生只能看到：

- 已发布考试
- 未删除考试

不显示：

- 草稿考试
- 已删除考试

### 考试时间状态

根据当前时间判断：

- 当前时间早于开始时间：`NOT_START`
- 当前时间在开始和结束之间：`IN_PROGRESS`
- 当前时间晚于结束时间：`ENDED`

### 学生考试记录状态

根据当前学生和考试 ID 查询 `exam_record`：

- 未开始：`EXAM_NOT_START`
- 已结束且没有记录：`EXAM_ENDED`
- 进行中且没有记录：`NOT_STARTED`
- 有作答中记录：`DOING`
- 有已提交记录：`SUBMITTED`
- 有自动提交记录：`AUTO_SUBMITTED`

## 8. 开始考试与随机抽题模块

相关代码：

- `exam.service.PaperGenerateService`
- `exam.service.impl.PaperGenerateServiceImpl`
- `exam.vo.ExamPaperVO`
- `exam.vo.ExamPaperQuestionVO`
- `exam.vo.ExamPaperOptionVO`

主要接口：

- `POST /student/exams/{examId}/start`

涉及数据表：

- `exam`
- `exam_question_rule`
- `question`
- `question_option`
- `exam_record`
- `exam_record_question`
- `exam_record_question_option`

### 开始考试流程

学生点击开始考试后：

1. 获取当前登录学生 ID。
2. 校验考试存在。
3. 校验考试状态为 `PUBLISHED`。
4. 校验当前时间在考试时间范围内。
5. 查询当前学生是否已有考试记录。
6. 如果已提交，不允许重复考试。
7. 如果已有 `DOING` 记录且已有快照，直接返回原试卷。
8. 如果已有 `DOING` 记录但快照为空，认为是半成品，清理后重新生成。
9. 如果没有记录，则创建 `exam_record`。
10. 按抽题规则随机抽题。
11. 保存题目快照和选项快照。
12. 返回试卷。

### 为什么要保存快照

保存快照的原因：

- 学生开始考试后，试卷必须固定
- 刷新页面不能重新抽题
- 老师后续修改题库不能影响已生成试卷
- 提交判分要基于考试当时的标准答案

### 防重复生成

系统通过两层机制防止重复生成：

- 代码中先查询是否已有考试记录
- 数据库中有 `exam_id + student_id` 唯一索引

如果并发点击导致唯一索引冲突，系统会重新查询已有记录并返回已有试卷。

## 9. 获取当前试卷与保存答案模块

相关代码：

- `exam.service.impl.PaperGenerateServiceImpl`
- `record.dto.AnswerSaveDTO`
- `record.dto.QuestionAnswerDTO`

主要接口：

- `GET /student/exams/records/{recordId}/paper`
- `PUT /student/exams/records/{recordId}/answers`

涉及数据表：

- `exam`
- `exam_record`
- `exam_record_question`
- `exam_record_question_option`

### 获取当前试卷

获取当前试卷时：

1. 校验考试记录存在。
2. 校验考试记录属于当前学生。
3. 校验考试记录状态为 `DOING`。
4. 查询题目快照。
5. 查询选项快照。
6. 计算剩余时间。
7. 返回试卷。

该接口不会重新抽题。

### 保存答案

保存答案时：

1. 校验考试记录存在。
2. 校验考试记录属于当前学生。
3. 校验状态为 `DOING`。
4. 校验当前时间没有超过截止时间。
5. 校验每个 `recordQuestionId` 都属于当前试卷。
6. 根据题型校验答案格式。
7. 更新 `student_answer`。

保存答案时不会判分，也不会修改 `is_correct` 和 `actual_score`。

## 10. 提交考试与自动判分模块

相关代码：

- `exam.service.impl.PaperGenerateServiceImpl`
- `record.vo.ExamSubmitResultVO`
- `record.vo.QuestionSubmitResultVO`

主要接口：

- `POST /student/exams/records/{recordId}/submit`

涉及数据表：

- `exam`
- `exam_record`
- `exam_record_question`

### 提交流程

学生提交考试时：

1. 获取当前学生 ID。
2. 校验考试记录存在。
3. 校验考试记录属于当前学生。
4. 校验考试状态为 `DOING`。
5. 查询试卷题目快照。
6. 遍历每道题自动判分。
7. 更新每道题的判分结果。
8. 汇总总分。
9. 更新考试记录状态为 `SUBMITTED`。
10. 保存提交时间。
11. 返回提交结果。

### 判分规则

单选题：

- 学生答案和标准答案完全一致得满分
- 否则 0 分

判断题：

- 学生答案和标准答案完全一致得满分
- 否则 0 分

多选题：

- 标准答案和学生答案都按英文逗号分隔
- 去掉空格
- 排序后集合完全一致才得满分
- 不做半分

填空题：

- 前后 trim
- 精确匹配得满分
- 暂不做模糊匹配

### 事务保证

提交判分使用事务。

如果任一道题更新失败，或考试记录更新失败，整体回滚。

## 11. 学生查看成绩模块

相关代码：

- `exam.service.impl.PaperGenerateServiceImpl`
- `record.vo.ExamResultVO`
- `record.vo.ExamResultQuestionVO`
- `record.vo.ExamResultOptionVO`

主要接口：

- `GET /student/exams/records/{recordId}/result`

涉及数据表：

- `exam`
- `exam_record`
- `exam_record_question`
- `exam_record_question_option`

### 查询逻辑

学生查看成绩时：

1. 获取当前学生 ID。
2. 查询考试记录。
3. 校验考试记录属于当前学生。
4. 校验考试记录状态必须是 `SUBMITTED` 或 `AUTO_SUBMITTED`。
5. 查询考试信息。
6. 查询题目快照。
7. 查询选项快照。
8. 返回成绩汇总和每题明细。

### 返回内容

成绩汇总包括：

- recordId
- examId
- examName
- status
- totalScore
- passScore
- passed
- submitTime

题目明细包括：

- 题干
- 题型
- 题目分值
- 学生答案
- 标准答案
- 是否正确
- 实际得分
- 选项快照

### 数据隔离

学生只能查看自己的考试结果。

后端不会信任前端传入的学生 ID，而是从 `UserContext` 获取当前登录学生 ID。

## 12. 管理端考试记录与成绩模块

相关代码：
- `record.service.AdminExamRecordService`
- `record.service.impl.AdminExamRecordServiceImpl`
- `record.dto.AdminExamRecordQueryDTO`
- `record.vo.AdminExamRecordPageVO`
- `record.vo.AdminExamRecordDetailVO`

主要接口：

- `GET /admin/exams/{examId}/records/page`
- `GET /admin/exams/records/{recordId}`

涉及数据表：

- `exam`
- `exam_record`
- `exam_record_question`
- `exam_record_question_option`
- `sys_user`

### 成绩列表逻辑

管理端查看某场考试的成绩列表：

1. 校验考试存在。
2. 查询该考试下的考试记录。
3. 查询学生信息。
4. 支持按学生用户名或真实姓名搜索。
5. 支持按记录状态筛选。
6. 支持按是否通过筛选。
7. 按提交时间倒序，未提交排后。
8. 返回分页结果。

### 成绩详情逻辑

管理端查看某条考试记录详情：

1. 查询考试记录。
2. 查询考试信息。
3. 查询学生信息。
4. 查询题目快照。
5. 查询选项快照。
6. 返回答卷详情。

管理端详情可以看到标准答案，但不会重新判分。

## 13. 成绩批量导出模块

相关代码：

- `record.controller.AdminExamRecordExportController`
- `record.service.AdminExamRecordExportService`
- `record.service.impl.AdminExamRecordExportServiceImpl`

主要接口：

- `GET /admin/exams/{examId}/records/export`

涉及数据表：

- `exam`
- `exam_record`
- `exam_record_question`
- `sys_user`

### 导出逻辑

导出成绩时：

1. 根据 `examId` 查询考试。
2. 查询该考试下所有考试记录。
3. 查询学生信息。
4. 生成 Excel 文件。
5. 默认生成成绩汇总 Sheet。
6. 如果 `includeDetail=true`，额外生成答题明细 Sheet。
7. 直接返回文件流。

### Sheet1：成绩汇总

包含：

- 考试ID
- 考试名称
- 考试状态
- 记录ID
- 学生ID
- 用户名
- 学生姓名
- 记录状态
- 总分
- 及格分
- 是否通过
- 开始时间
- 提交时间

### Sheet2：答题明细

包含：

- 考试ID
- 考试名称
- 记录ID
- 学生ID
- 用户名
- 学生姓名
- 题号
- 题型
- 题干
- 题目分值
- 学生答案
- 标准答案
- 是否正确
- 实际得分
- 解析

题目明细来自快照表，不查原题库，不重新判分。

## 14. 公共返回与异常处理模块

相关代码：

- `common.result.Result`
- `common.result.PageResult`
- `common.exception.BusinessException`
- `common.exception.GlobalExceptionHandler`

### 统一返回

所有普通接口统一返回：

```json
{
  "code": 200,
  "message": "成功",
  "data": {}
}
```

这样前端可以通过统一拦截器处理响应。

### 统一异常

异常处理规则：

- `BusinessException` 返回业务错误
- 参数校验异常返回 400
- 未登录返回 401
- 权限不足返回 403
- 未知异常返回 500

未知异常会打印完整日志，方便排查。

## 15. Long ID 字符串化模块

相关代码：

- `config.JacksonConfig`

### 问题背景

后端使用 MyBatis-Plus 雪花 ID，类型是 Long。

这类 ID 可能超过 JavaScript 的安全整数范围。

如果前端用 Number 保存，会出现精度丢失。例如：

```text
205422438617124865
```

可能被前端转换成错误数字，导致详情查询失败。

### 解决方案

全局配置 Jackson：

- `Long.class` 序列化为 String
- `Long.TYPE` 序列化为 String

这样所有接口返回的 Long ID 都是字符串。

前端也应该用 string 类型保存 ID，禁止 `Number(id)`。

## 16. 试卷快照设计总结

试卷快照是本系统最核心的设计之一。

涉及表：

- `exam_record`
- `exam_record_question`
- `exam_record_question_option`

### 为什么不能直接查题库

如果学生考试时直接查题库表，会有问题：

- 老师修改题干后，学生历史试卷会变化
- 老师修改答案后，历史判分可能不一致
- 老师删除选项后，学生答卷无法还原

### 快照保存内容

开始考试时保存：

- 原题 ID
- 题型
- 题干
- 分值
- 标准答案
- 学生答案
- 是否正确
- 实际得分
- 题目排序
- 选项内容

这样可以保证：

- 试卷生成后固定
- 刷新页面不会重新抽题
- 提交判分有稳定依据
- 成绩详情可以还原当时试卷

## 17. 事务设计总结

系统中需要事务的场景：

- 新增题目和选项
- 修改题目并重建选项
- 创建考试并保存抽题规则
- 修改考试并重建抽题规则
- 开始考试生成记录和快照
- 保存答案
- 提交考试并判分
- 批量导入题目的单行写入

事务的主要目标：

- 避免半成品数据
- 保证主表和子表一致
- 保证考试记录和题目快照一致
- 保证判分结果和总分一致

## 18. 权限与数据隔离总结

系统中权限分为三类：

- `STUDENT`
- `TEACHER`
- `ADMIN`

权限控制分两层：

1. Spring Security 按接口路径控制角色。
2. Service 层按业务数据做归属校验。

例如学生查看考试结果：

- 路径权限保证只有学生能访问
- Service 层校验 `exam_record.student_id` 必须等于当前登录学生 ID

这样即使学生猜到别人的 `recordId`，也无法查看别人的成绩。
