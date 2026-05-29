# 在线考试系统模块业务逻辑说明

## 1. 登录与鉴权模块

相关代码：
- `auth.service.impl.AuthServiceImpl`
- `common.util.JwtUtil`
- `config.JwtAuthenticationFilter`
- `config.SecurityConfig`

业务逻辑：
- 用户通过 `/auth/login` 提交用户名和密码。
- 后端根据用户名查询 `sys_user`，再使用 BCrypt 校验密码。
- 校验用户启用状态和删除标记。
- 登录成功后生成 JWT，JWT 中保存 `userId`、`username`、`role`。
- 后续请求通过 `Authorization: Bearer token` 携带身份。
- JWT 过滤器在请求进入 Controller 前解析 token、查询用户，并设置 `UserContext` 和 Spring Security 上下文。

## 2. 用户与学生管理模块

相关代码：
- `user.controller.StudentAdminController`
- `user.service.impl.StudentAdminServiceImpl`
- `user.entity.SysUser`

业务逻辑：
- 学生账号统一存储在 `sys_user` 表。
- 管理员可以新增、编辑、启用、禁用、重置密码、删除学生账号。
- 新增学生时角色固定为 `STUDENT`。
- 不允许通过学生管理接口创建或操作管理员账号。
- 密码沿用登录模块的 BCrypt 加密方式。
- 删除学生使用逻辑删除，不影响历史考试记录。

## 3. 题库管理模块

相关代码：
- `question.controller.AdminQuestionController`
- `question.service.impl.QuestionServiceImpl`
- `question.entity.Question`
- `question.entity.QuestionOption`

业务逻辑：
- 管理员或老师可以维护题库。
- 支持单选题、多选题、判断题、填空题。
- 新增或修改题目时校验题型、难度、分值、答案和选项。
- 单选题答案必须是已有选项。
- 多选题答案按英文逗号分隔，每个答案都必须存在于选项中。
- 判断题答案只能是 `TRUE` 或 `FALSE`，可自动生成判断选项。
- 填空题不保存选项。

## 4. 学生查看题库模块

相关代码：
- `question.controller.StudentQuestionController`
- `question.service.impl.QuestionServiceImpl`

业务逻辑：
- 学生只能查看启用且未删除的题目。
- 支持按题型、难度、关键词分页查询。
- 学生端不会返回标准答案。
- 选择题返回选项，填空题返回空选项列表。

## 5. 题目批量导入模块

相关代码：
- `question.controller.QuestionImportController`
- `question.service.impl.QuestionImportServiceImpl`
- `question.importer.QuestionImportParser`

业务逻辑：
- 管理员或老师上传 `.xlsx` 文件批量导入题目。
- 使用 Apache POI 读取第一个 Sheet。
- 第一行作为表头，从第二行开始读取题目数据。
- 每一行独立校验，采用部分成功策略。
- 校验成功的行写入 `question` 和 `question_option`。
- 单行写入使用独立事务，避免题目写入成功但选项写入失败。
- 系统提供 `/admin/questions/import/template` 下载标准模板。

## 6. 管理端考试管理模块

相关代码：
- `exam.controller.AdminExamController`
- `exam.service.impl.ExamServiceImpl`
- `exam.entity.Exam`
- `exam.entity.ExamQuestionRule`

业务逻辑：
- 管理员或老师可以创建考试草稿。
- 考试包含开始时间、结束时间、考试时长、及格分和抽题规则。
- 总分根据抽题规则自动计算。
- 只有草稿状态考试可以修改。
- 发布考试前会校验题库数量是否满足抽题规则。
- 发布后考试状态变为 `PUBLISHED`。
- 已发布考试可以手动结束，状态变为 `FINISHED`。

## 7. 学生考试列表模块

相关代码：
- `exam.controller.StudentExamController`
- `exam.service.impl.StudentExamServiceImpl`

业务逻辑：
- 学生只能看到已发布且未删除的考试。
- 系统根据当前时间计算考试时间状态。
- 系统根据学生考试记录计算学生记录状态。
- 列表和详情会返回考试抽题规则，但不返回管理端敏感字段。

## 8. 开始考试与试卷生成模块

