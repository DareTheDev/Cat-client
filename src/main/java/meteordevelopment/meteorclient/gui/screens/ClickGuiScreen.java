/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.screens;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.tabs.Tabs;
import meteordevelopment.meteorclient.gui.tabs.builtin.ConfigTab;
import meteordevelopment.meteorclient.gui.tabs.builtin.GuiTab;
import meteordevelopment.meteorclient.gui.tabs.builtin.HudTab;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.utils.Cell;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WContainer;
import meteordevelopment.meteorclient.gui.widgets.containers.WView;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WPressable;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.render.color.Color;
import java.util.ArrayList;
import java.util.List;

import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;
import static meteordevelopment.meteorclient.MeteorClient.mc;
import static meteordevelopment.meteorclient.utils.Utils.getWindowHeight;
import static meteordevelopment.meteorclient.utils.Utils.getWindowWidth;

public class ClickGuiScreen extends TabScreen {
    private final Category startCategory;

    public ClickGuiScreen(GuiTheme theme) {
        this(theme, null);
    }

    public ClickGuiScreen(GuiTheme theme, Category startCategory) {
        super(theme, Tabs.get().getFirst());
        this.startCategory = startCategory;
    }

    @Override
    public void initWidgets() {
        add(new WClickRoot(startCategory));
    }

    private MeteorGuiTheme catTheme() {
        return (MeteorGuiTheme) theme;
    }

    private class WClickRoot extends WContainer {
        private final List<Category> categories = new ArrayList<>();
        private Category selected;
        private String filter = "";
        private WView moduleView;
        private WTextBox searchBox;
        private double panelX, panelY, panelW, panelH, sidebarW;

        public WClickRoot(Category startCategory) {
            this.selected = startCategory;
        }

        @Override
        public void init() {
            categories.clear();
            for (Category category : Modules.loopCategories()) {
                if (!Modules.get().getGroup(category).isEmpty()) categories.add(category);
            }
            if (selected == null && !categories.isEmpty()) selected = categories.getFirst();

            searchBox = theme.textBox("", "Search modules...");
            searchBox.action = () -> {
                filter = searchBox.get().trim().toLowerCase();
                rebuildModules();
            };
            add(searchBox);

            moduleView = theme.view();
            moduleView.hasScrollBar = true;
            moduleView.scrollOnlyWhenMouseOver = true;
            add(moduleView);
            rebuildModules();
        }

        private void rebuildModules() {
            moduleView.clear();
            List<Module> modules = new ArrayList<>();

            if (!filter.isEmpty()) {
                for (Module module : Modules.get().getAll()) {
                    if (Config.get().hiddenModules.get().contains(module)) continue;
                    if (module.title.toLowerCase().contains(filter) || module.name.contains(filter)) modules.add(module);
                }
            } else if (selected != null) {
                for (Module module : Modules.get().getGroup(selected)) {
                    if (!Config.get().hiddenModules.get().contains(module)) modules.add(module);
                }
            }

            modules.sort((a, b) -> String.CASE_INSENSITIVE_ORDER.compare(a.title, b.title));
            for (Module module : modules) {
                moduleView.add(new WModuleCard(module)).expandX();
            }
        }

        @Override
        protected void onCalculateSize() {
            width = getWindowWidth();
            height = getWindowHeight();
        }

        @Override
        protected void onCalculateWidgetPositions() {
            panelW = Math.min(theme.scale(920), width - theme.scale(40));
            panelH = Math.min(theme.scale(540), height - theme.scale(70));
            panelX = width / 2.0 - panelW / 2.0;
            panelY = height / 2.0 - panelH / 2.0 + theme.scale(8);
            sidebarW = theme.scale(188);

            double pad = theme.scale(12);
            searchBox.x = panelX + sidebarW + pad;
            searchBox.y = panelY + pad;
            searchBox.width = panelW - sidebarW - pad * 2;
            searchBox.height = theme.scale(22);
            searchBox.calculateWidgetPositions();

            moduleView.x = panelX + sidebarW + pad;
            moduleView.y = panelY + pad + searchBox.height + theme.scale(10);
            moduleView.width = panelW - sidebarW - pad * 2;
            moduleView.height = panelH - pad * 2 - searchBox.height - theme.scale(10);
            moduleView.calculateWidgetPositions();

            for (Cell<?> cell : cells) {
                cell.x = cell.widget().x;
                cell.y = cell.widget().y;
                cell.width = cell.widget().width;
                cell.height = cell.widget().height;
            }
        }

        @Override
        public boolean onMouseClicked(net.minecraft.client.input.MouseButtonEvent click, boolean doubled) {
            if (click.button() == MOUSE_BUTTON_LEFT) {
                double mx = click.x();
                double my = click.y();
                double itemH = theme.scale(26);
                double y = panelY + theme.scale(78);

                for (Category category : categories) {
                    if (mx >= panelX + theme.scale(10) && mx <= panelX + sidebarW - theme.scale(10)
                        && my >= y && my <= y + itemH) {
                        selected = category;
                        filter = "";
                        searchBox.set("");
                        rebuildModules();
                        invalidate();
                        return true;
                    }
                    y += itemH + theme.scale(4);
                }

                double generalY = panelY + panelH - theme.scale(92);
                if (hit(mx, my, panelX + theme.scale(10), generalY, sidebarW - theme.scale(20), itemH)) {
                    Tabs.get(ConfigTab.class).openScreen(theme);
                    return true;
                }
                if (hit(mx, my, panelX + theme.scale(10), generalY + itemH + theme.scale(4), sidebarW - theme.scale(20), itemH)) {
                    Tabs.get(GuiTab.class).openScreen(theme);
                    return true;
                }
                if (hit(mx, my, panelX + theme.scale(10), generalY + (itemH + theme.scale(4)) * 2, sidebarW - theme.scale(20), itemH)) {
                    Tabs.get(HudTab.class).openScreen(theme);
                    return true;
                }
            }

            return super.onMouseClicked(click, doubled);
        }

