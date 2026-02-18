package net.alexjones.locationping.client;

import net.alexjones.locationping.Ping;
import net.alexjones.locationping.PingConfig;
import net.alexjones.locationping.PingManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextWidget;
import net.minecraft.text.Text;

import java.awt.Color;
import java.util.List;

public class PingManagerScreen extends Screen {

    private final Screen parent;
    private List<Ping> pings;
    private int page = 0;
    private final int PINGS_PER_PAGE = 5;

    public PingManagerScreen(Screen parent) {
        super(Text.of("Ping Manager"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.pings = PingManager.INSTANCE.getPings();
        int y = 40;
        int x = this.width / 2 - 100;

        // Title
        this.addDrawableChild(new TextWidget(x, 10, 200, 20, Text.of("Active Pings"), this.textRenderer));

        int startIndex = page * PINGS_PER_PAGE;
        int endIndex = Math.min(startIndex + PINGS_PER_PAGE, pings.size());

        for (int i = startIndex; i < endIndex; i++) {
            Ping ping = pings.get(i);
            String label = String.format("%s (%s)", ping.label, ping.author);
            
            // Ping Info Button (Non-clickable label basically)
            ButtonWidget infoBtn = ButtonWidget.builder(Text.of(label), button -> {})
                .dimensions(x, y, 140, 20)
                .build();
            infoBtn.active = false; // Just for display
            this.addDrawableChild(infoBtn);

            // Ignore Button
            boolean isIgnored = PingConfig.isPingIgnored(ping.id);
            ButtonWidget ignoreBtn = ButtonWidget.builder(Text.of(isIgnored ? "Ignored" : "Ignore"), button -> {
                if (isIgnored) {
                    PingConfig.removeIgnoredPing(ping.id);
                } else {
                    PingConfig.addIgnoredPing(ping.id);
                }
                // Config saves automatically in add/remove methods
                this.clearChildren();
                this.init(); // Refresh UI to update button text
            })
            // .dimensions(x + 145, y, 50, 20)
            .position(x + 145, y)
            .size(50, 20)
            .build();
            this.addDrawableChild(ignoreBtn);

            y += 25;
        }

        // Navigation
        if (pings.size() > PINGS_PER_PAGE) {
            ButtonWidget prevBtn = ButtonWidget.builder(Text.of("<"), button -> {
                if (page > 0) {
                    page--;
                    this.clearChildren();
                    this.init();
                }
            })
            .dimensions(x, y + 10, 20, 20)
            .build();
            
            ButtonWidget nextBtn = ButtonWidget.builder(Text.of(">"), button -> {
                if ((page + 1) * PINGS_PER_PAGE < pings.size()) {
                    page++;
                    this.clearChildren();
                    this.init();
                }
            })
            .dimensions(x + 180, y + 10, 20, 20)
            .build();

            if (page == 0) prevBtn.active = false;
            if ((page + 1) * PINGS_PER_PAGE >= pings.size()) nextBtn.active = false;

            this.addDrawableChild(prevBtn);
            this.addDrawableChild(nextBtn);
        }

        // Close Button
        this.addDrawableChild(ButtonWidget.builder(Text.of("Back"), button -> {
            this.client.setScreen(this.parent);
        })
        .dimensions(this.width / 2 - 50, this.height - 30, 100, 20)
        .build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);
        
        // Draw page info
        if (pings.size() > PINGS_PER_PAGE) {
             context.drawCenteredTextWithShadow(this.textRenderer, String.format("Page %d/%d", page + 1, (int)Math.ceil((double)pings.size() / PINGS_PER_PAGE)), this.width / 2, this.height - 50, 0xFFFFFF);
        }
    }
}