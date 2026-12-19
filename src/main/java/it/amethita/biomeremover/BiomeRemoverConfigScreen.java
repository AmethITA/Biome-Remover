package it.amethita.biomeremover;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class BiomeRemoverConfigScreen extends Screen {
    private final Screen parent;
    private EditBox intervalField;

    public BiomeRemoverConfigScreen(Screen parent) {
        super(Component.literal("Biome Remover"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;

        this.intervalField = new EditBox(
            this.font,
            centerX - 100,
            this.height / 2 - 42,
            200,
            20,
            Component.literal("Intervallo in secondi")
        );
        this.intervalField.setValue(Integer.toString(BiomeRemoverConfig.intervalSeconds));
        this.intervalField.setMaxLength(4);
        this.addRenderableWidget(this.intervalField);

        Button positionButton = Button.builder(
            Component.literal("Posizione timer: " + BiomeRemoverConfig.hudPositionLabel()),
            button -> {
                BiomeRemoverConfig.setHudPosition(BiomeRemoverConfig.nextHudPosition());
                button.setMessage(Component.literal("Posizione timer: " + BiomeRemoverConfig.hudPositionLabel()));
            }
        ).bounds(centerX - 125, this.height / 2 - 12, 250, 20).build();
        this.addRenderableWidget(positionButton);

        this.addRenderableWidget(Button.builder(Component.literal("Salva"), button -> {
            int value;
            try {
                value = Integer.parseInt(this.intervalField.getValue());
            } catch (NumberFormatException exception) {
                value = BiomeRemoverConfig.intervalSeconds;
            }
            BiomeRemoverConfig.setIntervalSeconds(value);
            this.minecraft.setScreenAndShow(this.parent);
        }).bounds(centerX - 100, this.height / 2 + 18, 200, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Annulla"), button ->
            this.minecraft.setScreenAndShow(this.parent)
        ).bounds(centerX - 100, this.height / 2 + 44, 200, 20).build());
    }
}
