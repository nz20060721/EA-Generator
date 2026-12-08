# EA Generator

[English](README.md) · 简体中文

EA Generator 把 JSON 转成 **Enterprise Architect（EA）里可编辑的 UML 用例图工程（`.eap`）**。打开工程后，可继续移动图元、调整连线和编辑元素属性。

**0.1.0 Alpha** 每份 JSON 生成一张用例图，输出 Jet 4.0 工程。项目作者已在启用 Jet 4.0 的 EA 12.0.1209 上验证。

## Windows 快速开始

1. 安装 Java 17 或更高版本。在 [0.1.0 Alpha 发布页](https://github.com/nz20060721/EA-Generator/releases/tag/v0.1.0-alpha)的附件（**Assets**）中下载 `EA-Generator-0.1.0-alpha-bin.zip`，然后解压。
2. 自行获取兼容的空白 Jet 4.0 EABase 模板。在 `generate.cmd` 同级新建 `templates` 文件夹，把模板放进去并命名为 `EABase-1220-Jet4.eapx`。见[模板获取方法](docs/usage.zh-CN.md#准备空白模板)。
3. 双击 `generate.cmd`，生成 `examples/library-generated.eap`。也可以把自己的 JSON 拖到 `generate.cmd` 上，在输入文件旁生成同名 `.eap`。
4. 用兼容的 EA 客户端打开生成的工程。使用 EA 12 时，先启用 Jet 4.0 并重启 EA。见[在 EA 12 中打开示例](docs/usage.zh-CN.md#在-ea-12-中打开示例)。

## JSON 示例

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
- [兼容性与技术说明](docs/technical.zh-CN.md)记录作者实测、模板 SHA-256、六张模型表和 Alpha 版限制。

## 许可证

项目自有源码使用 [MIT 许可证](LICENSE)。打包依赖适用各自的许可证，见[第三方声明](THIRD-PARTY-NOTICES.txt)。

源码与二进制发行包均提供示例 JSON。用户须自行取得空白 EABase 模板，在本地生成 `.eap`。Sparx 模板适用其权利人的条款，分发含有 Sparx 模板内容的文件前，请先确认适用授权。[Sparx Enterprise Architect 许可协议](https://sparxsystems.com/products/ea/17.2/eula.html)

EA Generator 是独立项目，与 Sparx Systems 无隶属、背书或赞助关系。
