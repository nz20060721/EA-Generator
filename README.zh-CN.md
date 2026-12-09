# EA Generator

**Built for agents, not just humans.**

EA Generator 是一款以 **Agent First** 为设计理念的工具，可将结构化 JSON 转成可编辑的 Enterprise Architect（EA）工程，每次生成**一张 UML 用例图**。Agent 和脚本可以通过带版本号的 JSON 命令行接口查询能力、校验模型、生成工程和检查数据库结构。生成过程无需 EA 桌面客户端或界面自动化。

[English](README.md) · 简体中文

[![main 分支 Maven CI](https://github.com/nz20060721/EA-Generator/actions/workflows/maven.yml/badge.svg?branch=main)](https://github.com/nz20060721/EA-Generator/actions/workflows/maven.yml)
[![GitHub 发布版本](https://img.shields.io/github/v/release/nz20060721/EA-Generator?include_prereleases&sort=semver)](https://github.com/nz20060721/EA-Generator/releases)
[![MIT 许可证](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![Java 17+](https://img.shields.io/badge/Java-17%2B-orange.svg)](pom.xml)

## 快速开始

1. 准备 JDK 17 或更高版本和 Maven，在仓库根目录运行 `mvn clean verify`，构建 `target/ea-generator.jar`。
2. 自行取得有权使用的兼容空白 SQLite EA 工程。在 EA 中关闭该工程，再将其放到 `templates/EABase.qea`。获取渠道和要求见[空白模板指南](docs/usage.zh-CN.md#准备空白模板)。
3. 在仓库根目录依次执行下列命令。如果 `library.qea` 已存在，请使用新的输出文件名。

```sh
java -jar target/ea-generator.jar capabilities --json
java -jar target/ea-generator.jar validate examples/use-case-ir.json --json
java -jar target/ea-generator.jar generate examples/use-case-ir.json --template templates/EABase.qea --output library.qea --json
java -jar target/ea-generator.jar inspect library.qea --json
```

在 Windows 上生成 Jet 4.0 工程时，按[模板设置说明](docs/usage.zh-CN.md#jet-40)操作，再双击 `generate.cmd` 生成 `examples/library-generated.eap`，也可以把自己的 JSON 拖到脚本上。用 EA 12 打开前，请[启用 Jet 4.0 并重启 EA](docs/usage.zh-CN.md#在-ea-12-中打开示例)。[0.1.0 Alpha 预发布页](https://github.com/nz20060721/EA-Generator/releases/tag/v0.1.0-alpha)保留了仅支持 Jet 的旧版二进制 ZIP。

## Agent 集成

读取进程退出码，并将标准输出按 UTF-8 JSON 解析。使用 `--json` 时，CLI 已处理的错误会返回 `ok: false`，调用方可按 `error.code` 处理。生成成功后，将 `generate` 返回的 `result.output` 传给 `inspect`。[Agent CLI 契约](docs/agent-cli.md)说明了响应字段、退出码和失败示例。

```sh
java -jar target/ea-generator.jar capabilities --schema --json
python examples/agent-workflow.py examples/use-case-ir.json templates/EABase.qea agent-library.qeax
```

第一条命令在 `result.schema` 中返回 [JSON Schema](src/main/resources/schema/ea-generator-use-case.schema.json)。[Python 示例](examples/agent-workflow.py)仅使用标准库，并从生成响应读取工程路径。[AGENTS.md](AGENTS.md)提供仓库工作指引，[llms.txt](llms.txt)提供文档索引。

## 架构

```mermaid
flowchart TD
    Client["Agent 或开发者"] --> Input["用例模型 JSON"]
    Input --> Validator["ModelInput 校验并转换为 IR v1"]
    Validator --> Writer["EaModelWriter 将模型映射到 EA 数据表"]
    Writer --> Jet["Jet 4.0 后端"]
    Writer --> SQLite["SQLite 后端"]
    JetTemplate["用户自备的 Jet 4.0 空白模板"] --> Jet
    SQLiteTemplate["用户自备的 SQLite 空白模板"] --> SQLite
    Jet --> EAP[".eap 工程"]
    SQLite --> QEA[".qea 或 .qeax 工程"]
    EAP --> Inspect["inspect 返回数据库格式和各表行数"]
    QEA --> Inspect
```

## 格式与验证范围

| 输出 | 存储格式 | 验证范围 |
| --- | --- | --- |
| `.eap` | Jet 4.0 | 已在 EA 12.0.1209 中打开并编辑 v0.2.0 生成的图书借阅工程，重新打开后修改仍保留。 |
| `.qea`、`.qeax` | SQLite | 已使用自建模板通过数据库自动化测试。尚未在 EA 16/17 中验证打开和编辑。 |

实测细节见[兼容性与技术说明](docs/technical.zh-CN.md)。[使用指南](docs/usage.zh-CN.md)涵盖模板获取、两种输入格式和 Windows 启动脚本。[旧版图书借阅示例](examples/library.json)演示了关联、包含（`include`）和扩展（`extend`）三种关系。下图从 EA 12 导出。

![在 Enterprise Architect 12 中导出的图书借阅用例图](examples/library-ea12.png)

## 路线图

以下是待探索的方向，具体范围和时间待定。

- 在 EA 16 和 17 中验证 SQLite 工程的打开、编辑和重新打开。
- 评估新增 UML 图类型，以及读取和增量修改现有工程的可行性。
- 在 CLI 契约积累更多 Agent 使用经验后，探索 MCP 集成。

已实现的功能见[更新记录](CHANGELOG.md)。

## 许可证

项目自有源码使用 [MIT 许可证](LICENSE)。打包依赖适用各自的许可证，见[第三方声明](THIRD-PARTY-NOTICES.txt)。

仓库提供示例 JSON 和自建测试数据。本地生成工程需要自行取得有权使用的兼容空白 EA 模板。分发含 Sparx 模板内容的文件前，请确认适用授权。见 [Sparx Enterprise Architect 许可协议](https://sparxsystems.com/products/ea/17.2/eula.html)。

EA Generator 是独立项目，与 Sparx Systems 无隶属、背书或赞助关系。
