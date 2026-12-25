# Create: Fast Schematic Cannon — Fabric 1.21.1 移植版

《机械动力：更快的蓝图加农炮》（Create: Fast Schematic Cannon）的 **Fabric 1.21.1 非官方移植**，基于上游 [duckgun13476/Create-FastCannon](https://github.com/duckgun13476/Create-FastCannon) `cfc-combined` 的 **2.6.3**（NeoForge 1.21.1 逻辑 + Fabric 1.20.1 的 TOML/reload 适配）。

- 当前版本：`2.6.4-1.21.1-fabric`（首个 Git 发布版本；代码与 `2.6.3-1.21.1-fabric` 逐字节相同，仅 `fabric.mod.json` 的版本号不同）
- Git 仓库：<https://github.com/deng-bo-tao/CreateFastSchematicCannon-Fabric-1.21.1>
- 游戏版本：Minecraft `1.21.1`（Fabric）
- 加载器：Fabric Loader `>=0.16.9`，Java 21
- 必需依赖：Fabric API `>=0.107.0+1.21.1`、Create Fabric（Create Reforged 移植版）`6.0.10.10+1.21.1`、Forge Config API Port `>=21.1.3`（Create 已内嵌 21.1.3；主实例另装有 21.1.6）
- 许可：MIT（沿用上游）

> 仅支持 **Fabric 1.21.1 + Create Fabric 6.0.10.10**。不要与 NeoForge / Forge 版混用。

## 功能

与原版蓝图加农炮相比，本模组不新增任何方块或实体，只在服务端加速 `SchematicannonBlockEntity` 的打印循环，并保留 Create 的材料扣除与发射物逻辑：

1. **加速蓝图加农炮**：每游戏刻执行 `SpeedupPerTick` 个“虚拟刻”。打印速度约为原版的 `SpeedupPerTick` 倍（默认 20 倍；实际为 `SpeedupPerTick × 20 / 蓝图炮打印延迟` 块/秒）。
2. **无效状态懒惰刻（lazyTick）**：蓝图上没有可放置的方块、缺材料、缺燃料、目标区块未加载时，蓝图炮暂停批处理，每 `lazyTick` 个游戏刻才重试一次；条件恢复后自动继续，不会刷物品。
3. **每炮工作时间预算 + 服务器卡顿自动降速**（2.6.2 引入）：每游戏刻最多为单台蓝图炮消耗 `MaxCannonWorkMillisPerTick` 毫秒（默认 20 ms，软上限，一个完整虚拟刻可超出后才停止）；连续两个服务器刻间隔 ≥60 ms 时自动把该炮降回原速，健康运行 20 刻后恢复。可用 `EnableCannonTickProtection=false` 单独关闭本保护（不影响加速与材料/燃料守恒）。
4. **禁止蓝图炮破坏/替换的方块列表 `blocks_unbreak`**：默认 `["create:blaze_burner"]`，用于规避“虚空锅炉”问题；目标位置当前方块命中列表时，在材料/燃料结算前直接跳过（不破坏、不替换、不消耗），并记录日志（`debug=true` 时）。可按方块 ID 自定义。
5. **可选的外部燃料兼容 `gunpowder_blocks_compat`**（默认 `false`）：允许相邻容器中的火药，以及 `cratedelight:gunpowder_bag`（1 袋 = 9 发）为蓝图炮补燃料。
6. **TOML 配置 + `/cfc reload`**：配置文件为 `config/createfastschematiccannon-common.toml`；修改后可热重载；旧版 `createfastschematiccannon.properties` 在首次启动时自动单向迁移（保留旧文件；已有 TOML 优先）。
7. **项目图标**：沿用上游图标。

## 配置项

`config/createfastschematiccannon-common.toml`（COMMON 配置）：

| 键 | 默认值 | 范围 | 说明 |
| --- | --- | --- | --- |
| `EnableCannonSpeedUp` | `true` | 布尔 | 是否启用加速；`false` 时完全走原版 Create 逻辑 |
| `SpeedupPerTick` | `20` | 1–400 | 每游戏刻虚拟刻数；默认打印延迟 10 时约 2 块/刻（约 40 块/秒） |
| `MaxCannonWorkMillisPerTick` | `20` | 1–50 | 单炮每刻的软时间预算（毫秒） |
| `EnableCannonTickProtection` | `true` | 布尔 | 是否启用时间预算 + 卡顿降速 |
| `lazyTick` | `5` | 1–200 | 无法打印时的重试间隔（游戏刻）；`1` 接近原版 |
| `blocks_unbreak` | `["create:blaze_burner"]` | 方块 ID 列表 | 不会被蓝图炮破坏/替换的方块（只校验 ID 语法；目标位置当前方块的注册表 ID 命中即跳过） |
| `debug` | `true` | 布尔 | 蓝图炮尝试替换受保护方块时输出日志 |
| `gunpowder_blocks_compat` | `false` | 布尔 | 外部火药/袋装火药补燃料兼容（实验性；默认值与上游 Fabric 版一致） |

修改 TOML 后，在服务器控制台（或 OP，权限等级 2）执行：

```
/cfc reload
```

无效的 TOML 或非法设置会被拒绝，且本次重载不会部分生效；旧的运行设置保持不变。file watcher 漏掉的原子保存也可以用该命令重载。

## 与上游 1.21.1 NeoForge 版的移植差异

1. **蓝图数据组件**：Create Fabric 6.0.10.10 仍把 `Deployed`/`Anchor` 放在单个 `create:schematic_data`（`AllDataComponents.SCHEMATIC_DATA`）里；NeoForge 6.0.6+ 用的是拆分后的 `SCHEMATIC_ANCHOR`/`SCHEMATIC_DEPLOYED`。移植版按 Fabric 的数据模型等价实现上游 2.6.3 的 `initializePrinter` 覆盖逻辑（包括越界后的黏性 `targetOutsideRange` 状态与清空/更换蓝图后的复原）。
2. **物品/燃料 API**：NeoForge 的 `IItemHandler` / `attachedInventories` 改为 Fabric 的 `StorageProvider<ItemVariant>`、`Storage`、`StorageView` 与 `Transaction`；袋装火药按“提取 1 袋 → 立即补 1 轮 + 燃料槽保留 8 发 = 共 9 发”的 2.6.3 语义处理：先用事务提取并提交 1 袋，成功后才把 8 发放回燃料槽（提取失败不会消耗或写入任何物品）。
3. **配置 API**：NeoForge `ModConfigSpec`/`NeoForgeConfigRegistry`（由 Forge Config API Port v4 提供）替代 NeoForge 的 `@Mod`/`@EventBusSubscriber`；监听器在注册配置前安装，保证 COMMON 配置同步加载并立即生效。
4. **方块匹配**：上游通过 `Block.toString()` 正则得到 ID；移植版直接用 `BuiltInRegistries.BLOCK.getKey(block).toString()`，因此 `blocks_unbreak` 中必须写完整方块 ID（如 `create:blaze_burner`）。
5. **版本号**：采用本机其他 1.21.1 Fabric 移植的命名习惯。首个移植构建为 `2.6.3-1.21.1-fabric`；用户同意上传 Git 后按规则递增为 `2.6.4-1.21.1-fabric`（仅版本元数据/文档变化，代码逐字节相同，见 `测试证据/v2.6.4-版本复验.md`）。`fabric.mod.json` 内版本与 jar 文件名一致。
6. **`gunpowder_blocks_compat` 默认值**：采用上游 Fabric 2.6.3 的 `false`（NeoForge 1.21.1 默认 `true`）；需要该功能时在 TOML 中开启并 `/cfc reload`。

其余 `tick` 循环、虚拟刻预算、`MissingTick` 状态机均与上游 2.6.3 保持一致。

### 相对上游 2.6.3 的移植修复（经独立代码审查确认后加入）

1. **越界蓝图可恢复**：上游 `IsNotLoad` 只在 `initializePrinter` 收到空蓝图时复位，但 Create 的 `tickPaperPrinter` 仅在槽 0 非空时才调用它，因此越界一次后即使取走/更换蓝图也永久失效（只能重进世界）。移植版用蓝图物品快照 `blockedBlueprint` 记录触发越界的蓝图；槽 0 清空或更换为其他蓝图时自动解除，并在越界分支把状态固定回 `STOPPED`，避免被玩家点成 `RUNNING` 后每刻空转 20 次。
2. **`blocks_unbreak` 不再吞材料/燃料**：上游在 `handleCurrentTarget` 回调中发现受保护目标才跳过，此时 `tickPrinter` 已提取并提交了所需物品、扣了燃料与冷却；移植版把保护判定前移到 Create 的 `shouldPlace` 谓词（`shouldPlaceCurrent` 阶段，材料结算之前），命中即返回 `false`，并让材料清单/`blocksToPlace` 同步排除被保护位置。
3. **`blocks_unbreak` 校验更安全**：不在此模组 `onInitialize` 阶段查询实时方块注册表（否则其他模组尚未注册的自定义方块会被 Forge Config API Port 静默剔除，非法字符串还可能抛异常导致启动失败）；改为只校验资源位置语法（`ResourceLocation.tryParse` + 非空）。运行期按注册表 ID 精确匹配，不存在的 ID 不产生任何效果。旧 properties 迁移时会对列表元素 `trim()` 并丢弃空项。
4. **袋装火药按注册表 ID 识别**：使用 `cratedelight:gunpowder_bag`（与上游 2.6.3 NeoForge 版一致），不再依赖英文翻译键。

## 构建

本工程是独立的 Fabric Loom 1.11.8 工程（Gradle 8.14、JDK 21）。`libs/` 内置 Create Fabric 6.0.10.10 移植版各模块、Forge Config API Port 21.1.6 与 Night Config；`mappings/mojmap.jar` 为本地 1.21.1 映射，可离线构建：

```powershell
$env:JAVA_HOME = 'E:\AI使用\jdk21\jdk-21.0.13.1+2'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
gradle -p . build --offline --no-daemon
```

产物：`build/libs/CreateFastSchematicCannon-2.6.4-1.21.1-fabric.jar`；入库/发布件在 `release/`。

## 验证

见 [测试记录.md](测试记录.md)。测试使用隔离的 Fabric 1.21.1 服务端与独立测试桥接模组（不进入正式 jar）完成，证据在 `测试证据/`。
独立代码审查记录见 [代码审查记录.md](代码审查记录.md)（v2 复核版）。2.6.4 版本递增复验见 [测试证据/v2.6.4-版本复验.md](测试证据/v2.6.4-版本复验.md)。

## 已知限制 / 边界

- **极端边界（低危、可恢复）**：非创造模式、炮已因缺材料暂停（`missingItem != null`）时，若在暂停期间把当前目标方块加入 `blocks_unbreak`，或让世界中的目标方块变成受保护方块，炮可能停在 `searching`；按 STOP 再 PLAY（或把该方块移出列表）即可恢复。该“谓词变 false + missingItem 非空”模式在 Create 原生 `toReplace == state` 情形也存在；创造供给/缺燃料路径不触发。
- `blocks_unbreak` 只按目标位置“当前世界方块”的注册表 ID 匹配；它不会阻止把受保护方块**新放置**到空气位置（上游语义）。不在列表里的方块不受影响。
- `gunpowder_blocks_compat` 的 `cratedelight:gunpowder_bag` 分支按注册表 ID `cratedelight:gunpowder_bag` 识别；本机未安装 cratedelight，该物品形态未实测（普通火药外部补料已实测）。
- 越界蓝图（Anchor 距离炮 >256 格）会保持 `STOPPED / targetOutsideRange`，直到取走或更换蓝图；不会自动重新检测同一蓝图的锚点变化（把同一蓝图取出再放入即可）。

## 致谢 / 许可

- 上游模组：**Create: Fast Schematic Cannon** by Pink_Cats — <https://github.com/duckgun13476/Create-FastCannon>，MIT。
- Fabric TOML/热重载与图标接入参考：zjh252177（上游 issue #1）。
- 1.21.1 Fabric 移植：deng-bo-tao（本工程）。上游代码版权与 MIT 许可见 `LICENSE`。
- Create: <https://github.com/Creators-of-Create/Create>（MIT）；Create Fabric 6.0.10.10 移植版来自本机 `create-unofficial-src`。

Git 仓库：<https://github.com/deng-bo-tao/CreateFastSchematicCannon-Fabric-1.21.1>（`2.6.4-1.21.1-fabric` 首次上传；之后更新 Git 前仍会先征得用户同意并同步版本号与更新内容）。
