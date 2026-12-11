# EA Generator

[![Maven CI](https://github.com/nz20060721/EA-Generator/actions/workflows/maven.yml/badge.svg?branch=main&event=push)](https://github.com/nz20060721/EA-Generator/actions/workflows/maven.yml)
[![最新正式版](https://img.shields.io/github/v/release/nz20060721/EA-Generator?label=release)](https://github.com/nz20060721/EA-Generator/releases/latest)
[![MIT 许可证](https://img.shields.io/github/license/nz20060721/EA-Generator?label=license)](LICENSE)
[![Java 17+](https://img.shields.io/badge/Java-17%2B-ED8B00)](docs/usage.zh-CN.md#从源码构建)

[English](README.md) · 简体中文

**Agent First。从 JSON 模型生成可编辑的 Enterprise Architect 工程。** 把 Schema 交给 Agent，用命令行校验、生成并检查工程，再在 EA 中接着建模。

| 图类型 | 可表达内容 | 示例输入 |
| --- | --- | --- |
| [用例图](#用例图) | 参与者、用例、关联、包含、扩展 | [用例图 IR](examples/use-case-ir.json) |
| [类图](#类图) | 类、属性、操作、参数和带多重度的关联 | [图书馆工程](examples/library-project.json) |
| [组件图](#组件图) | 组件、接口、依赖和实现关系 | [组件图 IR](examples/component-ir.json) |

可生成单张图，也可用一份 [工程 JSON](examples/library-project.json) 把三种图放进同一个 EA 工程。

## 快速开始

安装 JDK 17 或更高版本和 Maven，在仓库根目录执行。把 `blank.eapx` 换成自己的兼容空白 Jet 4.0 模板路径。[获取空白模板](docs/usage.zh-CN.md#准备空白模板)

```sh
mvn clean verify
java -jar target/ea-generator.jar validate examples/library-project.json
java -jar target/ea-generator.jar generate examples/library-project.json --template blank.eapx --output library.eap
java -jar target/ea-generator.jar inspect library.eap
```

在 EA 中打开 `library.eap`。[图书馆工程示例](examples/library-project.json)将三张图组织在两个包下。

```text
Library
├── Architecture
│   ├── Library services     （组件图）
│   └── Library domain       （类图）
└── 借阅用例
    └── 图书借阅用例图          （用例图）
```

## 示例图集

下方三张示例图均由 Enterprise Architect 12.0.1209 实际导出。

### 用例图

读者可以借书和还书。借阅包含资格校验，逾期处理是还书用例的扩展。此图展示独立的[旧版用例图示例](examples/library.json)。

![图书借阅用例图，含读者、图书管理员及包含和扩展关系](examples/library-ea12.png)

### 类图

`Reader` 有借阅卡号，可关联零到多条借阅记录。`Loan` 的续借操作接收一个整数参数。[图书馆工程输入](examples/library-project.json)

![图书馆类图，展示卡号属性、续借操作以及一对多关联](examples/library-class-ea12.png)

### 组件图

借阅服务台依赖目录查询接口，目录服务实现这个接口。[组件图输入](examples/component-ir.json)

![图书馆组件图，展示两个组件与目录查询接口之间的依赖和实现关系](examples/component-ea12.png)

## 格式与验证

- **`.eap`** 使用空白 Jet 4.0 `.eap` 或 `.eapx` 模板。混合示例已在 **EA 12.0.1209** 中打开并检查。组件名称和位置经修改、保存、重新打开后仍然保留。
- **`.qea` / `.qeax`** 使用空白 SQLite 模板。自动化测试覆盖生成和数据库回读，EA 16/17 客户端待验证。
- 请自行准备有权使用的空白模板。生成只需要 Java 和模板，查看与编辑使用 EA。

让 Agent 从 `capabilities --json` 和 `capabilities --schema --json` 开始。四条命令均提供带版本号的 JSON 响应。[Agent CLI 契约](docs/agent-cli.md) · [JSON Schema](src/main/resources/schema/ea-generator.schema.json) · [兼容性](docs/technical.zh-CN.md)

**路线图** — 活动图与时序图、更多模型读取能力、模型交换与增量更新。

[更新日志](CHANGELOG.md) · [MIT 许可证](LICENSE) · [第三方许可声明](THIRD-PARTY-NOTICES.txt)
