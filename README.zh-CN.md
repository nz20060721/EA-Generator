# EA Generator

[English](README.md) · 简体中文

**Agent First。从 JSON 模型生成可编辑的 Enterprise Architect 工程。** 把 Schema 交给 Agent，用命令行校验、生成并检查工程，再在 EA 中接着建模。

| 图类型 | 可表达内容 | 示例 |
| --- | --- | --- |
| 用例图 | 参与者、用例、关联、包含、扩展 | [用例图 IR](examples/use-case-ir.json) |
| 类图 | 类、属性、操作、参数和带多重度的关联 | [图书馆工程](examples/library-project.json) |
| 组件图 | 组件、接口、依赖和实现关系 | [组件图 IR](examples/component-ir.json) |

可生成单张图，也可用一份 [工程 JSON](examples/library-project.json) 把三种图放进同一个 EA 工程。

## 快速开始

安装 JDK 17 或更高版本和 Maven，在仓库根目录执行。把 `blank.eapx` 换成自己的兼容空白 Jet 4.0 模板路径。[获取空白模板](docs/usage.zh-CN.md#准备空白模板)

```sh
mvn clean verify
java -jar target/ea-generator.jar validate examples/library-project.json
java -jar target/ea-generator.jar generate examples/library-project.json --template blank.eapx --output library.eap
java -jar target/ea-generator.jar inspect library.eap
```

在 EA 中打开 `library.eap`。**Library → Architecture** 下是类图和组件图，借阅用例图在单独的包中。

![从 EA 12 实际导出的图书馆服务组件图](examples/component-ea12.png)

## 格式与验证

- **`.eap`** 使用空白 Jet 4.0 `.eap` 或 `.eapx` 模板。混合示例已在 **EA 12.0.1209** 中打开并检查。组件名称和位置经修改、保存、重新打开后仍然保留。
- **`.qea` / `.qeax`** 使用空白 SQLite 模板。自动化测试覆盖生成和数据库回读，EA 16/17 客户端待验证。
- 请自行准备有权使用的空白模板。生成只需要 Java 和模板，查看与编辑使用 EA。

让 Agent 从 `capabilities --json` 和 `capabilities --schema --json` 开始。四条命令均提供带版本号的 JSON 响应。[Agent CLI 契约](docs/agent-cli.md) · [JSON Schema](src/main/resources/schema/ea-generator.schema.json) · [兼容性](docs/technical.zh-CN.md)

**路线图** — 活动图与时序图、更多模型读取能力、模型交换与增量更新。

[更新日志](CHANGELOG.md) · [MIT 许可证](LICENSE) · [第三方许可声明](THIRD-PARTY-NOTICES.txt)
