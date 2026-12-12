# Agent benchmark

Run the same synthetic model tasks in fresh directories with the same Codex model and thinking effort. **Direct** authors SQL for a copy of the synthetic template. **Generator** returns a generate tool call with the same inputs. The harness applies SQL with SQLite authorization limited to the fixture, or dispatches the call to the supplied JAR. The runner alternates the order over cases and repeats.

```sh
mvn clean verify
python examples/agent-benchmark.py --model gpt-6.2-sol --effort high --repeat 3 --output-dir ../benchmark-runs
```

A case records elapsed wall time for Codex and artifact execution, agent exit status, and an independent SQLite checklist. The checklist covers database integrity, foreign keys, preservation of the blank template and reference data, package/diagram/element counts, rectangles, connector type and endpoints, and modeled class members. Where the CLI reports usage in a completed turn, the runner records input, cached input, and output tokens. Missing usage stays null. A passing trial requires a zero CLI exit and a complete checklist.

The results are local to the selected model, effort, environment, and tasks. Raw trial logs, models, and projects remain under the output directory. EA-client visual compatibility is measured separately.

## Pilot results

Codex CLI 0.167.0-alpha.4.1, GPT-6.2 Sol with High effort, one paired trial per case on December 12, 2026. All four turns reported input and output tokens. Input totals include cached input.

| Case | Route | Elapsed | Input tokens | Cached input | Output tokens | Checks |
| --- | --- | ---: | ---: | ---: | ---: | ---: |
| Library | Direct | 67.563 s | 22,698 | 0 | 2,910 | 35/35 |
| Library | Generator | 13.015 s | 22,666 | 7,808 | 27 | 35/35 |
| Order fulfilment | Direct | 114.000 s | 23,180 | 19,840 | 5,250 | 55/57 |
| Order fulfilment | Generator | 11.782 s | 23,148 | 0 | 27 | 57/57 |

The direct route passed one of two trials and the generator route passed both. The direct order trial missed two sequence-message checks. Median elapsed times were 90.782 s and 12.399 s respectively. Completeness is the fraction of independent database checks passed per trial. These figures describe the two synthetic cases.

[Benchmark runner](../examples/agent-benchmark.py)
