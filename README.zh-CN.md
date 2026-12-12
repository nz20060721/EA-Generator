<div align="center">

# EA Generator

**把 JSON 生成可编辑的 Enterprise Architect 工程，再用 CLI 或 MCP 读回、比较和修改。**

[快速开始](#快速开始) · [Agent CLI 和 MCP](#agent-cli-和-mcp) · [兼容性](#兼容性) · [English](README.md)

[![Maven CI](https://github.com/nz20060721/EA-Generator/actions/workflows/maven.yml/badge.svg?branch=main)](https://github.com/nz20060721/EA-Generator/actions/workflows/maven.yml)
[![MIT 许可证](https://img.shields.io/badge/license-MIT-267B78)](LICENSE)

</div>

## 从模型到 EA 工程

一个原生工程里可以同时放入**用例图、类图、组件图、时序图、活动图、状态机图和部署图**。同一份 JSON 可以用于 Jet 4 和 SQLite 模板。

![在 Enterprise Architect 12 中导出的汽车经销服务 UML 组件图](examples/dealership-service-components.png)

*汽车经销服务组件图，由 EA 12 渲染。[源模型](examples/dealership-service.json) · [包含四种新增图的订单履约示例](examples/order-fulfilment.json)*

## 快速开始

安装 JDK 17 和 Maven，构建 JAR，并准备兼容的[空白 EA 模板](docs/usage.zh-CN.md#准备空白模板)。

```sh
mvn clean verify
java -jar target/ea-generator.jar generate examples/order-fulfilment.json --template blank.eapx --output order.eap
java -jar target/ea-generator.jar export order.eap --ir
```

[JSON Schema](src/main/resources/schema/ea-generator.schema.json) 同时支持单图和混合工程。[模型格式与示例](docs/model-format.md)

## Agent CLI 和 MCP

| 要做的事 | 入口 |
| --- | --- |
| 探查能力并校验 JSON | `capabilities --json`、`validate MODEL.json --json` |
| 读取和比较工程 | `inspect`、`export`、`diff` |
| 预览、应用和撤销字段修改 | QEA/QEAX 支持 `update --dry-run`、`update --backup`、`rollback` |
| 交换结构 UML 模型 | `xmi-import`、`xmi-export` 支持用例、类、组件和部署 |
| 接入 Agent | `java -jar target/ea-generator.jar mcp --workspace PROJECT_DIR` |

[CLI 接口](docs/agent-cli.md) · [MCP 配置](docs/mcp.md) · [Agent 对照实验](docs/benchmark.md)

## 兼容性

| 格式 | 自动化验证 | Enterprise Architect 客户端 |
| --- | --- | --- |
| Jet 4 `.eap` | 生成、检查、导出、对比 | EA 12.0.1209 可打开和保存 Jet 4 工程 |
| SQLite `.qea`、`.qeax` | 生成、检查、导出、对比、更新、回滚 | EA 16/17 待验证 |

生成需要兼容的空白模板。增量更新支持元素名称、元素备注和图名称。XMI 支持文档中列出的结构模型子集。[兼容性细节](docs/technical.zh-CN.md) · [v0.4.0 发行说明](docs/release-v0.4.0.md)

## 后续计划

在 EA 16/17 验证 QEA/QEAX，扩展可安全修改的模型内容，并用另一款 UML 客户端核验 XMI 互换。