        private boolean hit(double mx, double my, double x, double y, double w, double h) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            MeteorGuiTheme theme = catTheme();
            Color overlay = new Color(0, 0, 0, 120);
            renderer.quad(0, 0, width, height, overlay);

            renderer.roundedQuad(panelX, panelY, panelW, panelH, theme.scale(14), new Color(12, 12, 14, 235));
            renderer.roundedQuad(panelX, panelY, sidebarW, panelH, theme.scale(14), new Color(18, 18, 22, 245));
            renderer.quad(panelX + sidebarW - theme.scale(14), panelY, theme.scale(14), panelH, new Color(18, 18, 22, 245));

            renderer.text("CatClient", panelX + theme.scale(16), panelY + theme.scale(16), theme.accentColor.get(), true);
            renderer.text(MeteorClient.VERSION.toString(), panelX + theme.scale(16), panelY + theme.scale(38), theme.textSecondaryColor.get(), false);
            renderer.text("MODULES", panelX + theme.scale(16), panelY + theme.scale(60), theme.textSecondaryColor.get(), false);

            double itemH = theme.scale(26);
            double y = panelY + theme.scale(78);
            for (Category category : categories) {
                boolean active = category == selected && filter.isEmpty();
                boolean hovered = mouseX >= panelX + theme.scale(10) && mouseX <= panelX + sidebarW - theme.scale(10)
                    && mouseY >= y && mouseY <= y + itemH;
                if (active || hovered) {
                    renderer.roundedQuad(panelX + theme.scale(10), y, sidebarW - theme.scale(20), itemH, theme.scale(8),
                        active ? theme.accentColor.get() : theme.backgroundColor.get(false, true));
                }
                Color text = active ? new Color(20, 16, 12) : theme.textColor.get();
                renderer.text(category.name, panelX + theme.scale(20), y + theme.scale(6), text, false);
                y += itemH + theme.scale(4);
            }

            renderer.text("GENERAL", panelX + theme.scale(16), panelY + panelH - theme.scale(112), theme.textSecondaryColor.get(), false);
            drawGeneral(renderer, mouseX, mouseY, panelY + panelH - theme.scale(92), "Configs");
            drawGeneral(renderer, mouseX, mouseY, panelY + panelH - theme.scale(62), "GUI");
            drawGeneral(renderer, mouseX, mouseY, panelY + panelH - theme.scale(32), "HUD");

            String header = !filter.isEmpty() ? "Search" : (selected != null ? selected.name : "Modules");
            renderer.text(header, panelX + sidebarW + theme.scale(12), panelY + panelH - theme.scale(18), theme.textSecondaryColor.get(), false);
        }

        private void drawGeneral(GuiRenderer renderer, double mouseX, double mouseY, double y, String label) {
            MeteorGuiTheme theme = catTheme();
            double itemH = theme.scale(26);
            boolean hovered = mouseX >= panelX + theme.scale(10) && mouseX <= panelX + sidebarW - theme.scale(10)
                && mouseY >= y && mouseY <= y + itemH;
            if (hovered) renderer.roundedQuad(panelX + theme.scale(10), y, sidebarW - theme.scale(20), itemH, theme.scale(8), theme.backgroundColor.get(false, true));
            renderer.text(label, panelX + theme.scale(20), y + theme.scale(6), theme.textColor.get(), false);
        }
    }

    private class WModuleCard extends WPressable {
        private final Module module;
        private double anim;

        public WModuleCard(Module module) {
            this.module = module;
            this.tooltip = module.description;
            this.anim = module.isActive() ? 1 : 0;
        }

        @Override
        protected void onCalculateSize() {
            width = theme.scale(320);
            height = theme.scale(42);
        }

        @Override
        protected void onPressed(int button) {
            if (button == MOUSE_BUTTON_LEFT) module.toggle();
            else if (button == MOUSE_BUTTON_RIGHT) mc.gui.setScreen(theme.moduleScreen(module));
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            MeteorGuiTheme theme = catTheme();
            anim = Math.clamp(anim + delta * 8 * (module.isActive() ? 1 : -1), 0, 1);

            Color bg = mouseOver ? theme.backgroundColor.get(false, true) : new Color(22, 22, 26, 230);
            renderer.roundedQuad(this, theme.scale(10), bg);
            if (anim > 0) {
                Color accent = theme.accentColor.get().copy();
                accent.a = (int) (40 + 50 * anim);
                renderer.roundedQuad(this, theme.scale(10), accent);
            }

            renderer.text(module.title, x + theme.scale(12), y + theme.scale(8), theme.textColor.get(), false);
            String bind = module.keybind.isSet() ? module.keybind.toString() : "None";
            renderer.text("Keybind: " + bind, x + theme.scale(12), y + theme.scale(24), theme.textSecondaryColor.get(), false);

            double toggleW = theme.scale(28);
            double toggleH = theme.scale(14);
            double toggleX = x + width - theme.scale(12) - toggleW;
            double toggleY = y + height / 2 - toggleH / 2;
            renderer.roundedQuad(toggleX, toggleY, toggleW, toggleH, toggleH / 2, module.isActive() ? theme.accentColor.get() : new Color(50, 50, 56));
            double knob = toggleH - theme.scale(3);
            double knobX = module.isActive() ? toggleX + toggleW - knob - theme.scale(1.5) : toggleX + theme.scale(1.5);
            renderer.roundedQuad(knobX, toggleY + theme.scale(1.5), knob, knob, knob / 2, theme.textColor.get());
        }
    }
}
