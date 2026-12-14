# Enterprise Architect 17 兼容性测试报告

2026-12-14 · Windows · Enterprise Architect **17.2.0.1721（64 位，Build 1721）** · 本地 30 Day Trial

**结论。** 独立生成的本地 QEA 和 QEAX 都通过真实客户端打开、激活图、检查元素及关系、编辑、保存、退出客户端、重开和数据库检查。两种格式都保留了组件的中文名称及四个矩形参数。保存用例图时，客户端对测试用例应用了宽高比例。同一行为也在 EA 原生创建的工程中复现。

**English summary.** Independently generated local QEA and QEAX files passed open, edit, save, client restart, reopen, and storage integrity checks in EA 17.2.0.1721 (64-bit, Build 1721). Both retained the component’s edited Chinese name and exact rectangle. EA applied the same proportional width to the edited use case in generated and native-authored projects.

## 环境和证据范围

- 从实际运行的 EA 17 可执行文件读取产品版本和文件版本，通过该进程的 `EA.Repository.LibraryVersion` 确认 Build 1721。此次使用独立的 64 位 EA 17 自动化注册。
- 生成器基线为提交 `6bf975b` 上的 v0.5.0。用 EA 17 安装附带的空白 `EABase.qea` 分别生成 QEA 和 QEAX。每个产物先做基线检查，再复制成可编辑的测试副本。测试完成后，模板和四个原始产物的 SHA-256 与生成时一致。
- **Verified** 指 EA 17 Build 1721 的本地客户端实测。**Database-tested** 指 Maven 回归或 SQLite 持久化与完整性检查。**Unverified** 指还没有对应的实际客户端或部署环境证据。[Sparx 文件型工程说明](https://www.sparxsystems.com/enterprise_architect_user_guide/17.2/the_model_repository/createamodeloverview.html)

## 客户端结果

通过真实 EA 客户端的公开自动化接口编辑。首次保存后退出进程，在另一个 EA 17 进程重开。两种格式分别检查了同样的两个项目。

| 项目 | QEA | QEAX |
| --- | --- | --- |
| [经销服务示例](../examples/dealership-service.json) | 1 个模型根、3 个子包、7 张图、62 个图元、60 条关系 | 同样的模型结构和计数，独立生成并打开 |
| [中文图书借阅示例](../examples/library.json) | 1 个中文模型根、1 个中文子包、1 张中文图、6 个图元、5 条关系，中文备注可读取 | 同样的模型结构和计数，独立生成并打开 |
| 组件移动、缩放与改名 | `Owner Portal` 改为「车主门户（EA 17 验证）」。矩形从 `(68, 232, 230, 78)` 改为 `(110, 249, 278, 100)`，重开后四个值及原 GUID 均保留 | 同样的编辑值和保留结果 |
| 中文用例移动、缩放与改名 | 「借阅图书」改为「借阅图书（EA 17 验证）」。请求矩形为 `(356, 87, 278, 98)`，重开实际为 `(356, 87, 147, 98)`，原 GUID 保留 | 同样的编辑值和保留结果 |

矩形顺序为 `(x, y, width, height)`，`y` 向下增加。两种格式的七张图都逐张激活，并按输入中的元素名称、关系两端和 EA 连接类型核对。

| UML 图 | 图元 | 关系 |
| --- | ---: | ---: |
| 用例图 | 15 | 12 |
| 类图 | 7 | 8 |
| 组件图 | 9 | 8 |
| 时序图 | 4 | 7 |
| 活动图 | 13 | 11 |
| 状态机图 | 8 | 9 |
| 部署图 | 6 | 5 |

### 实际客户端截图

点击查看原图。截图来自重开后的 EA 17 窗口，试用版水印由客户端绘制。

| QEA | QEAX |
| :---: | :---: |
| [![QEA 重开后的经销服务组件图](ea17-evidence/qea-component-reopened.png)](ea17-evidence/qea-component-reopened.png) | [![QEAX 重开后的经销服务组件图](ea17-evidence/qeax-component-reopened.png)](ea17-evidence/qeax-component-reopened.png) |
| [![QEA 重开后的中文借阅用例图](ea17-evidence/qea-library-reopened.png)](ea17-evidence/qea-library-reopened.png) | [![QEAX 重开后的中文借阅用例图](ea17-evidence/qeax-library-reopened.png)](ea17-evidence/qeax-library-reopened.png) |

## 用例宽度调整的复现与对照

1. 用中文借阅示例生成工程并复制，再用 EA 17 打开副本中的用例图。
2. 把「借阅图书」改名，将图元矩形设为 `(356, 87, 278, 98)`。调用 `DiagramObject.Update()`、`ReloadDiagram()` 和 `SaveDiagram()`，退出客户端并重开。
3. 重开后位置、高度及名称保留，宽度为 147，等于高度的 1.5 倍。在另一个空白 QEA 副本中，完全用 EA 接口原生创建包、用例图和用例并执行相同保存步骤。数据库在 `Update`、`ReloadDiagram` 后的宽度仍为 278，在 `SaveDiagram` 后变为 147，重开后仍为 147。

EA 原生工程复现了同一行为。Sparx 文档说明，关闭 `Allow elongated Use Cases` 时用例会按比例缩放。本次验证沿用客户端原有设置。[Sparx 对象显示选项](https://sparxsystems.com/enterprise_architect_user_guide/17.0/the_application_desktop/objectappearance.html)

## 生成与持久化检查

从仓库根目录执行以下命令。准备一份 EA 17 的空白模板作为 `blank.qea`。在 EA 中对文件名带 `roundtrip` 的测试副本做编辑。

```powershell
foreach ($format in @("qea", "qeax")) {
    foreach ($sample in @("dealership-service", "library")) {
        java -jar target/ea-generator.jar generate "examples/$sample.json" --template blank.qea --format $format --output "$sample-original.$format" --json
        Copy-Item -LiteralPath "$sample-original.$format" -Destination "$sample-roundtrip.$format"
        java -jar target/ea-generator.jar inspect "$sample-original.$format" --json
    }
}
```

完成 EA 编辑、重开并关闭文件后，对四份副本逐一运行 `inspect`。两种格式均识别为 SQLite，原始工程与对应副本的六张核心表计数和图清单一致。独立读取 SQLite 检查了关系两端、图元和图连线引用、重开的名称与矩形及元素 GUID。`PRAGMA integrity_check` 在四份副本上均为 `ok`，`PRAGMA foreign_key_check` 均无返回行。

| 每种格式的测试副本 | 含根的包行 | 含包对象的对象行 | 连接器 | 图 | 图元位置 | 图连线表 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 经销服务 | 4 | 65 | 60 | 7 | 62 | 53 |
| 中文图书借阅 | 2 | 7 | 5 | 1 | 6 | 5 |

EA 的时序消息在连接器表中保存。经销服务工程的 60 条连接器包含 7 条时序消息，因此图连线表中的 53 行符合预期。

## 自动化测试和未验证范围

- 使用 JDK 17 执行 `mvn clean verify`，**56 项通过，0 失败，0 错误，0 跳过**。`capabilities --json` 的回归断言同步核对两个 SQLite 扩展名的已验证版本。
- CLI 的 SQLite 事务更新和回滚属于数据库级验证。此次重开流程中的编辑由 EA 17 客户端执行。
- EA 16、其他 EA 17 Build、EA 17 打开 Jet 文件、其他平台以及网络共享 QEAX 的并发场景仍待实测。
