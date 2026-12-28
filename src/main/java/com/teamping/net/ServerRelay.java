package com.teamping.net;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Keeps each player's state and forwards markers only to players on the same channel. */
public final class ServerRelay {
    private static final Map<UUID, Payloads.State> STATES = new HashMap<>();
    private static final Set<UUID> VISIBLE = new HashSet<>();

    private ServerRelay() {}

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(Payloads.State.ID, (payload, context) -> {
            UUID id = context.player().getUuid();
            Payloads.State clean = new Payloads.State(payload.active(),
                    Math.clamp(payload.channel(), 1, 1000), payload.rgbColor() & 0xFFFFFF,
                    Math.clamp(payload.pearls(), 0, 9999), Math.clamp(payload.gaps(), 0, 9999),
                    Math.clamp(payload.notches(), 0, 9999));
            Payloads.State old = STATES.put(id, clean);
            if (old != null && old.channel() != clean.channel()) {
                hide(context.server(), id);
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(ServerRelay::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUuid();
            STATES.remove(id);
            hide(server, id);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            STATES.clear();
            VISIBLE.clear();
        });
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayerEntity owner : PlayerLookup.all(server)) {
            UUID id = owner.getUuid();
            Payloads.State state = STATES.get(id);
            if (state == null || !state.active() || !owner.isAlive() || owner.isSpectator()) {
                hide(server, id);
                continue;
            }
            VISIBLE.add(id);
            Payloads.Marker marker = new Payloads.Marker(id,
                    owner.getEntityWorld().getRegistryKey().getValue().toString(),
                    owner.getX(), owner.getY(), owner.getZ(), state);

            for (ServerPlayerEntity viewer : PlayerLookup.all(server)) {
                Payloads.State viewerState = STATES.get(viewer.getUuid());
                if (viewer != owner && viewerState != null && viewerState.channel() == state.channel()
                        && ServerPlayNetworking.canSend(viewer, Payloads.Marker.ID)) {
                    ServerPlayNetworking.send(viewer, marker);
                }
            }
        }
    }

    private static void hide(MinecraftServer server, UUID owner) {
        if (!VISIBLE.remove(owner)) return;
        for (ServerPlayerEntity viewer : PlayerLookup.all(server)) {
            if (ServerPlayNetworking.canSend(viewer, Payloads.Remove.ID)) {
                ServerPlayNetworking.send(viewer, new Payloads.Remove(owner));
            }
        }
    }
}
