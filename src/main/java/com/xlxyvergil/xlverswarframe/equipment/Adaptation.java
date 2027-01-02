package com.xlxyvergil.xlverswarframe.equipment;

import com.google.common.collect.MapMaker;
import com.xlxyvergil.xlvlib.shield.ShieldListener;
import com.xlxyvergil.xlvlib.shield.ShieldSnapshot;
import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import java.util.Map;

/** Main-thread adaptation state; a stack is added only after shield or health damage. */
public final class Adaptation {
    public static final ResourceLocation CARD_ID = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "adaptation");
    private record State(DamageType type, int stacks, long expires) { }
    private static final Map<ServerPlayer, State> STATES = new MapMaker().weakKeys().makeMap();
    private record Pending(DamageType type, float health) { }
    private static final Map<ServerPlayer, Pending> PENDING = new MapMaker().weakKeys().makeMap();

    // Lib suppresses afterDamage during potion ticks. Resolve a pending health
    // drop before the next hit or at the next player tick, never on a timer alone.
    static void settle(ServerPlayer player) {
        Pending pending = PENDING.get(player);
        if (pending == null) return;
        if (player.getHealth() < pending.health()) confirm(player);
        else PENDING.remove(player);
    }
    private Adaptation() { }

    static float mitigate(ServerPlayer player, DamageSource source, float amount) {
        var rank = InstalledMods.level(player, CARD_ID);
        if (rank.isEmpty()) { clear(player); return amount; }
        settle(player);
        DamageType type = source.type();
        State state = STATES.get(player);
        long time = player.level().getGameTime();
        double reduction = state != null && state.expires() > time && state.type().equals(type)
                ? Math.min(.9D, state.stacks() * .1D * (rank.getAsInt() + 1) / 11D) : 0D;
        // Lib calls CombatRule.mitigate immediately before shield processing. The
        // shield callback or afterDamage below confirms the hit exactly once.
        PENDING.put(player, new Pending(type, player.getHealth()));
        return (float) (amount * (1D - reduction));
    }
    static void shieldChanged(ServerPlayer player, ShieldListener.Reason reason, ShieldSnapshot before, ShieldSnapshot after) {
        if ((reason == ShieldListener.Reason.HIT || reason == ShieldListener.Reason.BREAK
                || reason == ShieldListener.Reason.BREAK_NO_GATE) && after.current() < before.current()) confirm(player);
    }
    static void healthDamage(ServerPlayer player, DamageSource source) {
        Pending pending = PENDING.get(player);
        if (pending != null && source != null && pending.type().equals(source.type())) confirm(player);
    }
    private static void confirm(ServerPlayer player) {
        Pending pending = PENDING.remove(player);
        if (pending == null) return;
        DamageType type = pending.type();
        var rank = InstalledMods.level(player, CARD_ID);
        if (rank.isEmpty()) return;
        long now = player.level().getGameTime();
        State old = STATES.get(player);
        int count = old != null && old.expires() > now && old.type().equals(type) ? old.stacks() + 1 : 1;
        double perStack = .1D * (rank.getAsInt() + 1) / 11D;
        count = Math.min(count, (int) Math.ceil(.9D / perStack));
        long duration = Math.max(1, (long) Math.ceil(400D * (rank.getAsInt() + 1) / 11D));
        STATES.put(player, new State(type, count, now + duration));
    }
    static void clear(ServerPlayer player) { STATES.remove(player); PENDING.remove(player); }
}
