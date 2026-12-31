package com.xlxyvergil.xlverswarframe.equipment;

import net.minecraft.nbt.CompoundTag;

/** Storage format checks only; these do not simulate a player, menu or death. */
public final class EquipmentStorageSmoke {
    private EquipmentStorageSmoke() {}
    public static void run() {
        CompoundTag saved = new CompoundTag();
        saved.putInt("version", 1);
        if (!EquipmentFormat.supported(saved)) throw new AssertionError("current version");
        if (!EquipmentFormat.supported(new CompoundTag())) throw new AssertionError("empty version");
        CompoundTag unknown = new CompoundTag();
        unknown.putInt("version", 99);
        unknown.putString("future", "preserve me");
        if (EquipmentFormat.supported(unknown)) throw new AssertionError("unknown version");
        CompoundTag malformed = new CompoundTag();
        malformed.putInt("version", 1);
        malformed.putString("item", "wrong type");
        if (EquipmentFormat.supported(malformed)) throw new AssertionError("malformed item type");
        saved.put("item", new CompoundTag());
        if (!EquipmentFormat.supported(saved)) throw new AssertionError("compound item type");
        try { providerHandles(); } catch (ReflectiveOperationException | java.io.IOException ex) { throw new AssertionError(ex); }
    }

    private static final class MutableId {
        int id;
        @Override public int hashCode() { return id; }
        @Override public boolean equals(Object other) { return other instanceof MutableId that && that.id == id; }
    }

    /** Inspect the actual private provider without bootstrapping players/registries or resolving the lazy payload. */
    @SuppressWarnings("unchecked")
    private static void providerHandles() throws ReflectiveOperationException, java.io.IOException {
        Class<?> runtime = EquipmentRuntime.class;
        var provider = new EquipmentRuntime.Provider(null);
        var first = provider.handle();
        if (!first.isPresent() || first != provider.handle()) throw new AssertionError("unstable handle");
        provider.invalidate();
        provider.invalidate();
        var second = provider.handle();
        if (first.isPresent() || !second.isPresent() || second == first || second != provider.handle())
            throw new AssertionError("stale handle");
        var field = runtime.getDeclaredField("CLONE_SOURCE");
        field.setAccessible(true);
        var index = (java.util.Map<Object, Object>) field.get(null);
        MutableId old = new MutableId(), next = new MutableId();
        index.put(old, savedMarker);
        old.id = next.id = 42;
        if (index.get(old) != savedMarker || index.get(next) != null) throw new AssertionError("mutable player ID");
        index.remove(old);
        try (var bytes = runtime.getResourceAsStream("EquipmentRuntime.class")) {
            String symbols = new String(bytes.readAllBytes(), java.nio.charset.StandardCharsets.ISO_8859_1);
            for (String forbidden : new String[]{"reviveCaps", "invalidateCaps", "revive", "isWasDeath"}) {
                if (symbols.contains(forbidden)) throw new AssertionError("entity lifecycle mutation or death filtering: " + forbidden);
            }
        }
        System.out.println("EquipmentStorageSmoke PASS: invalidation, lazy handle reuse, mutable ID identity, Clone lifecycle guard");
    }
    private static final Object savedMarker = new Object();
}
