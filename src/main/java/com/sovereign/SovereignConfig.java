package com.sovereign;

import net.minecraftforge.common.ForgeConfigSpec;

public final class SovereignConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue WORLD_END_KILLS_PLAYERS;
    public static final ForgeConfigSpec.DoubleValue PHASE2_HEALTH;
    public static final ForgeConfigSpec.DoubleValue PHASE2_MAX_HIT_FRACTION;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        WORLD_END_KILLS_PLAYERS = b
                .comment("THE WORLD IS END also kills players (true = everything is erased, false = players survive).")
                .define("worldEndKillsPlayers", true);
        PHASE2_HEALTH = b
                .comment("Real health of Phase 2.")
                .defineInRange("phase2Health", 20000.0D, 100.0D, 1.0E7D);
        PHASE2_MAX_HIT_FRACTION = b
                .comment("A single hit can never remove more than this fraction of Phase 2 max health.")
                .defineInRange("phase2MaxHitFraction", 0.02D, 0.0001D, 1.0D);
        SPEC = b.build();
    }

    private SovereignConfig() {
    }
}
