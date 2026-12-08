---
name: verify-earned-trust
description: Formal, layered verification of a technical system's flow, protocol or architecture - inventory existing enforcement, model-check with TLA+/TLC, verify structure with Alloy/Dafny, gate Lean, grill-observer design review, pit-to-lint. R&D projects only, and only when the owner explicitly invokes it by name or explicitly asks for 形式化验证 / model checking (TLA+, Alloy, Dafny, Lean, 状态机证明). Never load it on your own initiative. Not for retrospectives or audits of how people or agents worked (回溯/复盘工作流程, 派工与验收记录, 技能或 PMO 流程优化, "找流程 bug" meaning a work process) and not for ordinary debugging - those are plain evidence tracing.
---

# 分层验证

## 先过闸门(不满足就不要用本技能)

本技能里的「流程」指**技术系统**的流程/协议状态机,不是人或 agent 的工作流程。全部满足才继续:

1. **场景**:正在一个研发项目里,对象是该项目的系统流程、协议或架构(有代码库或设计文档可对照)。
2. **触发**:主人显式点名本技能(`/verify-earned-trust`、`$verify-earned-trust`、「用 verify-earned-trust」),或显式要求形式化验证/模型检查(TLA+、Alloy、Dafny、Lean、状态机证明)。

以下情况**不要用**,即使话里出现「流程」「验证」「找 bug」「回溯」:复盘 agent 或人的工作过程、审计派工/提交/部署/验收记录、优化技能或 PMO 流程、排查线上或代码缺陷。这些用普通证据核对(git log、item 评论、部署与验收日志)即可。

任一条不满足:停下,不读 references,不跑 scripts;按普通证据核对继续当前任务。

验证手段按强制力从重到轻选:代码库结构 > 静态强制(lint/类型) > 运行时+形式化验证 > 文字规则。文字规则只兜最后,不替代可机器强制的层。

对任何对象(流程/协议、架构结构、代码路径)按序执行:

1. **盘点**(必做,不许跳过):列「对象 × 已有验证手段」覆盖表,复用已有的,缺口在哪层就用该层手段补。只有无法机器强制的判断才落到文字规则。
2. **结构/不变量 → Alloy/Dafny**(架构验证主力):通路断言、权限矩阵、生命周期时序、数据不变量。自带运行管线与 48 模式库,详见 [references/alloy-structural.md](references/alloy-structural.md)。
3. **行为/协议 → TLA+ 模型检查**:并发交错、分布式协议、状态机矩阵。小实例起步(常量域 2–4),状态空间按阶梯治理(小实例穷举 → SYMMETRY/VIEW 压缩 → 归纳不变量+Apalache → 只有要主张「任意规模」才上 TLAPS/Lean);有界 TLC 的结论只能表述为「N≤k 范围内无反例」。五件套纪律,详见 [references/tla-plus.md](references/tla-plus.md)。
4. **Lean 准入门**(三条件全满足才上):语义规范无界证明 + 差分 oracle(cedar-spec 范式)。不满足留在 Alloy/TLA+,详见 [references/lean-gate.md](references/lean-gate.md)。
5. **拷问-观察双 agent**(找设计缺口):详见 [references/grill-observer.md](references/grill-observer.md)。铁律:拷问者与观察者不得同族模型。
6. **坑/架构原则 → lint 自动固化**:把原则清单自动转化成各系统的 lint/import 契约/ast-grep 规则并接入 CI;验证环节的 AI 对照思考(设计是否违反约束)持续产出 GAP 回流此流水线。详见 [references/pit-to-lint.md](references/pit-to-lint.md)。
7. **交付**:四段报告——覆盖表 / 模型结论(不变量+条款锚点+矩阵对表+反例翻译)/ 拷问缺口三分类(标注回流去向)/ 未验证声明。

## 工具速查

| 验什么 | 用什么 | 入口 |
| --- | --- | --- |
| 架构通路/权限矩阵/时序 | Alloy 6 | `scripts/alloy_run.sh <model.als>` + [references/alloy-patterns.md](references/alloy-patterns.md) |
| 数据不变量/API 契约(无界) | Dafny | `dafny verify`(lean-gate.md 邻接,暂未内置脚本) |
| 并发/协议行为 | TLA+/TLC/Apalache/statechart | [references/tla-plus.md](references/tla-plus.md) |
| 语义规范(无界证明) | Lean 4 | 三条件见 [references/lean-gate.md](references/lean-gate.md) |
| 设计文档完备性 | 双 agent 拷问 | [references/grill-observer.md](references/grill-observer.md) |
| 原则→lint 自动固化 / 设计对照约束思考 | 自动化工序+GAP 回流 | [references/pit-to-lint.md](references/pit-to-lint.md) |

## 反模式

- 文字规则顶替可机器强制的约束;
- 改期望迁就结果(MISMATCH 先查哪边变了);
- 把有界穷举结论说成「已证明」;
- 建几百万状态穷举代替「小实例先找 bug」——状态爆炸先压(缩常量域/VIEW/拆不变量/对称),不许靠等待换结论;
- 在有 liveness 检查时开 SYMMETRY,或用 CONSTRAINT 截断后跑活性(前者合并掉公平性,后者剪掉反例,都会假绿);
- 小实例全绿就宣称「任意规模成立」——证据强度必须匹配结论强度:要主张任意规模,升级归纳不变量+证明工具(TLAPS/Lean),不是加机器;
- 量化体永假的空洞断言(每条 check 配 run 场景证前提可满足);
- 从未见红的检查就当守卫(交付前在破坏变体上看到反例);
- 拷问者=观察者同族模型互相背书;
- 上 Lean 只因「听起来更强」。
