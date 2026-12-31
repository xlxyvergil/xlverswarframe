# Xlver‘s warframe

Minecraft 1.20.1 · Forge 47.4.13 · Java 17 · modid `xlverswarframe` · 0.1.0 联调原型。

一个面向 XLVLib 的战甲装备与改装原型：玩家穿戴战甲，战甲内部安装 MOD；战甲和 MOD 均由数据包 JSON 定义，并通过独立玩家槽位、泰辛工作台改装页和组合计数接入现有系统。

## 依赖

- Minecraft 1.20.1
- Forge 47.4.13
- Java 17
- XLVLib 0.5.6 及以上（必需，独立仓库：[xlxyvergil/tcclib](https://github.com/xlxyvergil/tcclib)）

安装时客户端和服务端均需同时安装本模组与 XLVLib 生产包。XLVLib 生产包已包含必要的 Fused Critical 和 SimpleBedrockModel。本模组不要求 Curios、L2Tabs、XLCustom 或 TaCZ。

## 已实现

- 独立玩家战甲装备槽；槽中战甲及内部 MOD 在死亡后永久保留，与 `keepInventory` 无关。
- 一个 `warframe` 宿主承载全部战甲变体，一个 `warframe_mod` 宿主承载全部战甲 MOD 变体。
- 变体 JSON 定义基础属性、初始槽位极性；MOD 复用现有容量、极性和融合等级定义。
- 8 个普通槽、1 个光环槽、1 个特殊功能槽，以及完整候选、容量、重复和互斥校验。
- 泰辛工作台独立战甲改装页，支持真实物品交换、服务端校验、失败回滚与关闭返还。
- 指定装备来源的组合去重计数；演示组合可独立以一件生效。
- 变更驱动的属性刷新，不每 Tick 扫描战甲槽，不操作整个玩家的 capability 生命周期。

## 使用

1. 演示战甲及卡牌可在创造页获取；当前包含 2 个战甲和 3 张 MOD，数值与图标均为测试内容。
2. 生存背包“合成”标题左侧的战甲图标打开装备页。快捷键默认未绑定，可在控制设置中绑定“打开战甲装备页”。
3. Alt + 左键拖动图标，松开保存本地偏移；模组配置界面可重置位置。位置只保存到客户端，不写入服务端装备数据。
4. 装备页只负责穿脱战甲，不拆装内部 MOD。先取下战甲，再放入泰辛工作台的“战甲改装”页。
5. 工作台支持左键整栈交换、Shift 和数字键路径。内部 MOD 随真实战甲物品保存，不是第二份可独立取走的展示副本。

获取示例：

```mcfunction
/give @s xlverswarframe:warframe{xlcc_variant:"xlverswarframe:frame_alpha",xlcc_series:"warframe"}
/give @s xlverswarframe:warframe_mod{xlcc_variant:"xlverswarframe:mod_normal",xlcc_series:"warframe_mod",xlvlib_fusion_level:3}
/give @s xlvlib:teshin_workbench
```

## 构建

要求 Gradle 8.8 / ForgeGradle 6.0.54 与 Java 17。构建前需要同一批次的 XLVLib official-mapped `devJar`（0.5.6）：

- 默认路径：`../../../TCCLib/TCCLib 1.20.1/tcclib/build/devlibs/xlvlib-0.5.6-1.20.1.jar`
- 或用 `-PxlvlibDevJar=/absolute/path/to/xlvlib-0.5.6-1.20.1.jar` 指定。

```sh
# Windows
gradlew.bat build

# Linux / macOS
./gradlew build
```

产物为 `build/libs/xlverswarframe-0.1.0.jar`。生产包不内嵌 XLVLib，安装时需分别提供本模组与 XLVLib 生产包。

开发运行：

```sh
./gradlew runClient
./gradlew runServer
```

默认开发运行已配置 SRG → official refmap 重映射及固定映射依赖，无需旧的临时映射 init script，也未全局禁用 refmap。普通专服需自行确认 Minecraft EULA。运行目录、测试世界、日志和本地验证产物不应提交或分发。

## 当前限制

- 这是可联调原型，不是完整战甲玩法或正式数值 / 美术。
- 两个赋能槽及赋能效果尚未实现；有极性光环、付费极化和最终经济规则未开放。
- 工作台右键拆分、拖分、丢弃等未支持交互会明确拒绝。
- 已通过构建、纯逻辑测试和真实双端基础用例；实际整合包、多玩家、高延迟及所有异常情况仍需继续验证。
- 未知或损坏的内部装配会保留原物品并禁止继续改写，不会当作空槽强行拆出卡片。

## 许可证

MIT，见 [LICENSE](LICENSE)。
