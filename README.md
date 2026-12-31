# Xlver‘s warframe

Minecraft 1.20.1 · Forge 47.4.13 · Java 17 · modid `xlverswarframe` · 0.1.0 开发版。

一个面向 XLVLib 的战甲装备与改装原型：玩家穿戴战甲，战甲内部安装 MOD/赋能；战甲和卡牌均由数据包 JSON 定义。泰辛工作台的“战甲改装”是向 Lib 注册的原生标签页，与武器改装共用同一套模块化布局、极性和材料流程。

## 依赖

- Minecraft 1.20.1
- Forge 47.4.13
- Java 17
- XLVLib **0.5.7** 及以上（必需，独立仓库：[xlxyvergil/tcclib](https://github.com/xlxyvergil/tcclib)）

安装时客户端和服务端均需同时安装本模组与 XLVLib 生产包。XLVLib 生产包已包含必要的 Fused Critical 和 SimpleBedrockModel。本模组不要求 Curios、L2Tabs、XLCustom 或 TaCZ。

## 已实现

- 独立玩家战甲装备槽；槽中战甲及内部卡牌在死亡后永久保留，与 `keepInventory` 无关。
- 战甲装备采用 Curios 式左侧展开面板：在生存背包界面点击标题左侧的小图标展开/收起，不打开独立界面、不重复绘制物品栏和快捷栏；面板与泰辛工作台同为暖金/象牙白配色。点击面板槽位可与光标交换战甲，Shift + 点击面板槽位卸下到背包空格，Shift + 点击背包内战甲可快速装备（光标点击背包后也可正常装备）。
- 一个 `warframe` 宿主承载全部战甲变体；战甲卡牌按“卡牌族”各自注册物品 ID（例如 `xlverswarframe:vitality` 承载 `vitality` / `umbral_vitality` 两个变体，`xlverswarframe:steel_fiber` 承载 `steel_fiber` / `umbral_fiber`，其余单卡各自一个物品）；不保留旧共享物品 `warframe_mod` / `test_warframe` 的存档兼容。
- 泰辛工作台原生“战甲改装”标签页：与购买、出售、强化、武器改装共用同一屏幕和标签条，不打开独立页面，也没有返回按钮。
- 12 个槽位（逻辑索引：普通 0..7、光环 8、特殊 9、赋能 10..11）：
  - 第一行：光环、特殊功能、赋能 1、赋能 2；
  - 第二、三行：普通 1..8（普通槽只收普通改装件，特殊功能槽只收特殊功能改装件，与 XLCC 槽组规则一致）。
- 顶部中央为战甲宿主槽；左侧“属性加成”列实时汇总战甲基础属性与已装卡牌加成（与武器改装页同一布局与风格）。
- 复用 Lib 福马极化（普通/光环/特殊槽，点击极性图标弹出同一极性选择器，消耗 1 Forma）；战甲容量翻倍使用本模组自行注册的 `xlverswarframe:orokin_reactor`（奥罗金反应堆，基础容量 ×2，仅一次，光环额外容量不翻倍），获取方式与催化剂相同：下界要塞、堡垒遗迹四类与末地城宝箱独立 5% 几率各掉 1 个（池名 `xlverswarframe_orokin_reactor`）；武器改装仍使用 `xlvlib:orokin_catalyst`。
- 光环容量规则：空槽 0；卡或槽任一为 none 时增加基础点数；双方极性相同 2×；不同 `floor(基础×4/5)`。
- 两个赋能槽无容量消耗、无极性、不消耗福马，按卡牌 ID 去重（不同等级也不行）；示例赋能通过真实属性管线提供最大生命/护甲加成。
- 改装件接入 Lib 等级与内融核心系统：tooltip 与 XLCC 改装件一致（等级、极性、基础容量消耗、稀有度、槽位、限定：战甲模块、属性加成行、可换取 N 内融核心）；可在泰辛“出售”页换取内融核心，在“强化”页消耗内融核心升级。
- 开发期只接受当前 12 槽 v2 装配格式；旧版、未知、损坏或超限数据保持只读，整件可取回，不会当作空槽拆卡。
- 战甲 JSON 的 `xlverswarframe_initial_polarities` 与 `xlverswarframe_unlocked` 必须正好 12 项（索引 8 为光环槽默认极性，10..11 赋能必须 `none`）。
- 组合计数与变更驱动属性刷新；不每 Tick 扫描战甲槽，不操作整个玩家的 capability 生命周期。

## 新增 Warframe 数据（测试期）

- 测试战甲 `xlverswarframe:ash`（Ash）：按灰机 Wiki / Warframe 数据录入满级（30 级）生命 555、护甲 105、冲刺速度 1.15。为了叠加玩家原版 20 点生命后最终正好为 555，战甲的生命修饰符为 `+535`（面板“属性加成”显示的是修饰符 +535，而非最终值 555）；冲刺速度 1.15 以 `+15%` 移动速度修饰符表示。初始极性：普通 1、2 槽与光环槽为 Madurai，特殊功能槽与其余为空；基础容量 30。Minecraft 原版生命 1024 / 护甲 30 的属性上限不由本模组处理（交由其他模组）。
- 8 张 Warframe 战甲 MOD 卡（数值取各 MOD 满级表，属性为 `add_multiplied_base` 百分比，按 `per_rank` 逐级精确配置）：

| 卡牌 | 极性 | 稀有度 | 槽位 | 等级 / 基础消耗 | 每级效果（0 级 → 满级） |
| --- | --- | --- | --- | --- | --- |
| 生命力 Vitality | Vazarin | 普通 | 普通 | 0–10 / 2 +1/级 | 最大生命 +9% → +100% |
| 钢铁纤维 Steel Fiber | Vazarin | 普通 | 普通 | 0–10 / 4 +1/级 | 护甲 +9% → +100% |
| 冲刺 Rush | Naramon | 罕见 | 特殊功能（Exilus） | 0–5 / 6 +1/级 | 冲刺速度 +5% → +30% |
| 角斗士圣盾 Gladiator Aegis | Vazarin | 普通 | 普通 | 0–5 / 4 +1/级 | 护甲 +7.5% → +45% |
| 肉碾虫壳甲 Carnis Carapace | Vazarin | 罕见 | 普通 | 0–5 / 4 +1/级 | 护甲 +9% → +55%，生命 +3% → +20% |
| 灵活装甲 Armored Agility | Vazarin | 稀有 | 普通 | 0–5 / 6 +1/级 | 冲刺 +2.5% → +15%，护甲 +6.7% → +40% |
| 暗影生命力 Umbral Vitality | Umbra | 传说 | 普通 | 0–10 / 6 +1/级 | 生命 +9% → +100%（单卡档） |
| 暗影纤维 Umbral Fiber | Umbra | 传说 | 普通 | 0–10 / 6 +1/级 | 护甲 +9% → +100%（单卡档） |

- 冲突规则：同一卡牌物品 ID（同一卡牌族的不同变体）在一个战甲上只能安装一次——生命力与暗影生命力共用物品 `xlverswarframe:vitality`，钢铁纤维与暗影纤维共用物品 `xlverswarframe:steel_fiber`，因此自动互斥，无需额外冲突组；冲刺只能进入特殊功能槽。以后新增 Archon/Flawed/Parasitic Vitality 或 Flawed Steel Fiber 等只需作为同一物品下的新变体加入 JSON。
- 卡面贴图为测试期直接使用 Fandom Wiki 的 MOD 原图（未裁剪缩放）；`icon` 字段与物品模型已接好，正式美术后续替换。
- 套装部分：角斗士套装由 XLCustom 向 XLVLib 注册并管理（`data/xlcustom/xlvlib_set_effects/gladiator.json`），战甲侧只提供 `xlverswarframe:equipped` 来源与 `xlverswarframe:gladiator_aegis` 卡牌；Lib 在数据加载时按 `ModList` 过滤未安装模组的成员，暴击事件通过 `SetEffects.live` 实时统计主手 + 战甲件数。战甲自有暗影套 `data/xlverswarframe/xlvlib_set_effects/umbral.json` 当前包含暗影生命力 + 暗影纤维两件：两件同时装备时两张卡的主效果 ×1.3（满级 +130%），侧栏显示“暗影组合：x/2”；Tau 抗性与第三张暗影卡暂未实现。肉碾虫套装未实现。早期 `demo_armor` 演示套已删除；Lib 新增了显示格式 `%.1f%%` 以显示 7.5% / 2.5% 等一位小数百分比。

## 使用

1. 战甲与卡牌可在创造模式的“Xlver‘s warframe”标签页获取；当前含 3 个战甲（Alpha、Beta 占位，Ash 按官方数据）与 13 张改装件（5 张占位 + 上述 8 张 Warframe MOD）。占位道具显示名沿用“战甲模块：名称 / 改装件：名称”，8 张 Warframe 卡直接使用官方中文名/英文名。
2. 生存背包“合成”标题左侧的小战甲图标用于展开/收起左侧战甲面板；快捷键默认未绑定，可在控制设置中绑定（绑定后按快捷键会打开背包并展开面板）。
3. Alt + 左键拖动图标，松开保存本地偏移；配置界面可重置位置。位置只保存到客户端。
4. 面板只负责穿脱战甲；先取下战甲，再放入泰辛工作台原生的“战甲改装”标签页。装备面板显示战甲名称、已装 MOD 数、暗影组合进度与“属性加成”列表：与工作台属性列同源，同属性合并显示，行数超过 5 行时显示右侧滚动条，支持滚轮与拖动滚动；悬停面板可查看详情。
5. 改装页把战甲卡放入顶部宿主后，可点击/Shift 放入卡牌；点击槽左侧极性图标用福马改极性；点击“奥罗金催化剂”按钮翻倍基础容量（需背包持有材料）。
6. 战甲改装件可在“出售”页右键加入出售区换取内融核心，在“强化”页放入后升级；等级会影响属性数值、容量消耗与出售价。
7. 切换其他标签页不会丢失已放入的宿主与卡牌；关闭界面时各页宿主只归还一次。

获取示例：

```mcfunction
/give @s xlverswarframe:warframe{xlcc_variant:"xlverswarframe:frame_alpha",xlcc_series:"warframe"}
/give @s xlverswarframe:warframe{xlcc_variant:"xlverswarframe:ash",xlcc_series:"warframe"}
/give @s xlverswarframe:vitality{xlcc_variant:"xlverswarframe:vitality",xlcc_series:"warframe_mod",xlvlib_fusion_level:10}
/give @s xlverswarframe:steel_fiber{xlcc_variant:"xlverswarframe:umbral_fiber",xlcc_series:"warframe_mod",xlvlib_fusion_level:10}
/give @s xlverswarframe:mod_normal{xlcc_variant:"xlverswarframe:mod_normal",xlcc_series:"warframe_mod",xlvlib_fusion_level:0}
/give @s xlverswarframe:mod_aura{xlcc_variant:"xlverswarframe:mod_aura",xlcc_series:"warframe_mod"}
/give @s xlverswarframe:mod_special{xlcc_variant:"xlverswarframe:mod_special",xlcc_series:"warframe_mod"}
/give @s xlverswarframe:mod_arcane_vital{xlcc_variant:"xlverswarframe:mod_arcane_vital",xlcc_series:"warframe_mod"}
/give @s xlverswarframe:mod_arcane_ward{xlcc_variant:"xlverswarframe:mod_arcane_ward",xlcc_series:"warframe_mod"}
/give @s xlvlib:forma 1
/give @s xlverswarframe:orokin_reactor 1
/give @s xlvlib:teshin_workbench
```

## 构建

要求 Gradle 8.8 / ForgeGradle 6.0.54 与 Java 17。构建前需要同一批次的 XLVLib official-mapped `devJar`（0.5.7）：

- 默认路径：`../../../TCCLib/TCCLib 1.20.1/tcclib/build/devlibs/xlvlib-0.5.7-1.20.1.jar`
- 或用 `-PxlvlibDevJar=/absolute/path/to/xlvlib-0.5.7-1.20.1.jar` 指定。

```sh
# Windows
gradlew.bat build

# Linux / macOS
./gradlew build
```

产物为 `build/libs/xlverswarframe-0.1.0.jar`。生产包不内嵌 XLVLib，安装时需分别提供本模组与 XLVLib 0.5.7 生产包。

开发运行：

```sh
./gradlew runClient
./gradlew runServer
```

默认开发运行已配置 SRG → official refmap 重映射及固定映射依赖，无需旧的临时映射 init script，也未全局禁用 refmap。普通专服需自行确认 Minecraft EULA。运行目录、测试世界、日志和本地验证产物不应提交或分发。

## 当前限制

- 这是可联调原型，不是完整战甲玩法或正式数值 / 美术。
- 光环增容公式与极化已实现，但内置示例光环卡极性为 none；极性光环可后续通过数据包新增。
- 赋能目前仅提供属性类效果（示例为最大生命/护甲），未实现触发型赋能或完整赋能图鉴。
- 原生页不提供右键拆分、拖拽分散、丢弃等交互（明确拒绝）；原版槽位路径被拦截，仅左键/Shift/数字键可用。
- 已在 Forge 1.20.1 开发运行做后台双端与 GameTest 验证；独立生产 SRG 包安装、多玩家、高延迟、物理键鼠输入与第三方模组联动仍需后续验收。

本仓库只包含源码、构建配置与玩家说明；本地验证世界、运行目录、测试桥、内部交接与验证报告不随仓库发布。

## 许可证

MIT，见 [LICENSE](LICENSE)。
