package com.Pink_Cats.createfastschematiccannon;

import fuzs.forgeconfigapiport.fabric.api.neoforge.v4.NeoForgeConfigRegistry;
import fuzs.forgeconfigapiport.fabric.api.neoforge.v4.NeoForgeModConfigEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.io.IOException;
import java.util.List;

/**
 * Fabric TOML/reload integration (Forge Config API Port v4, NeoForge config API),
 * adapted from the upstream Fabric 1.20.1 implementation and the NeoForge 1.21.1
 * config layout. Legacy properties are migrated once, before the TOML is registered.
 */
public final class Config extends CfcRuntimeConfig {
    private Config() {}

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final ModConfigSpec.BooleanValue ENABLE_CFC = BUILDER
            .comment("Enable Blueprint Cannon speed-up.")
            .comment("是否启用蓝图加农炮加速。")
            .define("EnableCannonSpeedUp", true);

    private static final ModConfigSpec.IntValue SCHEMATIC_SPEED_UP_PER_TICK = BUILDER
            .comment("Virtual ticks run per game tick. Print speed = this value x 20 / Schematicannon Delay.")
            .comment("With the default delay of 10, 20 means about 2 blocks per game tick (40 blocks/second).")
            .comment("Range: 1 ~ 400.")
            .comment("每个游戏刻执行的虚拟刻数；打印速度 = 本值 x 20 / 蓝图加农炮延迟（原版默认10）。范围 1~400。")
            .defineInRange("SpeedupPerTick", 20, 1, 400);

    private static final ModConfigSpec.IntValue MAX_TICK_WORK_MILLIS = BUILDER
            .comment("Maximum accelerated cannon work per server tick, in milliseconds. One complete virtual tick may exceed this soft limit.")
            .comment("单个蓝图炮每个服务器刻的软时间预算（毫秒）；一个完整虚拟刻可以超过该预算后才停止。范围 1~50。")
            .defineInRange("MaxCannonWorkMillisPerTick", 20, 1, 50);

    private static final ModConfigSpec.BooleanValue TICK_PROTECTION = BUILDER
            .comment("Enable the per-cannon work budget and slow-server-tick backoff. Does not affect material or fuel protections.")
            .comment("启用单炮工作时间预算与服务器卡顿时的自动降速；不影响材料与燃料保护。")
            .define("EnableCannonTickProtection", true);

    private static final ModConfigSpec.IntValue LAZY_TICK = BUILDER
            .comment("Retry interval (in game ticks) while the cannon is unable to print. 1 = vanilla behaviour, 5 = suggested.")
            .comment("蓝图炮无法打印时的重试间隔（游戏刻）。1 等同原版，建议 5。范围 1~200。")
            .defineInRange("lazyTick", 5, 1, 200);

    private static final ModConfigSpec.ConfigValue<List<? extends String>> BLACKS_STRING = BUILDER
            .comment("Blocks in this list will not be broken/replaced by the blueprint cannon (void boiler protection).")
            .comment("Example: [\"create:blaze_burner\"]. Entries must be valid block IDs.")
            .comment("列表内的方块不会被蓝图加农炮破坏/替换，可阻止“虚空锅炉”问题。示例：[\"create:blaze_burner\"]。")
            .defineListAllowEmpty("blocks_unbreak", List.of("create:blaze_burner"), Config::validateBlockId);

    private static final ModConfigSpec.BooleanValue DEBUG = BUILDER
            .comment("Log a message when the cannon tries to break a block protected by blocks_unbreak.")
            .comment("蓝图炮尝试破坏受保护方块时是否在日志中提示。")
            .define("debug", true);

    private static final ModConfigSpec.BooleanValue ALLOW_GUNPOWDER_BLOCK = BUILDER
            .comment("Whether supported gunpowder bags (cratedelight:gunpowder_bag) and external gunpowder may refuel the schematicannon.")
            .comment("是否允许已兼容的袋装火药（cratedelight:gunpowder_bag）及相邻容器中的火药为蓝图炮补充燃料。")
            .define("gunpowder_blocks_compat", false);

    static final ModConfigSpec SPEC = BUILDER.build();

    public static void load() {
        // Listeners must be installed before registration: Forge Config API Port loads COMMON synchronously.
        NeoForgeModConfigEvents.loading(Createfastschematiccannon.MODID).register(Config::onConfigEvent);
        NeoForgeModConfigEvents.reloading(Createfastschematiccannon.MODID).register(Config::onConfigEvent);
        try {
            LegacyConfigMigration.migrate(FabricLoader.getInstance().getConfigDir());
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot migrate CFC legacy configuration", exception);
        }
        NeoForgeConfigRegistry.INSTANCE.register(Createfastschematiccannon.MODID, ModConfig.Type.COMMON, SPEC);
    }

    private static void onConfigEvent(ModConfig config) {
        if (config.getSpec() == SPEC) {
            LoadPara();
        }
    }

    static synchronized void LoadPara() {
        applySettings(ENABLE_CFC.get(), SCHEMATIC_SPEED_UP_PER_TICK.get(), MAX_TICK_WORK_MILLIS.get(),
                TICK_PROTECTION.get(), LAZY_TICK.get(), BLACKS_STRING.get(), DEBUG.get(), ALLOW_GUNPOWDER_BLOCK.get());
        Createfastschematiccannon.LOGGER.info(
                "CFC configuration applied: speed={}, maxWork={}ms, tickProtection={}, lazyTick={}, blocks_unbreak={}, debug={}, gunpowderCompat={}",
                SchematicSpeedupPerTick, maxCannonWorkMillisPerTick, enableCannonTickProtection, lazyTick,
                blocks_unbreak, enable_debug, enable_gunpowder_blocks_compat);
    }

    /**
     * Only validate the resource-location syntax here. Deliberately do NOT query the live block
     * registry: this config is loaded from our onInitialize while unrelated mods may not have
     * registered their blocks yet (those entries would be silently stripped from the TOML), and
     * {@code ResourceLocation.parse} would throw for a malformed entry and abort mod loading.
     * An entry that does not exist simply never matches at runtime (matching uses registry keys).
     */
    private static boolean validateBlockId(final Object obj) {
        return obj instanceof String id && !id.isBlank() && ResourceLocation.tryParse(id) != null;
    }

    static boolean isValidSetting(String key, Object value) {
        ModConfigSpec.ValueSpec setting = SPEC.getSpec().get(key);
        return setting != null && setting.test(value);
    }
}
