package net.alexjones.locationping.client;

import net.alexjones.locationping.PingConfig;
import net.alexjones.locationping.PingManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class CustomPingScreen extends Screen {

    private TextFieldWidget xField;
    private TextFieldWidget yField;
    private TextFieldWidget zField;
    private TextFieldWidget labelField;
    private TextFieldWidget durationField;

    public CustomPingScreen() {
        super(Text.of("Send Custom Ping"));
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        // Label
        labelField = new TextFieldWidget(textRenderer, centerX - 100, centerY - 100, 200, 20, Text.of("Label"));
        labelField.setMaxLength(32);
        labelField.setText("Ping");
        addDrawableChild(labelField);

        // X, Y, Z
        xField = new TextFieldWidget(textRenderer, centerX - 100, centerY - 70, 60, 20, Text.of("X"));
        yField = new TextFieldWidget(textRenderer, centerX - 30, centerY - 70, 60, 20, Text.of("Y"));
        zField = new TextFieldWidget(textRenderer, centerX + 40, centerY - 70, 60, 20, Text.of("Z"));

        if (client != null && client.player != null) {
            xField.setText(String.valueOf((int) client.player.getX()));
            yField.setText(String.valueOf((int) client.player.getY()));
            zField.setText(String.valueOf((int) client.player.getZ()));
        }

        addDrawableChild(xField);
        addDrawableChild(yField);
        addDrawableChild(zField);

        // Duration
        durationField = new TextFieldWidget(textRenderer, centerX - 100, centerY - 40, 200, 20, Text.of("Duration"));
        durationField.setText(PingConfig.getStandardPingDurationMinutes() + "");
        addDrawableChild(durationField);

        // Send Button
        addDrawableChild(ButtonWidget.builder(Text.of("Send Ping"), button -> {
            try {
                double x = Double.parseDouble(xField.getText());
                double y = Double.parseDouble(yField.getText());
                double z = Double.parseDouble(zField.getText());
                String lbl = labelField.getText();
                String durStr = durationField.getText().replace("m", "").trim();
                
                String dim = this.client.player.getWorld().getRegistryKey().getValue().toString();

                PingManager.INSTANCE.sendPing(x, y, z, lbl, dim, durStr, "COORD");
                this.close();
            } catch (NumberFormatException e) {
                // Ignore invalid input
            }
        }).dimensions(centerX - 100, centerY, 200, 20).build());

        // Cancel Button
        addDrawableChild(ButtonWidget.builder(Text.of("Cancel"), button -> {
            this.close();
        }).dimensions(centerX - 100, centerY + 25, 200, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 20, 0xFFFFFF);
    }
}
