package com.arcana;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Solo cliente. El servidor valida cada elección mediante el comando. */
public class GrimoireScreen extends Screen {
    private final boolean demon;

    private GrimoireScreen(boolean demon) {
        super(Component.literal(demon ? "Grimorio del Demonio" : "Grimorio"));
        this.demon = demon;
    }

    public static void open(boolean demon) {
        Minecraft.getInstance().setScreen(new GrimoireScreen(demon));
    }

    @Override
    protected void init() {
        int x = width / 2 - 110;
        int y = 50;
        if (demon) {
            for (int i = 0; i < DemonSpells.NAMES.length; i++) {
                int spell = i;
                addButton(DemonSpells.NAMES[i] + " (nivel " + DemonSpells.LEVELS[i] + ")", x, y,
                        "arcana seleccionar " + spell);
                y += 24;
            }
        }
        addButton("Ver mi progreso", x, y + 6, "arcana info");
    }

    private void addButton(String label, int x, int y, String command) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            minecraft.player.connection.sendCommand(command);
            onClose();
        }).bounds(x, y, 220, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 20, 0xE05050);
        graphics.drawCenteredString(font, "Elige un hechizo. Lánzalo con Shift + clic derecho.",
                width / 2, 34, 0xCCCCCC);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
