# EA Generator 0.1.0 Alpha

用 Java 17 和 Jackcess 5.0.0 从 UTF-8 JSON 生成 Enterprise Architect 可编辑的 Jet 4.0 `.eap`。此预览版每份 JSON 生成一张用例图。生成端需要 Java 与空白模板，在 EA 中查看或编辑需要安装兼容的 EA 客户端。

## 快速开始

1. 安装 Java 17 或更高版本。使用二进制 ZIP 时，解压后即可使用根目录的 `ea-generator.jar`。从源码开始时，在项目根目录使用 JDK 17 或更高版本及 Maven 执行 `mvn clean package`，得到 `target/ea-generator.jar`。
2. 自行取得空白 Jet 4.0 EABase。可在 Sparx 的官方资源页找到 Schema 1220 的 `Base Project (EAPX) - Microsoft Jet 4.0`，下载文件名为 `eabase-1220-jet4.zip`，内含 `EABase_JET4.eapx`。也可以使用你已有的兼容空白模板。将模板放到项目内新建的 `templates` 文件夹，文件名设为 `EABase-1220-Jet4.eapx`。如果官方 ZIP 解压时报校验错误，请向 Sparx 获取有效下载，或改用你已有的兼容空白模板。 [Sparx 官方资源页](https://sparxsystems.com/resources/repositories/)
3. Windows 下双击 `generate.cmd`，用 `examples/library.json` 生成 `examples/library-generated.eap`。也可把自己的 JSON 拖到脚本上，在输入文件旁生成同名 `.eap`。目标文件已存在时，生成器会提示换名。脚本优先使用 `target/ea-generator.jar`，其次使用二进制 ZIP 根目录的 JAR。
4. 在汉化版 EA 12 选择「工具 → 选项 → 通用」，勾选「使用 JET 4.0 -需要重新启动EA」，退出并重开 EA。在开始页用「打开文件」打开 `library-generated.eap`。在「项目浏览器」展开「图书借阅系统 → 借阅用例」，双击「图书借阅用例图」。 [Sparx 关于 EA 12.1 及更早版本的说明](https://sparxsystems.com/support/faq/modelingfaq.html)

需要指定模板或输出路径时，可以从二进制解压目录运行以下命令。使用源码构建时，将命令中的 `ea-generator.jar` 换成 `target/ea-generator.jar`。

```powershell
java -jar ea-generator.jar inspect templates/EABase-1220-Jet4.eapx
java -jar ea-generator.jar generate examples/library.json templates/EABase-1220-Jet4.eapx examples/another-library.eap
java -jar ea-generator.jar inspect examples/another-library.eap
```

空白模板应有一个根模型包，且其余五张核心模型表为空。`inspect` 可列出格式和表行数。Jet 3.x 模板和已经含有模型的工程不适用。

## JSON 字段

以 `examples/library.json` 为起点。首版每个文件生成一个模型根、一个包和一张用例图。

| 字段 | 内容 |
| --- | --- |
| `model`、`packageName`、`diagram` | 模型根、包、图的名称 |
| `actors`、`useCases` | 参与者和用例列表，各至少一项。每项包含全局唯一的 `id`、`name`，可选 `notes` |
| `relationships` | 关系列表。每项包含 `type`、`from` 和 `to`，后两项引用元素的 `id`。没有关系时填 `[]` |

- `association` 连接一个参与者和一个用例。
- `include` 从基础用例指向被包含用例。
- `extend` 从扩展用例指向被扩展的用例。

参与者和用例按输入顺序分别排列在画布两侧，连线由 EA 渲染。在 EA 里可以移动图元、重排连线和编辑元素属性。

## 模板与兼容性实测

| 文件 | Jackcess 检测结果 | 实测表现 |
| --- | --- | --- |
| EA 12.0.1209 附带的 `EABase.eap`、`EAExample.eap` | `V1997 [VERSION_3]` | 能读取。对空白模板副本修改根包名称时，Jackcess 拒绝写入 |
| 预览版用于测试的 Schema 1220 Jet 4.0 空白模板 | `V2000 [VERSION_4]` | 能写入并重新读取，含中文名称 |
| 从 `examples/library.json` 生成的图书借阅工程 | `V2000 [VERSION_4]` | 项目作者在 EA 12.0.1209 启用 Jet 4.0 后验证了打开、编辑、保存及重新打开 |

预览版测试所用模板文件的 SHA-256 为 `EFD3F7EF3997DE7041CD53CDCFF69DCC91B05E6FECF752926ECCA7B0F1AFBD0F`。这里记录的是测试文件的哈希。 [Sparx 的 Jet 4.0 说明](https://sparxsystems.com/downloads/whitepapers/EA_Deployment.bak.pdf#page=19) · [Jackcess 格式支持](https://jackcess.sourceforge.io/faq.html)

生成器在模板副本上写入六张模型表，成功后才交付输出文件。六张表的列名、字段类型和自动编号设置均与本机 EA 12 模板一致。

| 表 | 示例内容 |
| --- | --- |
| `t_package` | 根模型及子包 |
| `t_object` | 子包的对应元素、2 个参与者、4 个用例 |
| `t_diagram` | 1 张 `Use Case` 图 |
| `t_diagramobjects` | 6 个图元的位置，纵坐标按 EA 的负值约定存储 |
| `t_connector`、`t_diagramlinks` | 3 条关联、1 条包含、1 条扩展，每条都有图上连线 |

用 Jackcess 重新读取并检查了包层级、中文名称、图元矩形、关系两端和连线引用。此前也在 EA 12.0.1209 通过自动化接口读取了 6 个图元和 5 条连线，导出了 `examples/library-ea12.png`，并验证元素名称和位置修改在重开后保留。EA 自动化接口仅用于这项验证。

## 许可证

本项目自有源码使用 [MIT 许可证](LICENSE)。打包的 Jackcess、Jackson、SLF4J 等依赖适用各自的许可证，见 [第三方声明](THIRD-PARTY-NOTICES.txt)。

Sparx 的 EABase 模板适用其权利人的条款。源码及二进制发行包提供示例 JSON，由用户在本地用自行取得的模板生成 `.eap`。分发包含 Sparx 模板内容的文件前，请先确认适用授权。 [Sparx Enterprise Architect 许可协议](https://sparxsystems.com/products/ea/17.2/eula.html)
