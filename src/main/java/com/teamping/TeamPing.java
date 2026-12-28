package com.teamping;

import com.teamping.net.Payloads;
import com.teamping.net.ServerRelay;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;

public final class TeamPing implements ModInitializer {
    public static final String MOD_ID = "teamping";

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        Payloads.register();
        ServerRelay.register();
    }
}
