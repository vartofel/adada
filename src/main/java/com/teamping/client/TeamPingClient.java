package com.teamping.client;

import com.teamping.TeamPing;
import com.teamping.net.Payloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class TeamPingClient implements ClientModInitializer {
    private static final int HEARTBEAT_TICKS = 100;

    public static KeyBinding toggleKey;

    private boolean active;
    private Payloads.State lastSent;
    private int sinceSend;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = KeyBinding.Category.create(TeamPing.id("main"));
        toggleKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.teamping.toggle", GLFW.GLFW_KEY_G, category));

        ClientPlayNetworking.registerGlobalReceiver(Payloads.Marker.ID,
                (payload, context) -> Markers.update(payload));
        ClientPlayNetworking.registerGlobalReceiver(Payloads.Remove.ID,
                (payload, context) -> Markers.remove(payload.owner()));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            active = false;
            lastSent = null;
            Markers.clear();
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> lastSent = null);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);

        // addFirst: drawn underneath the vanilla HUD, so it never covers the hotbar or chat.
        HudElementRegistry.addFirst(TeamPing.id("markers"), MarkerHud::render);
    }

    private void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        Markers.tick();

        boolean serverHasMod = ClientPlayNetworking.canSend(Payloads.State.ID);
        while (toggleKey.wasPressed()) {
            if (!serverHasMod) {
                client.player.sendMessage(Text.translatable("teamping.no_server"), true);
                continue;
            }
            active = !active;
            client.player.sendMessage(active
                    ? Text.translatable("teamping.on", Config.get().channel)
                    : Text.translatable("teamping.off"), true);
        }
        if (!serverHasMod) return;

        Payloads.State state = new Payloads.State(active, Config.get().channel, Config.get().rgb(),
                count(client, Items.ENDER_PEARL),
                count(client, Items.GOLDEN_APPLE),
                count(client, Items.ENCHANTED_GOLDEN_APPLE));

        // Send immediately on any change, otherwise only as an occasional heartbeat.
        if (!state.equals(lastSent) || ++sinceSend >= HEARTBEAT_TICKS) {
            if (lastSent != null && lastSent.channel() != state.channel()) Markers.clear();
            ClientPlayNetworking.send(state);
            lastSent = state;
            sinceSend = 0;
        }
    }

    private static int count(MinecraftClient client, Item item) {
        int total = 0;
        for (ItemStack stack : client.player.getInventory().getMainStacks()) {
            if (stack.isOf(item)) total += stack.getCount();
        }
        ItemStack offHand = client.player.getOffHandStack();
        if (offHand.isOf(item)) total += offHand.getCount();
        return total;
    }
}
