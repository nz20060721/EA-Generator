# 使用指南

[项目首页](../README.zh-CN.md) · [English](usage.md)

## 准备空白模板

生成 `.qea` 或 `.qeax` 时，自行准备兼容的空白 SQLite 工程，或从 [Sparx Systems 仓库页面](https://sparxsystems.com/resources/repositories/)取得 **Base Project (QEA) - SQLite**。用作模板前，请在 EA 中关闭该工程。完整命令见 [Agent 调用示例](agent-cli.md)。

### Jet 4.0

生成器需要可写的空白 Jet 4.0 EABase 模板。发行包提供生成器和示例 JSON。模板须由用户从 Sparx Systems 获取，或使用自己已有的兼容空白模板。

1. 在 [Sparx 官方资源页](https://sparxsystems.com/resources/repositories/)的 **Schema 1220** 部分找到 **Base Project (EAPX) - Microsoft Jet 4.0**，下载 `eabase-1220-jet4.zip`，解压得到 `EABase_JET4.eapx`。
2. 使用 Windows 脚本时，把文件放到 `generate.cmd` 同级的 `templates` 文件夹，命名为 `EABase-1220-Jet4.eapx`。使用自备的兼容空白模板时，也可以放到同一路径。使用命令行时，可直接指定兼容的 `.eap` 或 `.eapx` 模板路径。

如果解压官方 ZIP 时遇到校验错误，请向 Sparx Systems 获取有效下载，或使用已有的兼容空白模板。

用 `inspect` 可以查看文件格式和模型表行数。空白模板的 `t_package` 应有一条根模型包记录，其余五张[模型表](technical.zh-CN.md#模型表)应为空。Jet 3.x 模板和已有模型的工程均不适用。

## 在 EA 12 中打开示例

1. 在汉化版 EA 12 中选择「工具 → 选项 → 通用」，勾选「使用 JET 4.0 - 需要重新启动EA」，退出并重开 EA。[Sparx 对 EA 12.1 及更早版本的说明](https://sparxsystems.com/support/faq/modelingfaq.html)
2. 在 EA 开始页选择「打开文件」，打开 `examples/library-generated.eap`。
3. 在「项目浏览器」展开「图书借阅系统 → 借阅用例」，双击「图书借阅用例图」。

生成工程只需 Java 和空白模板。查看和编辑工程需要安装兼容的 EA 客户端。

## JSON 输入

请将输入保存为 UTF-8。可以从[多图工程](../examples/library-project.json)、[单张组件图](../examples/component-ir.json)或[单张用例图](../examples/use-case-ir.json)开始。IR v1 格式见 [JSON Schema](../src/main/resources/schema/ea-generator.schema.json) 和 [CLI 契约](agent-cli.md)。

下表说明继续兼容的旧版 [`examples/library.json`](../examples/library.json)。该格式生成一张用例图。

| 字段 | 内容 |
| --- | --- |
| `model`、`packageName`、`diagram` | 模型根、包和图的名称。名称须为非空白的单行文本，最长 255 个字符。 |
| `actors`、`useCases` | 参与者和用例数组，各至少一项。每项需包含在两个数组中均唯一的 `id` 和名称 `name`，备注 `notes` 和布局 `layout` 可省略。 |
| `relationships` | 关系数组。每项包含 `type`、`from` 和 `to`，后两项引用两个不同的元素 ID。没有关系时填 `[]`。 |

| 关系类型 | 起点和终点 |
| --- | --- |
| `association` | 连接一个参与者和一个用例，顺序不限。 |
| `include` | 从基础用例指向被包含的用例。 |
| `extend` | 从扩展用例指向被扩展的用例。 |

元素 ID 须为非空白文本，首尾不可有空白。重复关系会被拒绝，交换两端后重复填写同一条关联也算重复。

自动布局把参与者和用例分别排列在画布两侧，并按它们的关联调整顺序。添加 `layout` 可以固定一个节点的坐标或指定尺寸。在 EA 中可以继续移动图元、重排连线和编辑元素属性。[布局字段与重新生成](model-format.md#diagram-layout)

## 从源码构建

安装 JDK 17 或更高版本及 Maven，在仓库根目录执行以下命令。

```sh
mvn clean verify
```

构建产物为 `target/ea-generator.jar`。在 Windows 下，`generate.cmd` 优先使用这个 JAR，再查找脚本同级的 `ea-generator.jar`。二进制 ZIP 在解压后的根目录提供这个 JAR。

## 命令行

在二进制解压目录运行以下命令，可以检查模板、指定输出路径并检查生成的工程。从源码构建时，将 `ea-generator.jar` 换成 `target/ea-generator.jar`。

```powershell
java -jar ea-generator.jar inspect templates/EABase-1220-Jet4.eapx
java -jar ea-generator.jar generate examples/library.json templates/EABase-1220-Jet4.eapx examples/another-library.eap
java -jar ea-generator.jar inspect examples/another-library.eap
```

Jet 工程的输出文件名以 `.eap` 结尾，SQLite 工程使用 `.qea` 或 `.qeax`。所在目录必须已存在。目标文件已存在时，生成器会报错并保留该文件。
