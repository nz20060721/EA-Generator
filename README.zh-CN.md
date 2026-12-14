<div align="center">

# Sparx Enterprise Architect-Generator

**用 JSON 生成 UML 图，直接在 Enterprise Architect 中打开和编辑。**

把多张图放进一个工程，读回已有模型、比较版本，也可以让 Agent 通过 MCP 跑完整流程。

[下载 v0.5.0](https://github.com/nz20060721/Sparx-Enterprise-Architect-Generator/releases/tag/v0.5.0) · [成果展示](#成果展示) · [快速开始](#快速开始) · [智能布局](#v050-智能布局) · [Agent CLI 和 MCP](#agent-cli-和-mcp) · [English](README.md)

[![Maven CI](https://github.com/nz20060721/Sparx-Enterprise-Architect-Generator/actions/workflows/maven.yml/badge.svg?branch=main)](https://github.com/nz20060721/Sparx-Enterprise-Architect-Generator/actions/workflows/maven.yml)
[![MIT 许可证](https://img.shields.io/badge/license-MIT-267B78)](LICENSE)

</div>

## 成果展示

![在 Enterprise Architect 12 中渲染的汽车经销服务组件图，展示服务及其接口](examples/dealership-service-components.png)

*在 EA 12 中渲染的可编辑组件图。同一份[汽车经销服务 JSON](examples/dealership-service.json)包含这张组件图和另外六张图，可一次生成到同一工程。*

| 用例图 | 类图 |
| :---: | :---: |
| [![EA 12 中的汽车经销服务用例图](examples/dealership-service-use-cases.png)](examples/dealership-service-use-cases.png) | [![EA 12 中的汽车经销服务类图](examples/dealership-service-class-diagram.png)](examples/dealership-service-class-diagram.png) |
| [参与者与业务交互](examples/dealership-service-use-cases.json) | [类的属性、操作与关联](examples/dealership-service-class-diagram.json) |

### 同一套业务的四种新视图

下面四张预览都根据[同一份七图 JSON 模型](examples/dealership-service.json)绘制。点击图片可以查看原尺寸。

| 时序图 · 预约车辆服务 | 活动图 · 授权并完成维修 |
| :---: | :---: |
| [![车主发起预约，门户和服务平台查询经销系统并确认](examples/dealership-service-sequence.png)](examples/dealership-service-sequence.png) | [![服务顾问和技师在两个泳道协作，并按车主是否授权分支](examples/dealership-service-activity.png)](examples/dealership-service-activity.png) |
| 提交请求 → 预留维修工位 → 确认预约 | 接车 → 检查 → 授权或拒绝 → 交车 |

| 状态机图 · 维修工单生命周期 | 部署图 · 经销服务运行环境 |
| :---: | :---: |
| [![维修工单状态包括取消、质检和返工路径](examples/dealership-service-state-machine.png)](examples/dealership-service-state-machine.png) | [![服务 JAR 部署到 JVM，连接终端和后台服务器](examples/dealership-service-deployment.png)](examples/dealership-service-deployment.png) |
| 建单 → 授权 → 维修 → 质检，包含返工和取消路径 | 车主与顾问终端 → 经销服务 JVM → 管理和库存服务器 |

七张图分在同一原生工程的三个包中。已在 EA 12.0.1209 中逐张打开生成的 `.eap`，并用 CLI 确认生成的 `.qea` 和 `.qeax` 都包含七张图。

## 你可以用它做什么

| 我想做的事 | EA Generator 能交付什么 |
| --- | --- |
| 把需求画成 UML | 生成 `.eap`、`.qea` 或 `.qeax` 原生工程。支持七种 UML 图，可在同一个工程内按包组织。 |
| 控制节点摆放 | 用例图、类图和组件图支持自动排布、固定坐标、自定义尺寸，以及沿用已有工程的节点位置和尺寸。 |
| 读懂一个已有 EA 工程 | 用 `inspect` 只读查看图清单和统计，用 `export` 导出可读表的原始快照，或用 `export --ir` 取得可移植的模型 JSON。 |
| 审查模型变更 | 比较两个工程、快照或模型文件。把输入 JSON 放入 Git，就能像审代码一样审模型差异。 |
| 安全地改几个字段 | 对 QEA/QEAX 里的图名、元素名和元素备注先预览，再带备份事务写入，必要时用回执撤销。 |
| 与其他工具交换结构 UML | 导入导出 XMI 2.5.1，覆盖文档定义的用例、类、组件和部署模型子集。 |
| 把建模流程交给 Agent | 用返回结构化结果和错误的 CLI，或通过本地 MCP Server 调用 10 个工具。 |

## 快速开始

1. 安装 Java 17 或更高版本，解压 [v0.5.0 可运行 ZIP](https://github.com/nz20060721/Sparx-Enterprise-Architect-Generator/releases/download/v0.5.0/EA-Generator-0.5.0-bin.zip)，在解压目录运行下面的命令。
2. 先校验内置的汽车经销服务模型。这一步只需要 Java。

   ```sh
   java -jar ea-generator.jar validate examples/dealership-service.json --json
   ```

3. 放入你自己取得、已关闭且兼容的[空白 EA 模板](docs/usage.zh-CN.md#准备空白模板)。下面以 Jet 4 模板为例。工具会生成新文件并保留原模板。

   ```sh
   java -jar ea-generator.jar generate examples/dealership-service.json --template blank.eapx --output dealership.eap
   java -jar ea-generator.jar inspect dealership.eap --json
   ```

4. 用 Enterprise Architect 打开 `dealership.eap`，在 **Service Workflow**、**Domain Model** 和 **Integration Architecture** 三个包里就能找到并编辑七张图。生成 SQLite 工程时，换成兼容的 `.qea` 或 `.qeax` 空白模板，并使用对应的 SQLite 输出扩展名。

如果要从源码构建，用 JDK 17 和 Maven 执行 `mvn clean verify`，再把上述命令中的 JAR 路径换成 `target/ea-generator.jar`。编写自己的模型时，可以参考[示例](examples)、[JSON Schema](src/main/resources/schema/ea-generator.schema.json)和[模型格式说明](docs/model-format.md)。

## v0.5.0 智能布局

同一份[订单工作台模型](examples/layout-comparison.json)分别用 v0.4.0 和 v0.5.0 生成。两张预览根据生成的 EAP 文件中的节点坐标和关联绘制。新布局把用例与对应的参与者对齐，消除了这个示例里的连线交叉。

| v0.4.0 | v0.5.0 |
| :---: | :---: |
| [![旧布局中订单用例的关联线交叉](examples/layout-before.png)](examples/layout-before.png) | [![新布局中订单用例与对应参与者对齐](examples/layout-after.png)](examples/layout-after.png) |

在解压目录中放入自己的空白 Jet 4 模板，再运行下面的命令。[部分固定布局示例](examples/layout-pinned.json)把订单门户固定在 `(68, 70)`，尺寸设为 `250 × 100`，只指定订单服务的宽度，其余交给自动布局。

```sh
java -jar ea-generator.jar generate examples/layout-comparison.json --template blank.eapx --output orders.eap
java -jar ea-generator.jar generate examples/layout-pinned.json --template blank.eapx --output pinned.eap
java -jar ea-generator.jar generate examples/layout-comparison.json --template blank.eapx --output regenerated.eap --layout-from orders.eap
```

在节点中添加 `layout: {"x": 68, "y": 70, "width": 250, "height": 100}`。同时填写 `x` 和 `y` 可固定位置，宽、高可单独指定。所有节点都给出坐标时，生成器逐一照写。要沿用在 EA 中调整的布局，先保存并关闭旧工程，再通过 `--layout-from` 指定它。JSON 中明确给出的字段优先。[布局字段、策略与匹配规则](docs/model-format.md#diagram-layout)

## 预览已有工程的修改

假设 `order.qea` 是订单工程，`desired.json` 给 Customer 元素新增备注 `Customer places an order.`。先导出当前模型，把修改后的副本另存为 `desired.json`，再比较和预览。用 Bash 或 PowerShell 7 及以上运行下面的命令，确保导出的 JSON 使用 UTF-8。

```sh
java -jar ea-generator.jar export order.qea --ir > current.json
java -jar ea-generator.jar diff order.qea desired.json --json > changes.json
java -jar ea-generator.jar update order.qea changes.json --dry-run --json
```

实测中，预览返回 `dryRun: true`，字段是 `notes`，旧值是 `null`，新值是 `Customer places an order.`。预览前后的 QEA 文件逐字节一致。确认后可以用 `--backup` 应用符合条件的补丁，并保留回执供 `rollback` 使用。提交事务前会检查工程修订和字段旧值。[更新与回滚命令](docs/agent-cli.md#transactional-update)

## Agent CLI 和 MCP

给 Agent 模型需求、空白模板和输出路径。常用调用顺序是 `capabilities` → `validate` → `generate` → `inspect`。通过 `--json`，Agent 能直接读取输出路径和图清单，校验失败时也能定位有问题的字段。[CLI 接口和错误码](docs/agent-cli.md)

在 Codex 等本地 MCP 客户端中，用绝对路径配置 JAR 和项目工作区。

```toml
[mcp_servers.ea_generator]
command = "java"
args = ["-jar", "/path/to/ea-generator.jar", "mcp", "--workspace", "/path/to/ea-workspace"]
```

生成工程时，Agent 可以调用 `ea_validate`、`ea_generate` 和 `ea_inspect`。审查已有工程时，可以用 `ea_export`、`ea_diff` 和 `ea_update` 导出、比较并预览符合条件的更新。工具只访问配置的工作区。[工具参数和配置](docs/mcp.md)

用 GPT-6.2 Sol High 做了**两组配对试跑**。直接生成通过 **1/2**，调用 EA Generator 通过 **2/2**，两条路线的耗时中位数分别为 **90.8 秒**和 **12.4 秒**。通过与否根据独立数据库检查判定。[实验方法、逐次检查、token 记录和脚本](docs/benchmark.md)

## 兼容性与限制

| 工程格式 | 支持的操作 | 验证情况 |
| --- | --- | --- |
| Jet 4 `.eap` | 生成、检查、导出、对比 | **Verified（客户端实测）**。EA 12.0.1209 实测打开、编辑、保存和重开。 |
| SQLite `.qea` | 生成、检查、导出、对比、更新、回滚 | **Verified**。EA 17.2.0.1721（64 位，Build 1721）已验证本地 QEA。CLI 事务更新和回滚属于 **Database-tested（数据库级验证）**。 |
| SQLite `.qeax` | 生成、检查、导出、对比、更新、回滚 | **Verified**。同一 EA 版本已验证独立生成的本地 QEAX。CLI 事务更新和回滚属于 **Database-tested**。 |

两种 SQLite 格式都在 EA 17 中打开了经销服务示例的七张图，并显示了中文图书借阅示例。重启客户端后，组件的名称、位置、宽度和高度均保留，编辑后的工程也通过了 `inspect` 与 SQLite 完整性检查。保存用例图时，客户端对测试用例的宽度做了比例调整。其他 EA 16/17 构建及网络共享 QEAX 的并发访问仍为 **Unverified（未实测）**。[EA 17 验证报告与截图](docs/ea17-compatibility.md)

生成工程需要自行准备空白模板。事务更新只支持图名、元素名和元素备注。结构调整、布局修改和已有 Jet 工程写入超出当前更新范围。[XMI 约定](docs/model-format.md#xmi-profile)覆盖结构 UML。时序图、活动图和状态机图可使用 EA 工程或受支持的模型 JSON。

后续计划扩展可安全修改的模型内容，并用另一款 UML 客户端验证 XMI 互换。[技术细节](docs/technical.zh-CN.md) · [发布说明](https://github.com/nz20060721/Sparx-Enterprise-Architect-Generator/releases/tag/v0.5.0) · [第三方授权](THIRD-PARTY-NOTICES.txt)
