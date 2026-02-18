package net.alexjones.locationping;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class PingConfigScreen {

    public static Screen createScreen(Screen parent) {
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Text.of("Location Ping Settings"));

        ConfigCategory general = builder.getOrCreateCategory(Text.of("General"));
        ConfigEntryBuilder entryBuilder = builder.entryBuilder();

        // 1. My Ping Duration (1-5 min slider)
        general.addEntry(entryBuilder.startIntSlider(Text.of("My Ping Duration (Minutes)"), PingConfig.getMyPingDurationMinutes(), 1, 5)
                .setDefaultValue(5)
                .setTooltip(Text.of("How long your location ping stays visible."))
                .setSaveConsumer(PingConfig::setMyPingDurationMinutes)
                .build());

        // 2. Default Ping Duration (for everything else/default logic) (1-10 min slider)
        general.addEntry(entryBuilder.startIntSlider(Text.of("Standard Ping Duration (Minutes)"), PingConfig.getStandardPingDurationMinutes(), 1, 10)
                .setDefaultValue(10)
                .setTooltip(Text.of("Default duration for pings."))
                .setSaveConsumer(PingConfig::setStandardPingDurationMinutes)
                .build());

        // Toggle Recieve
        general.addEntry(entryBuilder.startBooleanToggle(Text.of("Receive Pings"), PingConfig.getReceivePings())
                .setDefaultValue(true)
                .setTooltip(Text.of("If disabled, no pings will be shown."))
                .setSaveConsumer(PingConfig::setReceivePings)
                .build());

        // Scale
        general.addEntry(entryBuilder.startDoubleField(Text.of("Waypoint Scale"), PingConfig.getWaypointScale())
                .setDefaultValue(1.0)
                .setTooltip(Text.of("Scale multiplier for ping rendering (e.g. 0.5 to 2.0)."))
                .setSaveConsumer(PingConfig::setWaypointScale)
                .build());

        // Open Manager Instruction
        general.addEntry(entryBuilder.startTextDescription(Text.of("§e[!] To Manage Pings, Press 'I' (Default) in-game."))
                .build());
        
        // Note: Cloth Config does not natively support action buttons in the list.
        // Users must use the keybind to access the manager.

        ConfigCategory colors = builder.getOrCreateCategory(Text.of("Colors"));

        // 3. My Ping Color
        colors.addEntry(entryBuilder.startColorField(Text.of("My Ping Color"), PingConfig.getMyPingColor())
                .setDefaultValue(0xFF00FF)
                .setTooltip(Text.of("Color for your own location pings."))
                .setSaveConsumer(PingConfig::setMyPingColor)
                .build());

        // 4. Coord Ping Color
        colors.addEntry(entryBuilder.startColorField(Text.of("Coord/Admin Ping Color"), PingConfig.getCoordPingColor())
                .setDefaultValue(0xFFAA00)
                .setTooltip(Text.of("Color for admin coordinate pings."))
                .setSaveConsumer(PingConfig::setCoordPingColor)
                .build());

        builder.setSavingRunnable(PingConfig::save);

        return builder.build();
    }
}
