/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.tabs.builtin;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.screens.ClickGuiScreen;
import meteordevelopment.meteorclient.gui.tabs.Tab;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.systems.modules.Categories;
import net.minecraft.client.gui.screens.Screen;

public class BotsTab extends Tab {
    public BotsTab() {
        super("Bots");
    }

    @Override
    public TabScreen createScreen(GuiTheme theme) {
        if (theme instanceof meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme meteor
            && meteor.guiMode.get() == meteordevelopment.meteorclient.gui.themes.meteor.GuiMode.Dropdown) {
            return new meteordevelopment.meteorclient.gui.screens.DropdownGuiScreen(theme);
        }
        return new ClickGuiScreen(theme, this, Categories.Bots);
    }

    @Override
    public boolean isScreen(Screen screen) {
        return themeScreen(screen);
    }

    private static boolean themeScreen(Screen screen) {
        return screen instanceof ClickGuiScreen || screen instanceof meteordevelopment.meteorclient.gui.screens.DropdownGuiScreen;
    }
}
