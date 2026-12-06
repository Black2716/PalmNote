# restSec 与原版 getDefaultRests 的对齐情况

**结论：不等价。当前落库的 restSec 与原版按训练目标分档的绝对值表不一致，不能认为已经对齐。**

## 一、原版怎么算（utils/config.js:239-252）

```js
function getDefaultRests(meta, goal) {
  if (!meta) return { restSec: 75, transRestSec: 105 };
  if (meta.cat === 'stretch') return { restSec: 15, transRestSec: 25 };
  if (meta.cat === 'cardio') return { restSec: 30, transRestSec: 60 };
  const compound = isCompoundExercise(meta);
  if (goal === 'strength') {
    return compound ? { restSec: 120, transRestSec: 150 } : { restSec: 75, transRestSec: 105 };
  }
  if (goal === 'fat_loss') {
    return compound ? { restSec: 60, transRestSec: 90 } : { restSec: 45, transRestSec: 75 };
  }
  return compound ? { restSec: 90, transRestSec: 120 } : { restSec: 60, transRestSec: 90 };
}
```

要点：**按 (动作类型 × 训练目标) 查表给绝对值**，且 restSec 与 transRestSec 成对给出。

## 二、我们怎么算（FitnessRest.kt + FitnessWizard.kt）

- `FitnessRest.defaultRestSec(meta)`：只有三档，**与目标无关**
  - 复合 `COMPOUND_REST_SEC = 120`
  - 孤立 `ISOLATION_REST_SEC = 75`
  - 计时 `TIMED_REST_SEC = 45`
- `FitnessWizard.applyGoal`：在基准上乘倍率再 clamp
  - strength `× 1.5`
  - fat_loss `× 0.7`
- 换动作大休：`transitionRestSec(base) = base + 30`，**不落库**

`FitnessRest.kt:9-12` 的注释写「不做目标相关分叉」，但 `FitnessWizard.applyGoal` 又做了倍率 ——
两处表述有张力。注释描述的是 `FitnessRest` 这个对象本身（它确实不分叉），
而目标分叉发生在生成计划时的 `applyGoal`。两者不冲突，但读起来容易被误解。

## 三、逐项对照

| 场景 | 原版 restSec | 我们 restSec | 差异 |
|---|---|---|---|
| strength 复合 | 120 | 120 × 1.5 = **180** | **比原版长 50%** |
| strength 孤立 | 75 | 75 × 1.5 ≈ **113** | 比原版长 51% |
| fat_loss 复合 | 60 | 120 × 0.7 = **84** | 比原版长 40% |
| fat_loss 孤立 | 45 | 75 × 0.7 ≈ **53** | 比原版长 18% |
| hypertrophy 复合 | 90 | **120** | 比原版长 33% |
| hypertrophy 孤立 | 60 | **75** | 比原版长 25% |
| stretch | 15 | **45** | 比原版长 200% |
| cardio | 30 | **45** | 比原版长 50% |
| 换动作大休（全场景） | 有独立绝对值 | base + 30，**无落库字段** | 结构性缺失 |

**总体偏差方向一致：我们的休息普遍比原版长。**
最刺眼的是衰减动作（stretch）：原版 15 秒，我们 45 秒 —— 拉伸之间歇 45 秒没有必要。

## 四、为什么不在 t21 顺手对齐

t21 的任务是「加三点菜单」。要对齐上面这张表需要：

1. **改 `FitnessRest.defaultRestSec` 的签名**（加 goal 参数）→ 影响全部调用点；
2. **恢复 `FitnessWizard.applyGoal` 里的倍率**（否则两套逻辑并存，谁生效说不清）；
3. 若要支持编辑**换动作大休**：
   - ① 给 `FitnessSet` 加 `transRestSec` → Room migration（表结构变更）+ 全部构造点 + 测试；
   - ② 或改成按动作类型查表 → 推翻 `FitnessRest` 现有三档设计。

这三件都不是「加个菜单项」的量级，混进同一个 PR 会让 diff 无法评审。

## 五、t21 实际做了什么（边界）

- **只加了「组间休息」的编辑入口**，值直接写 `FitnessSet.restSec`（`UPDATE ... SET restSec`）。
- 写进去的值从此**优先于**默认值：`FitnessSessionViewModel.toggleSet` 里
  `val baseRest = if (set.restSec > 0) set.restSec else FitnessRest.defaultRestSec(meta)` ——
  用户一旦手选过，就用他选的，不再受上表偏差影响。
- **换动作休息整块没做**：没有落库字段，放个能选但无效的控件比少一个功能更糟。

## 六、下一轮建议

按优先级：
1. **stretch 45→15 / cardio 45→30**：两处常量，零风险，立刻消除 200%/50% 偏差。
2. **hypertrophy 复合 120→90、孤立 75→60**：改两个常量，但会影响「没手选过休息」的存量计划。
3. **加 transRestSec 字段**：表结构变更，单独任务。
4. **把 goal 分叉搬回 `FitnessRest`**：让「默认休息」只有一个真源，不再靠 `applyGoal` 事后乘。
