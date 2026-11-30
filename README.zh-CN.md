# MahjongCraft（中文说明）

> **这是一个个人移植版本。**
> 本项目来自 [doublemoon1119/MahjongCraft](https://github.com/doublemoon1119/MahjongCraft)，
> 这里在它的基础上把 **Minecraft 26.3 / Fabric** 这个目标从「无法编译」推进到「可以编译、可以打包」。
> 除 26.3 相关改动外，其余内容都来自上游；与移植无关的问题请提到上游仓库。

MahjongCraft 是一个用 Kotlin Multiplatform 写的麻将逻辑库，以及架在它上面的 Minecraft 模组。
每一套麻将在项目里是一个「规则模块」，通过扩展 API 注册；随项目一起发布的规则见
[`mahjong-bundled-extensions`](mahjong-bundled-extensions/README.md)，各 Minecraft 版本与加载器的支持情况见
[`platform/minecraft`](platform/minecraft/README.md)。

## 下载与安装

正式发布页：<https://github.com/Mechanist-MechHeart/MahjongCraft-26.3/releases>

安装步骤：

1. 准备一个 **Minecraft 26.3 + Fabric** 的实例，Fabric Loader 需要 **0.20.x 或更新**
   （模组声明了 `fabricloader >=0.20.0`，0.19.x 会因为缺少依赖直接拒绝加载）。
2. 把下面三个模组放进实例的 `mods` 文件夹：
   - `mahjongcraft-fabric-26.3-<版本>.jar`（本模组的本体）
   - [Fabric API](https://modrinth.com/mod/fabric-api) `0.165.0+26.3` 或更新
   - [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin) `1.14.2+kotlin.2.4.21` 或更新
3. 启动游戏。`mods` 里如果还有 Mod Menu，可以在模组列表里看到 MahjongCraft 的条目与设置入口。

本机开发时直接把 `platform/minecraft/v26.3/fabric/build/libs/` 下产出的 jar 丢进 `mods` 即可。

## 这个 26.3 移植的状态

已做到：

- `:minecraft_v26.3_fabric:compileKotlin` **0 错误、0 警告**（这个目标开了 `allWarningsAsErrors`）
- `:minecraft_v26.3_fabric:build` 能产出 jar，已附在发布页

和 1.20.1 / 1.21.1 版本相比，**目前已知的差异**（都记在
[`docs/temp/port-26.3-status.md`](docs/temp/port-26.3-status.md)）：

- 手册里的 3D 场景改用「离屏贴图」绘制：桌面方块是纯色立方体，胡牌特效、牌的外框、
  坐姿预览还没有接上
- 拿在手上 / 放在背包里的牌**不会显示动态牌面**：26.3 的物品外观改由 item model 系统决定，
  还需要补资源定义；世界里摆出来的牌不受影响
- 披风半透明与 F3+B 隐藏碰撞箱这两个功能没了——它们依赖的 4 个客户端 mixin 目标类型在 26.3 已被移除
- 构建时**跳过了单元测试**（`-x test`）：`mod` 模块还有指向已删除类的测试等待重写

也就是说：这个版本**没有在真实客户端里完整验证过功能**，目前只能保证编译、打包通过。
第一次进游戏请先看 `logs/latest.log` 有没有报错。

## 从源码构建

需要 JDK 25 与 Gradle 9.x：

```bash
./gradlew :minecraft_v26.3_fabric:build -PmahjongcraftTarget=minecraft-v26.3-fabric
```

产物在 `platform/minecraft/v26.3/fabric/build/libs/`。

只想检查编译是否通过：

```bash
./gradlew :minecraft_v26.3_fabric:compileKotlin -PmahjongcraftTarget=minecraft-v26.3-fabric
```

## 项目结构

| 目录 | 作用 |
| --- | --- |
| [`mahjong-logic`](mahjong-logic/README.md) | 与平台无关的牌、牌桌状态、计分与规则模块 |
| [`mahjong-flow`](mahjong-flow/README.md) | 应用状态、客户端/服务端编排、网络与持久化边界 |
| [`mahjong-ai`](mahjong-ai/README.md) | 可插拔的 AI 策略 |
| [`mahjong-extension-api`](mahjong-extension-api/README.md) | 第三方扩展使用的公开注册接口 |
| [`mahjong-bundled-extensions`](mahjong-bundled-extensions/README.md) | 随项目发布的内建规则 |
| [`platform`](platform/README.md) | 运行时适配层，目前包含 Minecraft |
| [`example`](example/README.md) | 扩展示例 |
| [`testing`](testing/README.md) | 逻辑与流程模块共用的测试夹具 |
| [`build-logic`](build-logic/README.md) | Gradle 约定与平台目标选择 |

## 许可证

MIT，与上游一致。原始版权归 doublemoon1119 与 MahjongCraft 的贡献者所有。
