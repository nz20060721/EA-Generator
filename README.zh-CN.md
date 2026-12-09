# EA Generator

[English](README.md) · 简体中文

EA Generator 把 JSON 转成包含一张 UML 用例图的 Enterprise Architect（EA）工程。**v0.2.0 Agent First** 加入版本化中间模型、JSON Schema、机器可读命令，以及与 Jet 4.0 并行的 SQLite 后端。

| 输出 | 存储格式 | 验证范围 |
| --- | --- | --- |
| `.qea`、`.qeax` | EA 16/17 使用的 SQLite 工程格式 | 已用自建模板验证数据库读写，尚未在 EA 16/17 中打开和编辑。 |
| `.eap` | Jet 4.0 | 已在 EA 12.0.1209 中打开 v0.2.0 生成的图书借阅工程，验证编辑后重新打开时修改仍然保留。 |

## Agent 快速开始

安装 JDK 17 或更高版本及 Maven，在仓库根目录运行 `mvn clean verify`。从 [Sparx Systems 仓库页面](https://sparxsystems.com/resources/repositories/)自行取得空白 SQLite 模板，或使用自己在 EA 中创建的兼容空白工程，将其保存为 `templates/EABase.qea`。

```powershell
java -jar target/ea-generator.jar capabilities --json
java -jar target/ea-generator.jar validate examples/use-case-ir.json --json
java -jar target/ea-generator.jar generate examples/use-case-ir.json --template templates/EABase.qea --output library.qea --json
java -jar target/ea-generator.jar inspect library.qea --json
```

见 [Agent 调用说明](docs/agent-cli.md)、[JSON Schema](src/main/resources/schema/ea-generator-use-case.schema.json)及[更新记录](CHANGELOG.md)。

## Windows Jet 4.0 快速开始

1. 按上文构建 v0.2.0。旧的 [0.1.0 Alpha 发布页](https://github.com/nz20060721/EA-Generator/releases/tag/v0.1.0-alpha)仍提供 Jet 用法对应的二进制 ZIP。
2. 自行获取兼容的空白 Jet 4.0 EABase 模板。在 `generate.cmd` 同级新建 `templates` 文件夹，把模板放进去并命名为 `EABase-1220-Jet4.eapx`。见[模板获取方法](docs/usage.zh-CN.md#准备空白模板)。
3. 双击 `generate.cmd`，生成 `examples/library-generated.eap`。也可以把自己的 JSON 拖到 `generate.cmd` 上，在输入文件旁生成同名 `.eap`。
4. 用兼容的 EA 客户端打开生成的工程。使用 EA 12 时，先启用 Jet 4.0 并重启 EA。见[在 EA 12 中打开示例](docs/usage.zh-CN.md#在-ea-12-中打开示例)。

## 旧版 JSON 示例

将下面的内容保存为 UTF-8 编码的 `.json` 文件，即可生成一个参与者、一个用例和一条关联。

```json
{
  "model": "图书借阅系统",
  "packageName": "借阅用例",
  "diagram": "图书借阅用例图",
  "actors": [{ "id": "reader", "name": "读者" }],
  "useCases": [{ "id": "borrow", "name": "借阅图书" }],
  "relationships": [{ "type": "association", "from": "reader", "to": "borrow" }]
}
```

随包附带的[图书借阅示例](examples/library.json)还演示了包含（`include`）和扩展（`extend`）。下图是完整示例在 EA 12 中的实际导出结果。

![在 Enterprise Architect 12 中导出的图书借阅用例图](examples/library-ea12.png)

## 文档

- [使用指南](docs/usage.zh-CN.md)包括模板获取、EA 12 打开步骤、JSON 字段、源码构建和命令行用法。
- [兼容性与技术说明](docs/technical.zh-CN.md)记录存储行为和两个版本的客户端实测。

## 许可证

项目自有源码使用 [MIT 许可证](LICENSE)。打包依赖适用各自的许可证，见[第三方声明](THIRD-PARTY-NOTICES.txt)。

源码提供示例 JSON 和自建测试数据。用户须自行取得兼容的空白 EABase 模板，在本地生成工程。分发含有 Sparx 模板内容的文件前，请先确认适用授权。[Sparx Enterprise Architect 许可协议](https://sparxsystems.com/products/ea/17.2/eula.html)

EA Generator 是独立项目，与 Sparx Systems 无隶属、背书或赞助关系。
