# EA Generator

[![Maven CI](https://github.com/nz20060721/EA-Generator/actions/workflows/maven.yml/badge.svg?branch=main&event=push)](https://github.com/nz20060721/EA-Generator/actions/workflows/maven.yml)
[![最新正式版](https://img.shields.io/github/v/release/nz20060721/EA-Generator?label=release)](https://github.com/nz20060721/EA-Generator/releases/latest)
[![MIT 许可证](https://img.shields.io/github/license/nz20060721/EA-Generator?label=license)](LICENSE)
[![Java 17+](https://img.shields.io/badge/Java-17%2B-ED8B00)](docs/usage.zh-CN.md#从源码构建)

[English](README.md) · 简体中文

**Agent First。从 JSON 模型生成可编辑的 Enterprise Architect 工程。** 把 Schema 交给 Agent，用命令行校验、生成并检查工程，再在 EA 中接着建模。

| 图类型 | 可表达内容 | 示例输入 |
| --- | --- | --- |
| [用例图](#用例图) | 参与者、用例、关联、包含、扩展 | [预约与维修用例](examples/dealership-service-use-cases.json) |
| [类图](#类图) | 类、属性、操作、参数和带多重度的关联 | [维修工单领域模型](examples/dealership-service-class-diagram.json) |
| [组件图](#组件图) | 组件、接口、依赖和实现关系 | [经销商系统集成](examples/dealership-service-components.json) |

可生成单张图，也可用一份 [工程 JSON](examples/dealership-service.json) 把三种图放进同一个 EA 工程。

## 快速开始

安装 JDK 17 或更高版本和 Maven，在仓库根目录执行。把 `blank.eapx` 换成自己的兼容空白 Jet 4.0 模板路径。[获取空白模板](docs/usage.zh-CN.md#准备空白模板)

```sh
mvn clean verify
java -jar target/ea-generator.jar validate examples/dealership-service.json
java -jar target/ea-generator.jar generate examples/dealership-service.json --template blank.eapx --output dealership-service.eap
java -jar target/ea-generator.jar inspect dealership-service.eap
```

在 EA 中打开 `dealership-service.eap`。[汽车售后工程示例](examples/dealership-service.json)把三张图分别放在业务流程、领域模型和系统集成三个包下。

```text
Dealership Service and Repair
├── 01 Service Workflow
│   └── Dealership Service and Repair Use Cases
├── 02 Domain Model
│   └── Repair Order and Authorization Domain
└── 03 Integration Architecture
    └── Dealership Service Integration
```

## 示例图集

三张英文图均来自同一个汽车售后工程，已在 Enterprise Architect 12.0.1209 中整理布局并导出。

### 用例图

车主预约保养并授权报价，服务顾问负责接车和更新报价，技师进行多点检查并在维修前核对授权范围。[独立用例图输入](examples/dealership-service-use-cases.json)

![汽车售后用例图，包含车主、服务顾问和技师](examples/dealership-service-use-cases.png)

### 类图

预约、维修工单和检查发现分别建模。客户授权关联到具体报价版本，未提前预约的车辆也能建立维修工单。[独立类图输入](examples/dealership-service-class-diagram.json)

![汽车售后类图，展示维修工单、报价版本、客户授权与多重度](examples/dealership-service-class-diagram.png)

### 组件图

车主门户、服务顾问工作台和技师平板通过同一个售后业务接口访问平台。平台对接经销商管理系统的维修工单接口和配件库存系统的可用量接口。[独立组件图输入](examples/dealership-service-components.json)

![汽车售后组件图，展示售后服务平台、维修工单接口和配件可用量接口](examples/dealership-service-components.png)

## 格式与验证

- **`.eap`** 使用空白 Jet 4.0 `.eap` 或 `.eapx` 模板。汽车售后示例已在 **EA 12.0.1209** 中打开并导出。
- **`.qea` / `.qeax`** 使用空白 SQLite 模板。自动化测试覆盖生成和数据库回读，EA 16/17 客户端待验证。
- 请自行准备有权使用的空白模板。生成只需要 Java 和模板，查看与编辑使用 EA。

让 Agent 从 `capabilities --json` 和 `capabilities --schema --json` 开始。四条命令均提供带版本号的 JSON 响应。[Agent CLI 契约](docs/agent-cli.md) · [JSON Schema](src/main/resources/schema/ea-generator.schema.json) · [兼容性](docs/technical.zh-CN.md)

**路线图** — 活动图与时序图、更多模型读取能力、模型交换与增量更新。

[更新日志](CHANGELOG.md) · [MIT 许可证](LICENSE) · [第三方许可声明](THIRD-PARTY-NOTICES.txt)
