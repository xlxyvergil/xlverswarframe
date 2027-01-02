package com.xlxyvergil.xlverswarframe.workbench;

import com.xlxyvergil.xlvlib.modding.ModdingPolarity;
import com.xlxyvergil.xlvlib.util.ItemNbtHelper;
import com.xlxyvergil.xlverswarframe.content.WarframeModItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Current 12-slot v2 format only; anything else stays read-only. Never normalize unreadable data.
 *
 * <p>1.21.1：卡牌条目为 1.21 形态的 {@code ItemStack.save} 结构（{@code id}/{@code count}/数据组件），
 * 结构校验改为「可反序列化 + 单件 + 本模组卡牌物品 + 规范重存一致 + 自定义 NBT 仅含三键」。</p>
 */
final class ModFormat {
    static final String KEY = "xlverswarframe_mods";
    static final String LEVEL = "xlvlib_fusion_level";
    private static final Set<String> CARD_KEYS = Set.of("xlvlib_variant", "xlvlib_series", LEVEL);
    enum State { OK, UNKNOWN_VERSION, CORRUPT, LIMIT }
    record Data(State state, Map<Integer, CompoundTag> cards, Map<Integer, ModdingPolarity> overrides, boolean catalyzed) {
        private Data(State state) { this(state, Map.of(), Map.of(), false); }
    }
    private ModFormat() {}

    // Bound traversal before copy/save. Arrays count as leaves; compound/list depth is capped.
    static boolean bounded(CompoundTag tag) {
        return tag != null && measure(tag, 0, 65536) >= 0;
    }
    private static int measure(Tag tag, int depth, int remaining) {
        if (depth > 16 || remaining < 32) return -1;
        remaining -= 32;
        if (tag instanceof CompoundTag compound) {
            for (String key : compound.getAllKeys()) {
                if (key.length() > 256) return -1;
                remaining = measure(compound.get(key), depth + 1, remaining - 3 * key.length());
                if (remaining < 0) return -1;
            }
        } else if (tag instanceof ListTag list) {
            for (Tag child : list) {
                remaining = measure(child, depth + 1, remaining);
                if (remaining < 0) return -1;
            }
        } else {
            int size = tag.sizeInBytes();
            if (size < 0 || size > remaining / 2) return -1;
            remaining -= 2 * size;
        }
        return remaining;
    }

    static Data read(CompoundTag host) {
        if (!bounded(host)) return new Data(State.LIMIT);
        if (!host.contains(KEY)) return new Data(State.OK);
        if (!(host.get(KEY) instanceof CompoundTag root) || !root.contains("version", Tag.TAG_INT)) return new Data(State.CORRUPT);
        int version = root.getInt("version");
        if (version != 2) return new Data(State.UNKNOWN_VERSION);
        if (!root.contains("catalyzed", Tag.TAG_BYTE)
                || (root.getByte("catalyzed") & ~1) != 0) return new Data(State.CORRUPT);
        if (root.size() != 4 || !(root.get("cards") instanceof CompoundTag cards)
                || !(root.get("overrides") instanceof CompoundTag overrides)) return new Data(State.CORRUPT);
        Map<Integer, CompoundTag> items = new HashMap<>();
        Map<Integer, ModdingPolarity> polarities = new HashMap<>();
        for (String key : cards.getAllKeys()) {
            if (!key.matches("[0-9]|1[01]") || !(cards.get(key) instanceof CompoundTag item) || !validCard(item)) return new Data(State.CORRUPT);
            items.put(Integer.parseInt(key), item.copy());
        }
        for (String key : overrides.getAllKeys()) {
            ModdingPolarity polarity = ModdingPolarity.byId(overrides.getString(key));
            if (!key.matches("[0-9]") || polarity == null || !polarity.isSelectable()) return new Data(State.CORRUPT);
            polarities.put(Integer.parseInt(key), polarity);
        }
        return new Data(State.OK, Map.copyOf(items), Map.copyOf(polarities), root.getBoolean("catalyzed"));
    }

    // A card is a leaf, not a general inventory. Reject unknown extensions rather than strip them.
    static boolean validCard(CompoundTag item) {
        if (item == null || !bounded(item)) return false;
        ItemStack stack = StackNbt.parse(item);
        if (stack.isEmpty() || stack.getCount() != 1 || !(stack.getItem() instanceof WarframeModItem)) return false;
        // 必须是规范的 1.21 栈结构（不接受携带多余/非法字段的原始 tag）。
        if (!item.equals(StackNbt.save(stack))) return false;
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        if (!CARD_KEYS.containsAll(tag.getAllKeys())) return false;
        if (!"warframe_mod".equals(tag.getString("xlvlib_series"))) return false;
        String rawId = tag.getString("xlvlib_variant");
        ResourceLocation id = ResourceLocation.tryParse(rawId);
        return id != null && id.toString().equals(rawId) && !id.getPath().isEmpty()
                && (!tag.contains(LEVEL) || tag.contains(LEVEL, Tag.TAG_INT) && tag.getInt(LEVEL) >= 0);
    }

    /** Prepare a detached tag only; registry and complete gameplay checks still required. */
    static CompoundTag stage(CompoundTag host, Map<Integer, CompoundTag> items, Map<Integer, ModdingPolarity> overrides, boolean catalyzed) {
        if (read(host).state() != State.OK || items.size() > CandidateRules.SLOT_COUNT
                || overrides.size() > CandidateRules.ARCANE_START) return null;
        CompoundTag root = new CompoundTag(), cards = new CompoundTag(), polarities = new CompoundTag();
        for (var entry : items.entrySet()) {
            if (!bounded(entry.getValue()) || !validCard(entry.getValue())) return null;
            cards.put(entry.getKey().toString(), entry.getValue().copy());
        }
        overrides.forEach((slot, value) -> polarities.putString(slot.toString(), value.id()));
        root.putInt("version", 2);
        root.putBoolean("catalyzed", catalyzed);
        root.put("cards", cards);
        root.put("overrides", polarities);
        CompoundTag staged = host.copy();
        staged.put(KEY, root);
        return read(staged).state() == State.OK ? staged : null;
    }
}