相关代码：
- `exam.service.impl.PaperGenerateServiceImpl`
- `record.entity.ExamRecord`
- `record.entity.ExamRecordQuestion`
- `record.entity.ExamRecordQuestionOption`

业务逻辑：
- 学生点击开始考试后，后端校验考试是否存在、是否发布、是否在考试时间内。
- 如果学生已有已提交记录，不允许重复考试。
- 如果学生已有作答中记录，则直接返回已有试卷，不重新抽题。
- 如果没有记录，则创建 `exam_record`。
- 系统按抽题规则从题库随机抽题。
- 抽中的题目和选项分别写入快照表。
- 快照保证老师后续修改题库不会影响已生成试卷。

## 9. 获取当前试卷与保存答案模块

相关代码：
- `exam.controller.StudentExamController`
- `exam.service.impl.PaperGenerateServiceImpl`

业务逻辑：
- 学生刷新答题页时，通过记录 ID 获取当前试卷。
- 试卷数据只从快照表读取，不重新抽题。
- 获取试卷时不返回标准答案。
- 保存答案时校验考试记录属于当前学生。
- 只有 `DOING` 状态可以保存答案。
- 保存答案只更新 `student_answer`，不判分。

## 10. 提交考试与自动判分模块

相关代码：
- `exam.service.impl.PaperGenerateServiceImpl`

业务逻辑：
- 学生提交考试时，系统校验记录存在、属于当前学生、状态为 `DOING`。
- 从 `exam_record_question` 查询题目快照。
- 使用快照中的 `standardAnswer` 和 `studentAnswer` 判分。
- 单选题、判断题要求答案完全一致。
- 多选题按逗号分隔、去空格、排序后比较集合。
- 填空题默认 trim 后精确匹配。
- 每题更新 `isCorrect` 和 `actualScore`，最后汇总总分并更新考试记录。

## 11. 学生成绩结果模块

相关代码：
- `exam.service.impl.PaperGenerateServiceImpl`

业务逻辑：
- 学生只能查看自己的考试结果。
- 只有 `SUBMITTED` 或 `AUTO_SUBMITTED` 状态可以查看结果。
- 结果包含总分、及格分、是否通过、提交时间。
- 结果明细来自题目快照和选项快照。
- 考试提交后可以返回标准答案和判分结果。

## 12. 管理端考试记录与成绩模块

相关代码：
- `record.service.impl.AdminExamRecordServiceImpl`
- `exam.controller.AdminExamController`

业务逻辑：
- 管理端可以查看某场考试的学生考试记录。
- 支持按学生用户名、真实姓名、记录状态、是否通过筛选。
- 成绩列表按提交时间倒序展示，未提交记录排后。
- 详情页展示学生答卷明细。
- 管理端详情不重新判分，只读取提交时保存的结果。

## 13. 成绩批量导出模块

相关代码：
- `record.controller.AdminExamRecordExportController`
- `record.service.impl.AdminExamRecordExportServiceImpl`

业务逻辑：
- 管理员或老师可以导出某场考试下所有考试记录。
- 默认导出成绩汇总 Sheet。
- `includeDetail=true` 时额外导出答题明细 Sheet。
- 题目明细来自快照表，不查原题库，不重新判分。
- Excel 中 Long ID 按文本写入，避免精度和科学计数法问题。

## 14. 公共结果与异常处理模块

相关代码：
- `common.result.Result`
- `common.result.PageResult`
- `common.exception.BusinessException`
- `common.exception.GlobalExceptionHandler`

业务逻辑：
- 所有 Controller 返回统一 `Result<T>`。
- 分页数据使用统一 `PageResult<T>`。
- 业务异常使用 `BusinessException`。
- 参数校验异常返回 400。
- 未登录返回 401。
- 权限不足返回 403。
- 未知异常返回 500 并打印日志。

## 15. Long ID 字符串化模块

相关代码：
- `config.JacksonConfig`

业务逻辑：
- 后端主键使用 Long。
- 前端 JavaScript Number 无法安全表示大 Long。
- 全局 Jackson 配置将 `Long.class` 和 `long` 序列化为字符串。
- 避免前端详情查询时 ID 精度丢失。
