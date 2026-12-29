package com.lincstoel.creativecrafting.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Saved as creative_crafting-client.toml. For looks only, so every player can choose for themselves. */
final class ClientConfig {
    static final ModConfigSpec SPEC;
    static final ModConfigSpec.BooleanValue SHOW_TRANSFORMATION_BARS;

    static {
        var builder = new ModConfigSpec.Builder();
        SHOW_TRANSFORMATION_BARS = builder
                .comment("Whether items in the world have a bar above them that shows how far along their transformation is")
                .define("showTransformationBars", true);
        SPEC = builder.build();
    }

    private ClientConfig() {}
}
