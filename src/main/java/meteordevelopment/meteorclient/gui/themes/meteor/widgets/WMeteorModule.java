/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.meteor.widgets;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorWidget;
import meteordevelopment.meteorclient.gui.utils.AlignmentX;
import meteordevelopment.meteorclient.gui.widgets.pressable.WPressable;
import meteordevelopment.meteorclient.systems.modules.Module;

import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;
import static meteordevelopment.meteorclient.MeteorClient.mc;

public class WMeteorModule extends WPressable implements MeteorWidget {
    private final Module module;
    private final String title;

    private double titleWidth;

    private double animationProgress1;

    private double animationProgress2;

    public WMeteorModule(Module module, String title) {
        this.module = module;
        this.title = title;
        this.tooltip = module.description;

        if (module.isActive()) {
            animationProgress1 = 1;
            animationProgress2 = 1;
        } else {
            animationProgress1 = 0;
            animationProgress2 = 0;
        }
    }

    @Override
    public double pad() {
        return theme.scale(4);
    }

    @Override
    protected void onCalculateSize() {
        double pad = pad();

        if (titleWidth == 0) titleWidth = theme.textWidth(title);

        width = Math.max(theme.scale(168), pad + titleWidth + pad + theme.scale(30));
        height = pad + theme.textHeight() + pad + theme.scale(2);
    }

    @Override
    protected void onPressed(int button) {
        if (button == MOUSE_BUTTON_LEFT) module.toggle();
        else if (button == MOUSE_BUTTON_RIGHT) mc.gui.setScreen(theme.moduleScreen(module));
    }

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        MeteorGuiTheme theme = theme();
        double pad = pad();

        animationProgress1 += delta * 4 * ((module.isActive() || mouseOver) ? 1 : -1);
        animationProgress1 = Math.clamp(animationProgress1, 0, 1);

        animationProgress2 += delta * 6 * (module.isActive() ? 1 : -1);
        animationProgress2 = Math.clamp(animationProgress2, 0, 1);

        renderer.roundedQuad(x + theme.scale(2), y + theme.scale(1), width - theme.scale(4), height - theme.scale(2), theme.scale(6), theme.backgroundColor.get(pressed, mouseOver));
        if (animationProgress1 > 0) {
            renderer.roundedQuad(x + theme.scale(2), y + theme.scale(1), (width - theme.scale(4)) * animationProgress1, height - theme.scale(2), theme.scale(6), theme.moduleBackground.get());
        }
        if (animationProgress2 > 0) {
            renderer.roundedQuad(x + theme.scale(2), y + height * (1 - animationProgress2), theme.scale(3), height * animationProgress2, theme.scale(2), theme.accentColor.get());
        }

        double toggleW = theme.scale(22);
        double toggleH = theme.scale(12);
        double toggleX = x + width - pad - toggleW;
        double toggleY = y + height / 2 - toggleH / 2;
        renderer.roundedQuad(toggleX, toggleY, toggleW, toggleH, toggleH / 2, module.isActive() ? theme.accentColor.get() : theme.backgroundColor.get(false, true));
        double knob = toggleH - theme.scale(2);
        double knobX = module.isActive() ? toggleX + toggleW - knob - theme.scale(1) : toggleX + theme.scale(1);
        renderer.roundedQuad(knobX, toggleY + theme.scale(1), knob, knob, knob / 2, theme.textColor.get());

        double textArea = width - pad - toggleW - pad * 2;
        double textX = this.x + pad;
        if (theme.moduleAlignment.get() == AlignmentX.Center) {
            textX = this.x + pad + Math.max(0, (textArea - titleWidth) / 2.0);
        } else if (theme.moduleAlignment.get() == AlignmentX.Right) {
            textX = this.x + pad + Math.max(0, textArea - titleWidth);
        }
        renderer.text(title, textX, y + pad, module.isActive() ? theme.accentColor.get() : theme.textColor.get(), false);
    }
}
