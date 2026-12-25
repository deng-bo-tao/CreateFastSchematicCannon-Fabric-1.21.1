# 更新内容

## 2.6.4-1.21.1-fabric — 首次上传 Git / 首个公开版本（2026-12-25）

- **Git 仓库**：<https://github.com/deng-bo-tao/CreateFastSchematicCannon-Fabric-1.21.1>（本版本为仓库首次提交/推送）。
- **版本号递增**：`2.6.3-1.21.1-fabric` → `2.6.4-1.21.1-fabric`。按用户规则，上传 Git 时同步递增版本号与更新内容。
- **更新内容**：将已验证的 Fabric 1.21.1 移植工程完整开源入库：源码、Mixin、TOML 配置/热重载、离线构建依赖（`libs/`、`mappings/`）、`release/` 成品 jar 与 `SHA256SUMS.txt`、README、测试记录与 `测试证据/`、独立审查记录。
- **代码差异**：2.6.4 与 2.6.3-1.21.1-fabric 的全部 `.class`/Mixin 配置/资源逐字节相同，`fabric.mod.json` 仅 `version` 字段变化（见 `测试证据/v2.6.4-版本复验.md`）；2.6.4 已做服务端加载 + 300 块加速打印冒烟（165 tick、1.818 块/刻、COUNT 300/300）。
- 本版本包含 2.6.3-1.21.1-fabric 的全部功能与移植修复（详见下节）：上游 2.6.3 的加速/懒刻/工作预算与卡顿降速/`EnableCannonTickProtection`/`/cfc reload`/`blocks_unbreak`/外部火药兼容，以及越界蓝图可恢复、`blocks_unbreak` 不吞材料燃料、ID 校验安全化、袋装火药按注册表 ID 识别等修复。

## 2.6.3-1.21.1-fabric — 首个 Fabric 1.21.1 移植版

基于上游 `Create-FastCannon` 2.6.3（`cfc-combined` HEAD `9c0682a`，2026-12-25 拉取）。

### 移植内容（上游 2.6.3 / 2.6.2 / 2.6.1）

- **加速蓝图加农炮**：每游戏刻最多执行 `SpeedupPerTick`（默认 20）个虚拟刻；默认打印延迟 10 时约 2 块/刻。
- **无效状态 lazyTick 重试**：缺材料、缺燃料、目标未加载、蓝图无效等状态暂停批处理并按 `lazyTick`（默认 5 刻）重试，恢复条件后自动继续；不会复制或额外消耗材料。
- **2.6.2 每炮工作时间预算与卡顿降速**：`MaxCannonWorkMillisPerTick`（默认 20 ms 软预算）；服务器刻间隔 ≥60 ms 连续两次后该炮自动降至 1 虚拟刻/刻，健康 20 刻后恢复。
- **2.6.3 可独立关闭的保护开关**：`EnableCannonTickProtection`（默认 `true`）只控制预算/降速，不影响加速、材料/燃料守恒。
- **2.6.3 操作员命令 `/cfc reload`**：读取并校验 TOML，全部合法才原子应用；失败时保持原设置不变。
- **`blocks_unbreak` 保护列表**（默认 `["create:blaze_burner"]`）：命中时跳过替换并（`debug=true`）输出日志，用于规避虚空锅炉。
- **`gunpowder_blocks_compat` 外部燃料兼容**（默认 `false`，与上游 Fabric 2.6.3 一致）：支持相邻容器中的普通火药，以及 `cratedelight:gunpowder_bag`（1 袋 → 9 发）。
- **TOML 配置与旧 properties 单向迁移**：`config/createfastschematiccannon-common.toml`；旧 `createfastschematiccannon.properties` 自动导入，原文件保留。
- **项目图标**：沿用上游 Fabric 的 `icon.png`。

### Fabric 1.21.1 / Create Fabric 6.0.10.10 适配

- 蓝图数据组件：`SCHEMATIC_ANCHOR` + `SCHEMATIC_DEPLOYED`（NeoForge 6.0.6+）→ Fabric 6.0.10.10 的单一 `SCHEMATIC_DATA`（`Deployed` / `Anchor`），并等价实现上游的粘性越界状态。
- 燃料兼容：`IItemHandler`/`attachedInventories` → Fabric Transfer API `StorageProvider<ItemVariant>` / `Storage` / `StorageView` / `Transaction`。
- 配置：NeoForge ModConfigSpec 改为 Forge Config API Port v4 的 `NeoForgeConfigRegistry` + `NeoForgeModConfigEvents`（Forge Config API Port 21.1.3/21.1.6，由 Create 内嵌或独立提供）；入口改为 `ModInitializer`。
- 方块保护匹配改为 `BuiltInRegistries.BLOCK.getKey(block)` 的完整 ID，确保 `"create:blaze_burner"` 等配置可靠生效。
- 新增 `fabric.mod.json`、Mixin 配置与独立 Loom 构建工程；版本命名 `2.6.3-1.21.1-fabric`。

### 相对上游 2.6.3 的移植修复（独立审查后加入）

- **越界蓝图可恢复**：用触发越界的蓝图快照 `blockedBlueprint` 判定；槽 0 清空或更换蓝图后自动解除 `IsNotLoad`（上游只在永远不会被空蓝图调用的 `initializePrinter` 里复位，导致越界一次后永久失效）。越界期间强制 `state=STOPPED`，避免被点成 RUNNING 后每游戏刻空跑 20 个虚拟刻。
- **`blocks_unbreak` 在材料和燃料结算前生效**：保护判定前移到 Create 的 `shouldPlace` 谓词（HEAD 注入返回 `false`），不再在 `handleCurrentTarget` 回调事后跳过；被保护位置不消耗材料/燃料、不计入材料清单，也不破坏/替换原有方块。上游 2.6.3 会先扣材料再跳过。
- **`blocks_unbreak` 校验不依赖启动期注册表**：只校验方块 ID 语法（`ResourceLocation.tryParse`，非空），不查询 live 注册表；避免其他模组方块因尚未注册而被配置校正静默剔除，也避免非法字符串导致启动崩溃。旧 properties 迁移对列表元素 trim 并丢弃空项。
- **袋装火药按注册表 ID 识别**（`cratedelight:gunpowder_bag`），与上游 NeoForge 2.6.3 一致，不依赖英文翻译键。

### 已知限制

- 仅面向 Fabric 1.21.1 + Create Fabric（Create Reforged）6.0.10.10；不兼容 NeoForge/Forge。
- 未在真机客户端长时间游玩；服务端行为与隔离客户端加载/联机冒烟见 `测试记录.md`。
- `gunpowder_blocks_compat` 的 `cratedelight:gunpowder_bag` 分支需要安装 `cratedelight` 物品；本机未安装该模组，相关分支仅做代码审查/静态验证（若未实测会在测试记录中如实注明）。
- Git 仓库与首次上传见顶部 `2.6.4-1.21.1-fabric` 章节；之后更新 Git 前仍会先征得用户同意并同步版本号与更新内容。
