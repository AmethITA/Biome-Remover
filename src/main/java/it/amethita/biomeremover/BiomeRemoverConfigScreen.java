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
            this.height / 2 - 12,
            200,
            20,
            Component.literal("Intervallo in secondi")
        );
        this.intervalField.setValue(Integer.toString(BiomeRemoverConfig.intervalSeconds));
        this.intervalField.setMaxLength(4);
        this.intervalField.setFilter(value -> value.isEmpty() || value.chars().allMatch(Character::isDigit));
        this.addRenderableWidget(this.intervalField);

        this.addRenderableWidget(Button.builder(Component.literal("Salva"), button -> {
            int value;
            try {
                value = Integer.parseInt(this.intervalField.getValue());
            } catch (NumberFormatException exception) {
                value = BiomeRemoverConfig.intervalSeconds;
            }
            BiomeRemoverConfig.setIntervalSeconds(value);
            this.minecraft.setScreen(this.parent);
        }).bounds(centerX - 100, this.height / 2 + 18, 200, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Annulla"), button ->
            this.minecraft.setScreen(this.parent)
        ).bounds(centerX - 100, this.height / 2 + 44, 200, 20).build());
    }
}
