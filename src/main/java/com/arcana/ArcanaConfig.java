package com.arcana;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ArcanaConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<String> OWNER_UUID;
    public static final ForgeConfigSpec.BooleanValue KEEP_INVENTORY;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        OWNER_UUID = b.comment("UUID del creador. Obligatorio en servidor dedicado; vacío en un jugador.")
                .define("ownerUuid", "");
        KEEP_INVENTORY = b.comment("Conservar inventario y experiencia al morir.")
                .define("keepInventory", true);
        SPEC = b.build();
    }
}
