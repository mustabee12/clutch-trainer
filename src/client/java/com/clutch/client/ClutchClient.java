package com.clutch.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class ClutchClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("clutchtrainer", "main"));
        KeyMapping toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.clutchtrainer.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F4, category));
        KeyMapping menu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.clutchtrainer.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            while (toggle.consumeClick()) client.player.connection.sendCommand("clutch toggle");
            while (menu.consumeClick()) client.setScreen(new ClutchScreen(0));
        });
    }
}
