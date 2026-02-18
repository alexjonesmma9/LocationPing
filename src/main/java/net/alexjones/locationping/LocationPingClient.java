package net.alexjones.locationping;

import net.alexjones.locationping.client.PingRender; // We will create this next
import net.minecraft.client.gui.screen.Screen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.command.argument.ArgumentTypes;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;
import com.mojang.brigadier.arguments.StringArgumentType;

public class LocationPingClient implements ClientModInitializer {

    private static KeyBinding pingKey;
    private static KeyBinding customPingKey;
    private static KeyBinding managerKey;
    private static KeyBinding settingsKey;

    @Override
    public void onInitializeClient() {
        // Load config
        PingConfig.load();
        PingManager.INSTANCE.startPolling();

        // 1. Keybinds
        pingKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.locationping.ping",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_P,
                "category.locationping.general"
        ));

        customPingKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.locationping.custom",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_O,
                "category.locationping.general"
        ));
        
        managerKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.locationping.manager",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_I,
                "category.locationping.general"
        ));

        settingsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.locationping.settings",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_GRAVE_ACCENT,
                "category.locationping.general"
        ));

        // 2. Input Handling
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (managerKey.wasPressed()) {
                client.setScreen(new net.alexjones.locationping.client.PingManagerScreen(null));
            }
            while (settingsKey.wasPressed()) {
                if (Screen.hasControlDown()) {
                    client.setScreen(PingConfigScreen.createScreen(null));
                }
            }
            while (pingKey.wasPressed()) {
                if (client.player != null) {
                    // Requires any login
                    if (PingConfig.getSessionToken().isEmpty()) {
                         client.player.sendMessage(Text.of("§cPlease /pinglogin first!"), false);
                         continue;
                    }
                    int duration = PingConfig.getMyPingDurationMinutes();
                    PingManager.INSTANCE.sendPing(
                            client.player.getX(),
                            client.player.getY(),
                            client.player.getZ(),
                            client.player.getName().getString() + " [LOC]",
                            client.player.getWorld().getRegistryKey().getValue().toString(),
                            duration + "m",
                            "LOCATION"
                    );
                }
            }

            while (customPingKey.wasPressed()) {
                // Must be ADMIN
                if (!"ADMIN".equals(PingConfig.getSessionRole())) {
                     if (client.player != null) client.player.sendMessage(Text.of("§cOnly admins can send custom pings."), false);
                } else {
                    client.setScreen(new net.alexjones.locationping.client.CustomPingScreen());
                }
            }
        });

        // 3. Commands
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            // Login
            dispatcher.register(literal("pinglogin")
                    .then(argument("password", StringArgumentType.string())
                            .executes(context -> {
                                String pass = StringArgumentType.getString(context, "password");
                                String username = MinecraftClient.getInstance().getSession().getUsername();
                                PingManager.INSTANCE.login(username, pass);
                                return 1;
                            })));
            
            // Admin Login (Same logic, different command per preference, but effectively the same call if pass is checked on server)
            // But specifically useful to distinct intent.
            dispatcher.register(literal("adminlogin")
                    .then(argument("password", StringArgumentType.string())
                            .executes(context -> {
                                String pass = StringArgumentType.getString(context, "password");
                                String username = MinecraftClient.getInstance().getSession().getUsername();
                                PingManager.INSTANCE.login(username, pass);
                                return 1;
                            })));

            dispatcher.register(literal("pingurl")
                    .then(argument("url", StringArgumentType.string())
                            .executes(context -> {
                                String url = StringArgumentType.getString(context, "url");
                                PingConfig.setServerUrl(url);
                                context.getSource().sendFeedback(Text.of("§aServer URL updated!"));
                                return 1;
                            })));
            
            dispatcher.register(literal("pingdelete")
                    .then(argument("id", StringArgumentType.string())
                            .executes(context -> {
                                String id = StringArgumentType.getString(context, "id");
                                PingManager.INSTANCE.deletePing(id);
                                return 1;
                            })));
            
            // Blacklist
            dispatcher.register(literal("blacklist")
                    .then(literal("add")
                        .then(argument("ign", StringArgumentType.string())
                            .executes(context -> {
                                String ign = StringArgumentType.getString(context, "ign");
                                PingManager.INSTANCE.adminBlacklist(ign, true);
                                return 1;
                            })))
                    .then(literal("show")
                            .executes(context -> {
                                PingManager.INSTANCE.showBlacklist();
                                return 1;
                            })));

            // Settings Command
            dispatcher.register(literal("pingmod")
                    .then(literal("settings")
                            .executes(context -> {
                                MinecraftClient client = MinecraftClient.getInstance();
                                // Run on next tick to avoid closing immediately if opened from chat
                                client.send(() -> client.setScreen(net.alexjones.locationping.PingConfigScreen.createScreen(null)));
                                return 1;
                            })));
        });

        // 4. Rendering
        WorldRenderEvents.AFTER_TRANSLUCENT.register(PingRender::renderWorld);
        HudRenderCallback.EVENT.register(PingRender::renderHud);
    }
}
