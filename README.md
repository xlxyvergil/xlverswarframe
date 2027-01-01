# Xlver‘s warframe

Minecraft 1.20.1 · Forge 47.4.13 · Java 17 · modid `xlverswarframe` · 0.1.0 开发版。

一个面向 XLVLib 的战甲装备与改装原型：玩家穿戴战甲，战甲内部安装 MOD/赋能；战甲和卡牌均由数据包 JSON 定义。泰辛工作台的“战甲改装”是向 Lib 注册的原生标签页，与武器改装共用同一套模块化布局、极性和材料流程。

## 依赖

- Minecraft 1.20.1
- Forge 47.4.13
- Java 17
- XLVLib **0.5.7** 及以上（必需，独立仓库：[xlxyvergil/tcclib](https://github.com/xlxyvergil/tcclib)）

安装时客户端和服务端均需同时安装本模组与 XLVLib 生产包。XLVLib 生产包已包含必要的 Fused Critical 和 SimpleBedrockModel。本模组不依赖额外的界面或标签模组。

## 已实现

- 独立玩家战甲装备槽；槽中战甲及内部卡牌在死亡后永久保留，与 `keepInventory` 无关。
- 战甲装备采用独立容器界面：生存背包、创造背包的生存物品栏标签页（切到物品标签页时按钮隐藏）标题左侧的原版风格小按钮都可点击（生存背包与战甲界面 14×14，创造背包 10×10；专用材质 `textures/gui/entry_button_14.png`（14×28，普通/悬停两帧）与 `entry_button_10.png`（10×20），图案为深灰色圆角底 + Tenno 徽记，悬停帧为同图整体提亮）；点击后打开独立的战甲装备容器界面（`WarframeMenu` 继承原版 `InventoryMenu`，通过 `META-INF/accesstransformer.cfg` 放宽 `AbstractContainerMenu.menuType` 与 `containerId` 并在构造器中补回注册的菜单类型和真实容器 ID；左侧面板 + 真实战甲槽位，原版合成/护甲/副手/背包/快捷栏槽位全部保留），再点按钮回到原版背包界面。战甲槽是真实容器槽位，拾取/放置/交换/Shift 快速转移/数字键/丢弃全部走原版 Slot 逻辑；面板与泰辛工作台同为暖金/象牙白配色。
- 一个 `warframe` 宿主承载全部战甲变体；战甲卡牌按“卡牌族”各自注册物品 ID（例如 `xlverswarframe:vitality` 承载 `vitality` / `umbral_vitality` 两个变体，`xlverswarframe:steel_fiber` 承载 `steel_fiber` / `umbral_fiber`，其余单卡各自一个物品）；不保留旧共享物品 `warframe_mod` / `test_warframe` 的存档兼容。
- 泰辛工作台原生“战甲改装”标签页：与购买、出售、强化、武器改装共用同一屏幕和标签条，不打开独立页面，也没有返回按钮。
- 12 个槽位（逻辑索引：普通 0..7、光环 8、特殊 9、赋能 10..11）：
  - 第一行：光环、特殊功能、赋能 1、赋能 2；
  - 第二、三行：普通 1..8（普通槽只收普通改装件，特殊功能槽只收特殊功能改装件）。
- 顶部中央为战甲宿主槽；左侧“属性加成”列实时汇总战甲基础属性与已装卡牌加成（与武器改装页同一布局与风格）。
- 复用 Lib 福马极化（普通/光环/特殊槽，点击极性图标弹出同一极性选择器，消耗 1 Forma）；战甲容量翻倍使用本模组自行注册的 `xlverswarframe:orokin_reactor`（奥罗金反应堆，基础容量 ×2，仅一次，光环额外容量不翻倍），获取方式与催化剂相同：下界要塞、堡垒遗迹四类与末地城宝箱独立 5% 几率各掉 1 个（池名 `xlverswarframe_orokin_reactor`）；武器改装仍使用 `xlvlib:orokin_catalyst`。
- 光环容量规则：空槽 0；卡或槽任一为 none 时增加基础点数；双方极性相同 2×；不同 `floor(基础×4/5)`。
- 已实现光环卡 `xlverswarframe:corrosive_projection`（腐蚀投射）：Naramon、Uncommon、等级 0–5、基础容量消耗 2 + 每级 1（满级 7），每级使敌人护甲降低 3%，满级 18%；容量按上述光环规则增容（例如 Ash 默认 Madurai 光环槽失配时满级 +5，用福马改为 Naramon 后 +14），奥罗金反应堆只翻倍基础容量。光环效果是事件功能卡：在非玩家实体加入/加载世界时，由事件代码读取周围 64 格内玩家当前战甲光环槽的卡牌等级，按每人 `3% × (等级 + 1)` 线性累加，封顶 72%，给该实体的原版 `ARMOR` 属性添加 `MULTIPLY_TOTAL` 修饰符（满额时护甲乘数为 0.28）；之后不因玩家走位、换卡或增减附近玩家而刷新（仅重新加载实体时重新计算）。不增加玩家自定义属性，也不在玩家身上缓存/应用任何减甲效果；卡牌 tooltip 自行显示“敌人护甲 -N%”。白名单位于 `config/xlverswarframe-common.toml` 的 `corrosive_projection.whitelist`（实体类型 ID 列表，默认 `touhou_little_maid:maid`），白名单内实体不生效。
- 两个赋能槽无容量消耗、无极性、不消耗福马，按卡牌物品 ID 去重（不同等级也不行）；规则已实现，当前数据包暂无赋能卡，后续通过数据包新增。
- 改装件接入 Lib 等级与内融核心系统：tooltip 包含等级、极性、基础容量消耗、稀有度、槽位、限定：战甲模块、属性加成行、可换取 N 内融核心；可在泰辛“出售”页换取内融核心，在“强化”页消耗内融核心升级。
- 测试用泰辛商店购买条目：`data/xlverswarframe/recipes/shop/*.json` 共 11 条（Ash 战甲、9 张卡牌、奥罗金反应堆），统一单价 1 个下界合金碎片；未加入裂罅碎银产出池。
- 开发期只接受当前 12 槽 v2 装配格式；旧版、未知、损坏或超限数据保持只读，整件可取回，不会当作空槽拆卡。
- 战甲 JSON 的 `xlverswarframe_initial_polarities` 与 `xlverswarframe_unlocked` 必须正好 12 项（索引 8 为光环槽默认极性，10..11 赋能必须 `none`）。
- 组合计数与变更驱动属性刷新；不每 Tick 扫描战甲槽，不操作整个玩家的 capability 生命周期。

## 新增 Warframe 数据（测试期）

- 测试战甲 `xlverswarframe:ash`（Ash）：按灰机 Wiki / Warframe 数据录入满级（30 级）生命 555、护甲 105、冲刺速度 1.15。基础数值按“原数值 / 1000”做百分比加成（`add_multiplied_base`）：生命 `+53.5%`（0.535）、护甲 `+10.5%`（0.105）、冲刺速度 `+15%`（0.15），面板“属性加成”与卡牌百分比同乘区相加。初始极性：普通 1、2 槽与光环槽为 Madurai，特殊功能槽与其余为空；基础容量 30。注意：Minecraft 属性公式里百分比乘在属性基础值上，玩家原版护甲基础值为 0，护甲百分比目前不会产生实际数值（卡牌同理）；属性上限（生命 1024 / 护甲 30）仍不由本模组处理。
- 9 张 Warframe 战甲 MOD 卡（数值取各 MOD 满级表；8 张属性卡为 `add_multiplied_base` 百分比，统一采用线性缩放 `scaling: fusion_rank` + `base`，即 `实际值 = base × (等级 + 1)`，不再写 `per_rank` 数组；`base` 取满级值/(maxLevel+1) 并保留 5 位小数，使各等级显示四舍五入后与原表一致；腐蚀投射不写入玩家属性，其减甲值由光环代码按同一线性公式计算）：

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
| 腐蚀投射 Corrosive Projection | Naramon | 罕见 | 光环 | 0–5 / 2 +1/级 | 敌人护甲 −3% → −18%（每份） |

- 冲突规则：同一卡牌物品 ID（同一卡牌族的不同变体）在一个战甲上只能安装一次——生命力与暗影生命力共用物品 `xlverswarframe:vitality`，钢铁纤维与暗影纤维共用物品 `xlverswarframe:steel_fiber`，因此自动互斥，无需额外冲突组；冲刺只能进入特殊功能槽。以后新增 Archon/Flawed/Parasitic Vitality 或 Flawed Steel Fiber 等只需作为同一物品下的新变体加入 JSON。
- 卡面贴图为测试期直接使用 Fandom Wiki 的 MOD 原图（未裁剪缩放）；`icon` 字段与物品模型已接好，正式美术后续替换。
- 套装部分：角斗士套装由 XLCustom 向 XLVLib 注册并管理（`data/xlcustom/xlvlib_set_effects/gladiator.json`），战甲侧只提供 `xlverswarframe:equipped` 来源与 `xlverswarframe:gladiator_aegis` 卡牌；Lib 在数据加载时按 `ModList` 过滤未安装模组的成员，暴击事件通过 `SetEffects.live` 实时统计主手 + 战甲件数。战甲自有暗影套 `data/xlverswarframe/xlvlib_set_effects/umbral.json` 当前包含暗影生命力 + 暗影纤维两件：两件同时装备时两张卡的主效果 ×1.3（满级 +130%）。侧栏套装行采用通用规则：Lib 的 `SetEffects.setsUsing(xlverswarframe:equipped)` 列出所有需要战甲槽位来源的已加载套装，每次打开面板、装备变化以及主手/副手装备变化时由服务端按 `SetEffects.live` 统计件数，件数 > 0 的套装全部显示（“[套装名]：件数/总件数”），与当前战甲槽里是否装有该套装的卡无关——例如主手武器装角斗士卡时，即使战甲槽为空也会显示“角斗士组合：1/4”；套装 JSON 的 `translationKey` 决定显示名（未写时回退 `gui.[命名空间].set.[路径]`）。Tau 抗性与第三张暗影卡暂未实现。肉碾虫套装未实现。早期 `demo_armor` 演示套已删除；Lib 新增了显示格式 `%.1f%%` 以显示 7.5% / 2.5% 等一位小数百分比。

## 使用

1. 战甲与卡牌可在创造模式的“Xlver‘s warframe”标签页获取；当前含 1 个战甲（Ash 按官方数据）、9 张 Warframe MOD（含 1 张光环卡“腐蚀投射”）与奥罗金反应堆；测试用占位卡与占位战甲（frame_alpha/frame_beta、mod_normal/aura/special/arcane_vital/arcane_ward）已删除。
2. 生存背包与创造背包标题左侧的原版风格小按钮用于打开/收起战甲装备界面（独立容器界面）；快捷键默认未绑定，可在控制设置中绑定（绑定后按快捷键会直接打开战甲装备界面）。
3. Alt + 左键拖动小按钮，松开保存本地偏移；配置界面可重置位置。位置只保存到客户端。
4. 装备界面只负责穿脱战甲；先取下战甲，再放入泰辛工作台原生的“战甲改装”标签页。装备面板显示战甲名称、已装 MOD 数、套装进度（所有需要战甲槽位来源且当前件数 > 0 的套装，含主手/副手武器卡，例如“角斗士组合：1/4”）与“属性加成”列表：与工作台属性列同源，同属性合并显示，行数超过 5 行时显示右侧滚动条，支持滚轮与拖动滚动；悬停面板可查看详情。
5. 改装页把战甲卡放入顶部宿主后，可点击/Shift 放入卡牌；点击槽左侧极性图标用福马改极性；点击“奥罗金催化剂”按钮翻倍基础容量（需背包持有材料）。
6. 战甲改装件可在“出售”页右键加入出售区换取内融核心，在“强化”页放入后升级；等级会影响属性数值、容量消耗与出售价。
7. 切换其他标签页不会丢失已放入的宿主与卡牌；关闭界面时各页宿主只归还一次。

获取示例：

```mcfunction
/give @s xlverswarframe:warframe{xlcc_variant:"xlverswarframe:ash",xlcc_series:"warframe"}
/give @s xlverswarframe:vitality{xlcc_variant:"xlverswarframe:vitality",xlcc_series:"warframe_mod",xlvlib_fusion_level:10}
/give @s xlverswarframe:steel_fiber{xlcc_variant:"xlverswarframe:umbral_fiber",xlcc_series:"warframe_mod",xlvlib_fusion_level:10}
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
- 光环容量公式、极化与赋能槽规则已实现，当前数据包仅包含普通槽与特殊功能槽卡牌；光环卡与赋能卡（含触发型赋能）可后续通过数据包新增。
- 原生页不提供右键拆分、拖拽分散、丢弃等交互（明确拒绝）；原版槽位路径被拦截，仅左键/Shift/数字键可用。
- 已在 Forge 1.20.1 开发运行做后台双端与 GameTest 验证；独立生产 SRG 包安装、多玩家、高延迟、物理键鼠输入与第三方模组联动仍需后续验收。

本仓库只包含源码、构建配置与玩家说明；本地验证世界、运行目录、测试桥、内部交接与验证报告不随仓库发布。

## 许可证

MIT，见 [LICENSE](LICENSE)。
