package com.xlxyvergil.xlverswarframe.workbench;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/**
 * 1.21.1 物品栈的 NBT 往返：存档数据结构为 {@code ItemStack.save(HolderLookup.Provider)}，
 * 读取为 {@code ItemStack.parseOptional}。只用内置注册表即可覆盖本模组的全部数据组件。
 */
final class StackNbt {
    private StackNbt() {}

    private static final class BuiltinProvider {
        static final HolderLookup.Provider INSTANCE = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    static HolderLookup.Provider provider() {
        return BuiltinProvider.INSTANCE;
    }

    static CompoundTag save(ItemStack stack) {
        return stack.save(provider()) instanceof CompoundTag compound ? compound : new CompoundTag();
    }

    /** 解析失败（损坏/未知组件）一律返回空栈，不抛异常。 */
    static ItemStack parse(CompoundTag tag) {
        if (tag == null) {
            return ItemStack.EMPTY;
        }
        try {
            ItemStack parsed = ItemStack.parseOptional(provider(), tag);
            return parsed == null ? ItemStack.EMPTY : parsed;
        } catch (RuntimeException invalid) {
            return ItemStack.EMPTY;
        }
    }
}
