# TLA+ 模型检查 · 五件套

流程/协议验证的主力手段。复刻 `formal/session_turn/` 套路(已实战验证的范式),五件套缺一不可:

```
formal/<name>/
  Model.tla          # 状态机;文件头注释锚定代码行/函数
  {current,fixed,isolation*}.cfg   # 矩阵:现状/修复后/只修一半
  run.sh             # TLC 断言「配置×不变量」与 EXPECTED 表一致(MISMATCH=有人改了东西)
  repro_probe.py     # 在真实实现上按反例序列打,确认缺陷形态与模型一致
  test_*.py          # 回归守卫:未修 xfail / 修复后转绿删标记
```

## 建模判据

- 不变量写「永不发生 X」(safety)。业务规则(如「code 只能换一次」)直接一条不变量,10 行内见分晓;
- `Next` 写成各 action 的析取(如 `YouPressPlay \/ YouPressStop`),否则 TLC 每步都叫 `Next`,反例没法读;
- 死锁:正确终态也会破 `NoDeadlock`——加一个只在终态为真且什么都不改的 action(如 `Done == phase \in {"paid","failed"} /\ UNCHANGED vars`);
- 状态爆炸控制:小集群(2-3 成员)+ 有界消息队列;隔离配置(只修一半)用于判断缺陷归属。

## 规模阶梯(结论强度必须匹配证据强度)

| 要说的结论 | 需要的证据 | 手段 |
| --- | --- | --- |
| 「这套规则在架构上没发现反例」 | 小实例穷举 | TLC,常量域取 2–4 |
| 「压缩后更大实例仍无此反例」 | 对称/视图下的穷举 | SYMMETRY(**仅 safety**)/ VIEW |
| 「不依赖规模的归纳不变式成立」 | Init 成立 + 一步保持 | Apalache check --inv(与轨迹长度无关) |
| 「任意规模都成立」 | 机器检查的证明 | TLAPS / Lean(准入门见 lean-gate.md) |

纪律:

- **先小实例秒级迭代**:绝大多数协议/架构 bug 在 2–4 个实体的实例上就能冒出来;每次改模型先小跑,定稿再跑全量。TLC 单次预期超过约 10 分钟,就回头压状态空间,而不是加机器等结论。
- **小实例 ≠ 任意规模**:存在只在 N≥4 才出现的缺陷(经典例:Safra 算法的 N≤3 漏检);报告必须写清验证范围,不得外推。
- **压状态优先于扩规模**:缩常量域 → 去无关变量(VIEW)→ 拆不变量分别查 → 对称约简;四步都不够才考虑符号化(Apalache)。
- **VIEW / 精化分层**:VIEW 只保留性质需要的变量来压状态;实现对照走精化——要么证明代码精化高层 spec,要么至少保证实现检查的是同一批不变量(nonce 单调、摘要绑定、门限条件等)。TLA+ 留在架构/协议层,不追着实现细节建模。
- **仿真不能替代穷举**:长时间随机有界轨迹、仿真、工具加速(warpspec 类)只省时间,不缩小逻辑规模,也不能替代穷举或证明。
- **SYMMETRY 对 liveness 不可靠**(等价类的公平性会被合并掉),活性检查禁用;**CONSTRAINT 截断会让 liveness 假阳性**,两者都只用于 safety。
- **措辞固定**:「在 N≤k 的模型上,TLC 穷举 X 个状态,无反例」;「已证明」只留给 TLAPS/Lean 的证明。

## 纪律

1. 不变量必须锚定设计条款号,不凭空发明;
2. 模型不许为了让实现变绿而改;建模假设写 VERIFICATION.md 并给代码依据(哪个 try 块、哪段持锁区间);
3. 已知局限老实登记在 VERIFICATION.md,不说成已解决;
4. 「从未见它红过的检查什么也证明不了」——交付前必须在故意弄坏的变体上看到不变量 VIOLATED(删一个检查/换两步顺序),再恢复;
5. 反例先翻译成「第几步破了什么」再讲给人听,不贴整段 TLA+。

## 工具链(按结论强度选,不是按偏好)

| 工具 | 安装/调用 | 适用 |
| --- | --- | --- |
| **TLC 直跑**(默认) | `curl -sSLo /tmp/tla2tools.jar https://github.com/tlaplus/tlaplus/releases/download/v1.7.4/tla2tools.jar` + JRE 11+,`java -cp /tmp/tla2tools.jar tlc2.TLC <cfg>` | 小实例穷举(safety 主力;liveness 只在最小模型上跑) |
| **pstack statechart** | `<statechart skill dir>/scripts/statechart SPEC.tla [--config F] [--view V] [--out D]`(TS 运行时;首跑用 mise 自动装 TLC+Java,需联网) | 要**反例最短路径人话报告 + Mermaid 状态图**时;比裸 TLC 好读 |
| **Apalache**(符号化) | `brew install apalache`(或官方 bundle),`apalache check --inv=Inv model.tla` | 归纳不变量检查(Init + 一步保持),与轨迹长度无关;参数无关性质的首选 |
| **TLAPS**(任意规模证明) | tlaplus 发行包自带 `tlapm` | 只有要主张「任意规模成立」时才上;手写证明,成本高 |

工具选择原则:先把结论写清楚再选工具——**「小实例无反例」用 TLC;「不依赖规模的归纳不变式」用 Apalache;「任意规模成立」用 TLAPS/Lean**。裸 TLC 跑全量 liveness 超过约 10 分钟就说明该拆(拆不变量/safety 与 liveness 分模型),不是该等。

## 反例可视化

- pstack statechart:每个不变量违规 → 最短路径人话;通过时画状态迁移 Mermaid 图;
- 或沿用 session_turn 的 `mermaid.py`:`python3 mermaid.py traces/current-<Inv>.txt`(反例)/ `--graph traces/*.dot`(全可达图)。

## 结果怎么读

| 现象 | 动作 |
| --- | --- |
| run.sh 全项 ok | 模型与登记期望一致,继续 |
| MISMATCH | 模型或实现被改动;先查哪边变了,再同步 EXPECTED 表与 VERIFICATION.md;不许改期望迁就结果 |
| fixed.cfg 某不变量 VIOLATED | 修复方案有漏洞;回模型找反例,别改实现试错 |
| 回归测试 XPASS | 缺陷已修;删 xfail 转正式守卫 |
| 回归测试由 XFAIL 变 FAIL | 缺陷形态变了(可能更糟);立刻停下查原因 |

## 相关本机 skill

- `/statechart`(pstack):TLA+ 检查 + 人话反例 + Mermaid;其命令/路径随版本变,**用的时候现场调,不要把它的命令抄进生成物**;
- `/create-formal-verification-skill`(pstack):把一次验证固化成项目本地 skill 的完整规程(覆盖记录+同步 commit 登记)。
