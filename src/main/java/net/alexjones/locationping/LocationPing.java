package net.alexjones.locationping;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.text.Text;

public class LocationPing implements ModInitializer {

    @Override
    public void onInitialize() {
        PingConfig.load();
        
        // Note: Since this is a client-side logic mod but running in common, 
        // we ideally register commands on ClientMod. But for simplicity let's do it here
        // or ensure we only register client commands.
        // Actually, Fabric separates nicely. I will move command registration to Client entrypoint
        // because these are /pinglogin acting on the client strictly.
        // So this main init might be empty.
    }
}
