# Agent CLI / Agent 调用

[English README](../README.md) · [简体中文 README](../README.zh-CN.md)

## Workflow / 调用顺序

1. Use `capabilities --json` to discover commands, output formats, response version, and exit codes. / 查询命令、输出格式、响应版本和退出码。
2. Use `capabilities --schema --json` to obtain JSON Schema in `result.schema`. Without `--json`, this command prints the schema itself. / 获取 JSON Schema，省略 `--json` 时直接输出 Schema。
3. Build a model using [IR v1](../examples/use-case-ir.json), then run `validate ... --json`. Its `result.model` is canonical IR, including when the input uses the v0.1 structure. / 校验模型，读取 `result.model` 获取统一 IR。
4. Use a closed, blank project that you obtained locally as the template. Call `generate` and pass the returned `result.output` to `inspect`. / 使用自行取得且已关闭的空白模板，从生成结果中取输出路径并检查。

```powershell
mvn clean verify
java -jar target/ea-generator.jar capabilities --json
java -jar target/ea-generator.jar capabilities --schema --json
java -jar target/ea-generator.jar validate examples/use-case-ir.json --json
java -jar target/ea-generator.jar generate examples/use-case-ir.json --template templates/EABase.qea --output library.qea --format qea --json
java -jar target/ea-generator.jar inspect library.qea --json
```

The [Python example](../examples/agent-workflow.py) uses only the standard library and runs the full sequence. / Python 示例只使用标准库，可直接调用完整流程。

```powershell
python examples/agent-workflow.py examples/use-case-ir.json templates/EABase.qea agent-library.qeax
```

Use matching template storage. SQLite accepts a blank `.qea` or `.qeax` template and produces either extension. Jet accepts a blank Jet 4.0 `.eap` or `.eapx` template and produces `.eap`. The suffix of the output selects the backend. When present, `--format` must match that suffix.

SQLite 支持空白 `.qea`、`.qeax` 模板和两种输出扩展名。Jet 使用空白 Jet 4.0 `.eap`、`.eapx` 模板，输出 `.eap`。命令按输出扩展名选择后端，若使用 `--format`，两者必须一致。

A blank template has empty element, diagram and relationship tables. SQLite accepts zero model packages or one root package. Jet requires one root package. / 空白模板的元素、图和关系表应为空。SQLite 允许没有模型包或只有一个根包，Jet 要求有一个根包。

## Response / 响应

With `--json`, stdout contains one UTF-8 JSON object per invocation. Use `ok` and the process exit code, and branch on `error.code` when `ok` is false. `error.path`, when present, is a JSON Pointer into the input. An empty pointer means the root. Message wording can change.

使用 `--json` 时，每次调用在标准输出返回一个 UTF-8 JSON 对象。按退出码和 `ok` 判断结果，失败时可按 `error.code` 分支处理。`error.path` 如存在，是指向输入字段的 JSON Pointer，空字符串表示根。消息内容可能调整。

```json
{"apiVersion":1,"ok":true,"command":"generate","result":{"format":"qea","backend":"sqlite","output":"C:/work/library.qea"}}
```

```json
{"apiVersion":1,"ok":false,"command":"validate","error":{"code":"INVALID_MODEL","message":"Source ID must identify an element.","path":"/relationships/0/from"}}
```

| Exit / 退出码 | Error code / 错误码 | Meaning / 含义 |
| --- | --- | --- |
| 0 | | Success / 成功 |
| 1 | `IO_ERROR` | File or other I/O error / 文件或其他读写错误 |
| 2 | `USAGE` | Invalid CLI arguments / 参数错误 |
| 3 | `INVALID_JSON`, `INVALID_MODEL`, `UNSUPPORTED_IR_VERSION` | Model needs correction / 需要修正模型 |
| 4 | `INVALID_PROJECT`, `INVALID_TEMPLATE` | Project unreadable or template unusable / 工程无法读取或模板不可用 |
| 5 | `OUTPUT_EXISTS` | Choose another destination / 输出已存在 |

`inspect` reports database format and row counts for the six model tables. A missing model table is reported as `null`. The command checks readable database structure. Checking EA desktop behavior requires opening the project in the intended client.

`inspect` 返回数据库格式和六张模型表的行数，缺失的表以 `null` 表示。EA 桌面客户端能否打开和编辑工程，需要用目标版本实际验证。
