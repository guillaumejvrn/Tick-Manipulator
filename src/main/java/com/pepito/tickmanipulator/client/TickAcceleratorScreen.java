package com.pepito.tickmanipulator.client;

import com.pepito.tickmanipulator.network.SetMultiplierPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public class TickAcceleratorScreen extends Screen {

    private final BlockPos blockPos;
    private final int initialMultiplier;
    private final int initialRadius;
    private EditBox multiplierInput;
    private EditBox radiusInput;

    public TickAcceleratorScreen(BlockPos blockPos, int initialMultiplier, int initialRadius) {
        super(Component.literal("Tick Accelerator"));
        this.blockPos = blockPos;
        this.initialMultiplier = initialMultiplier;
        this.initialRadius = initialRadius;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        // Champ 1 : Multiplicateur (jusqu'à 1 000 000)
        this.multiplierInput = new EditBox(this.font, centerX - 60, centerY - 35, 120, 20, Component.literal("Multiplicateur"));
        this.multiplierInput.setFilter(text -> text.matches("\\d*"));
        this.multiplierInput.setMaxLength(7);
        this.multiplierInput.setValue(String.valueOf(this.initialMultiplier));
        this.addRenderableWidget(this.multiplierInput);

        // Champ 2 : Rayon (1 à 16)
        this.radiusInput = new EditBox(this.font, centerX - 60, centerY + 5, 120, 20, Component.literal("Rayon"));
        this.radiusInput.setFilter(text -> text.matches("\\d*"));
        this.radiusInput.setMaxLength(2);
        this.radiusInput.setValue(String.valueOf(this.initialRadius));
        this.addRenderableWidget(this.radiusInput);

        // Bouton Valider
        this.addRenderableWidget(Button.builder(Component.literal("Valider"), button -> this.onConfirm())
                .bounds(centerX - 60, centerY + 35, 120, 20)
                .build());

        this.setInitialFocus(this.multiplierInput);
    }

    private void onConfirm() {
        int mult = parseOrDefault(this.multiplierInput.getValue(), 1);
        int rad = parseOrDefault(this.radiusInput.getValue(), 1);
        PacketDistributor.sendToServer(new SetMultiplierPayload(this.blockPos, mult, rad));
        this.onClose();
    }

    private int parseOrDefault(String text, int fallback) {
        if (text.isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        graphics.drawCenteredString(this.font, "Vitesse (1 - 1 000 000)", centerX, centerY - 48, 0xFFFFFF);
        graphics.drawCenteredString(this.font, "Rayon en blocs (1 - 16)", centerX, centerY - 8, 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
