/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.tabs.builtin;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.screens.ClickGuiScreen;
import meteordevelopment.meteorclient.gui.screens.ModulesScreen;
import meteordevelopment.meteorclient.gui.tabs.Tab;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.systems.modules.Categories;
import net.minecraft.client.gui.screens.Screen;

public class BotsTab extends Tab {
    public BotsTab() {
        super("Bots");
    }

    @Override
    public TabScreen createScreen(GuiTheme theme) {
        if (theme instanceof MeteorGuiTheme) return new ClickGuiScreen(theme, this, Categories.Bots);
        return new ModulesScreen(theme);
    }

    @Override
    public boolean isScreen(Screen screen) {
        return screen instanceof ClickGuiScreen;
    }
}
