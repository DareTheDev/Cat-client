/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.meteor.widgets.pressable;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorWidget;
import meteordevelopment.meteorclient.gui.widgets.pressable.WCheckbox;

public class WMeteorCheckbox extends WCheckbox implements MeteorWidget {
    private double animProgress;

    public WMeteorCheckbox(boolean checked) {
        super(checked);
        animProgress = checked ? 1 : 0;
    }

    @Override
    protected void onCalculateSize() {
        width = theme.scale(28);
        height = theme.scale(16);
    }

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        MeteorGuiTheme theme = theme();

        animProgress += (checked ? 1 : -1) * delta * 14;
        animProgress = Math.clamp(animProgress, 0, 1);

        double h = height;
        double w = Math.max(width, theme.scale(28));
        renderer.roundedQuad(x, y, w, h, h / 2, checked ? theme.checkboxColor.get() : theme.backgroundColor.get(pressed, mouseOver));
        double knob = h - theme.scale(4);
        double knobX = x + theme.scale(2) + (w - knob - theme.scale(4)) * animProgress;
        renderer.roundedQuad(knobX, y + theme.scale(2), knob, knob, knob / 2, theme.textColor.get());
    }
}
