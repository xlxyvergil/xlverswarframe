package com.xlxyvergil.xlverswarframe.loot;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.config.WarframeConfig;
import com.xlxyvergil.xlverswarframe.content.WarframeItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * 战甲专用容量翻倍材料（{@code xlverswarframe:orokin_reactor}）的宝箱战利品注入。
 *
 * <p>获取方式与 Lib 的 {@code xlvlib:orokin_catalyst} 相同：下界要塞/堡垒遗迹四类宝箱与末地城宝箱，
 * 各自独立低几率池，默认几率 5%（1/20）、每次命中 1 个；池名独立为
 * {@code xlverswarframe_orokin_reactor}，不与 Lib 催化剂池冲突或替代。</p>
 */
@Mod.EventBusSubscriber(modid = Xlverswarframe.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WarframeLootHandler {
    public static final Set<ResourceLocation> NETHER_TABLES = Set.of(
            new ResourceLocation("minecraft", "chests/nether_bridge"),
            new ResourceLocation("minecraft", "chests/bastion_treasure"),
            new ResourceLocation("minecraft", "chests/bastion_other"),
            new ResourceLocation("minecraft", "chests/bastion_bridge"),
            new ResourceLocation("minecraft", "chests/bastion_hoglin_stable")
    );
    public static final ResourceLocation END_CITY_TABLE = new ResourceLocation("minecraft", "chests/end_city_treasure");
    public static final String POOL_NAME = "xlverswarframe_orokin_reactor";
    public static final float DEFAULT_CHANCE = 0.05F;
    public static final int DEFAULT_MIN = 1;
    public static final int DEFAULT_MAX = 1;

    private WarframeLootHandler() {
    }

    public static boolean targets(@Nullable ResourceLocation id) {
        return id != null && (NETHER_TABLES.contains(id) || END_CITY_TABLE.equals(id));
    }

    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        if (!targets(event.getName())) {
            return;
        }
        boolean nether = NETHER_TABLES.contains(event.getName());
        addItemPool(event.getTable(), POOL_NAME, WarframeItems.REACTOR.get(),
                nether ? WarframeConfig.orokinReactorLootNetherChance() : WarframeConfig.orokinReactorLootEndChance(),
                nether ? WarframeConfig.orokinReactorLootNetherMin() : WarframeConfig.orokinReactorLootEndMin(),
                nether ? WarframeConfig.orokinReactorLootNetherMax() : WarframeConfig.orokinReactorLootEndMax());
    }

    /** 追加与 Lib 催化剂相同形状的独立低几率池。 */
    public static void addItemPool(LootTable table) {
        addItemPool(table, POOL_NAME, WarframeItems.REACTOR.get(), DEFAULT_CHANCE, DEFAULT_MIN, DEFAULT_MAX);
    }

    public static void addItemPool(LootTable table, String name, Item item, float chance, int minCount, int maxCount) {
        if (chance <= 0.0F || minCount <= 0 || minCount > maxCount) {
            return;
        }
        int n = (int) Math.round(1.0 / chance);
        int minRoll = 2 - n;
        LootPool pool = LootPool.lootPool()
                .name(name)
                .setRolls(UniformGenerator.between(minRoll, 1))
                .add(LootItem.lootTableItem(item)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(minCount, maxCount))))
                .build();
        table.addPool(pool);
    }
}
