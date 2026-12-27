package net.hydra.jojomod.client.gui;

import com.google.common.collect.Lists;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Dialogue window for Gyro Zeppeli. The player picks one of three replies;
 * Gyro answers and the choice is remembered for the session.
 */
public class GyroDialogueScreen extends Screen {

    /** -1 = nothing picked yet this session, otherwise the index of the reply chosen. */
    public static int lastChoice = -1;

    private static final String[] REPLY_KEYS = {"reply_1", "reply_2", "reply_3"};
    private static final String[] ANSWER_KEYS = {"answer_1", "answer_2", "answer_3"};

    private final List<Component> answerLines = Lists.newArrayList();

    public GyroDialogueScreen() {
        super(GameNarrator.NO_TITLE);
        if (lastChoice >= 0) {
            answerLines.add(Component.translatable("gui.roundabout.gyro_dialogue." + ANSWER_KEYS[lastChoice]));
        }
    }

    @Override
    protected void init() {
        super.init();
        int buttonWidth = 220;
        int startY = height / 2 + 10;
        for (int i = 0; i < REPLY_KEYS.length; i++) {
            final int choice = i;
            addRenderableWidget(Button.builder(
                            Component.translatable("gui.roundabout.gyro_dialogue." + REPLY_KEYS[i]),
                            button -> pick(choice))
                    .bounds(width / 2 - buttonWidth / 2, startY + i * 24, buttonWidth, 20)
                    .build());
        }
        addRenderableWidget(Button.builder(
                        Component.translatable("gui.roundabout.gyro_dialogue.close"),
                        button -> onClose())
                .bounds(width / 2 - buttonWidth / 2, startY + 3 * 24 + 6, buttonWidth, 20)
                .build());
    }

    private void pick(int choice) {
        lastChoice = choice;
        answerLines.clear();
        answerLines.add(Component.translatable("gui.roundabout.gyro_dialogue." + ANSWER_KEYS[choice]));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        this.renderBackground(graphics);
        graphics.drawCenteredString(font,
                Component.translatable("gui.roundabout.gyro_dialogue.title"), width / 2, height / 2 - 60, 0xFFD78A);
        graphics.drawCenteredString(font,
                Component.translatable("gui.roundabout.gyro_dialogue.greeting"), width / 2, height / 2 - 40, 0xFFFFFF);
        int y = height / 2 - 22;
        for (Component line : answerLines) {
            graphics.drawCenteredString(font, line, width / 2, y, 0xA8E6FF);
            y += 12;
        }
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
