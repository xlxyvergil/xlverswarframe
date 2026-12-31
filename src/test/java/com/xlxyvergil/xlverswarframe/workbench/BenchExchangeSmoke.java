package com.xlxyvergil.xlverswarframe.workbench;

import net.minecraft.nbt.CompoundTag;
import java.util.ArrayList;
import java.util.Map;

/** The production transaction engine with serialized cells, not a simulated Forge player. */
public final class BenchExchangeSmoke {
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    static void run(CompoundTag frame, CompoundTag card) {
        var tx = new BenchExchange<CompoundTag>(CompoundTag::equals, CompoundTag::copy);
        check(tx.fresh(5,5,9,9) && !tx.fresh(5,6,9,9) && !tx.fresh(5,5,9,8));
        CompoundTag empty = new CompoundTag();
        CompoundTag[] cells = {frame.copy(), card.copy(), empty};
        var host = new BenchExchange.Cell<CompoundTag>(() -> cells[0], v -> cells[0] = v);
        var cursor = new BenchExchange.Cell<CompoundTag>(() -> cells[1], v -> cells[1] = v);
        var bag = new BenchExchange.Cell<CompoundTag>(() -> cells[2], v -> cells[2] = v);
        var stale = tx.new Plan(host, cursor);
        cells[1].getCompound("tag").putInt(ModFormat.LEVEL, 4);
        check(!stale.swap(() -> true) && cells[0].equals(frame) && stale.beforeB.equals(card));
        cells[1] = card.copy();
        var plan = tx.new Plan(host, cursor);
        var staged = ModFormat.stage(plan.beforeA, Map.of(0, plan.beforeB), Map.of());
        check(!plan.publish(staged, empty, () -> false) && cells[0].equals(frame) && cells[1].equals(card));
        // Silently refused second write: readback must undo the first write as well.
        var refuses = new BenchExchange.Cell<CompoundTag>(() -> cells[1], v -> {});
        check(!tx.new Plan(host, refuses).publish(staged, empty, () -> true));
        check(cells[0].equals(frame) && cells[1].equals(card));
        check(plan.publish(staged, empty, () -> true));
        check(cells[1].isEmpty() && ModFormat.read(cells[0]).cards().equals(Map.of(0, card)));
        var take = tx.new Plan(host, bag);
        var old = ModFormat.read(take.beforeA);
        check(take.publish(ModFormat.stage(take.beforeA, Map.of(), old.overrides()), old.cards().get(0), () -> true));
        check(cells[2].equals(card) && ModFormat.read(cells[0]).cards().isEmpty());
        var put = tx.new Plan(host, bag);
        check(put.publish(ModFormat.stage(put.beforeA, Map.of(0, put.beforeB), Map.of()), empty, () -> true));
        var returned = new ArrayList<CompoundTag>();
        Runnable close = () -> { returned.add(cells[0]); cells[0] = empty; };
        tx.close(close);
        tx.close(close);
        check(!tx.fresh(5,5,9,9) && !tx.new Plan(host, bag).swap(() -> true));
        check(returned.size() == 1 && ModFormat.read(returned.get(0)).cards().equals(Map.of(0, card)));
        check(cells[0].isEmpty() && cells[1].isEmpty() && cells[2].isEmpty());
        System.out.println("BenchExchangeSmoke PASS");
    }
}
