/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.screens;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.tabs.Tab;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.tabs.Tabs;
import meteordevelopment.meteorclient.gui.tabs.builtin.ConfigTab;
import meteordevelopment.meteorclient.gui.tabs.builtin.GuiTab;
import meteordevelopment.meteorclient.gui.tabs.builtin.HudTab;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.utils.Cell;
import meteordevelopment.meteorclient.gui.widgets.containers.WContainer;
import meteordevelopment.meteorclient.gui.widgets.containers.WView;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WPressable;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;
import static meteordevelopment.meteorclient.MeteorClient.mc;
import static meteordevelopment.meteorclient.utils.Utils.getWindowHeight;
import static meteordevelopment.meteorclient.utils.Utils.getWindowWidth;

public class ClickGuiScreen extends TabScreen {
    private final Category startCategory;
    private WClickRoot rootWidget;

    public ClickGuiScreen(GuiTheme theme) {
        this(theme, Tabs.get().getFirst(), null);
    }

    public ClickGuiScreen(GuiTheme theme, Category startCategory) {
        this(theme, Tabs.get().getFirst(), startCategory);
    }

    public ClickGuiScreen(GuiTheme theme, Tab tab, Category startCategory) {
        super(theme, tab);
        this.startCategory = startCategory;
    }

    @Override
    public void initWidgets() {
        rootWidget = new WClickRoot(startCategory);
        add(rootWidget);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        boolean handled = super.keyPressed(input);
        if (rootWidget != null) rootWidget.refreshSearch();
        return handled;
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        boolean handled = super.charTyped(input);
        if (rootWidget != null) rootWidget.refreshSearch();
        return handled;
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
        private WModuleGrid grid;
        private double panelX, panelY, panelW, panelH, sidebarW;
        private double openAnim;
        private double categoryScroll;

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
            searchBox.action = this::refreshSearch;
            searchBox.actionOnUnfocused = this::refreshSearch;
            add(searchBox);

            moduleView = theme.view();
            moduleView.hasScrollBar = true;
            moduleView.scrollOnlyWhenMouseOver = true;
            add(moduleView);
            rebuildModules();
        }

        private void refreshSearch() {
            String next = searchBox.get().trim().toLowerCase();
            if (!next.equals(filter)) {
                filter = next;
                rebuildModules();
                invalidate();
            }
        }

        private void rebuildModules() {
            moduleView.clear();
            grid = new WModuleGrid();
            grid.theme = theme;
            List<Module> modules = new ArrayList<>();

            if (!filter.isEmpty()) {
                for (Module module : Modules.get().getAll()) {
                    if (Config.get().hiddenModules.get().contains(module)) continue;
                    if (module.title.toLowerCase().contains(filter) || module.name.contains(filter)
                        || module.description.toLowerCase().contains(filter)) {
                        modules.add(module);
                    }
                }
            } else if (selected != null) {
                for (Module module : Modules.get().getGroup(selected)) {
                    if (!Config.get().hiddenModules.get().contains(module)) modules.add(module);
                }
            }

            modules.sort((a, b) -> String.CASE_INSENSITIVE_ORDER.compare(a.title, b.title));
            for (Module module : modules) grid.add(new WModuleCard(module)).expandX();
            moduleView.add(grid).expandX();
        }

        @Override
        public void calculateSize() {
            width = getWindowWidth();
            height = getWindowHeight();
            layoutPanel();
            if (moduleView != null) moduleView.maxHeight = moduleViewportHeight();
            super.calculateSize();
        }

        @Override
        protected void onCalculateSize() {
            width = getWindowWidth();
            height = getWindowHeight();
        }

        private void layoutPanel() {
            panelW = Math.min(theme.scale(980), width - theme.scale(48));
            panelH = Math.min(theme.scale(580), height - theme.scale(78));
            panelX = width / 2.0 - panelW / 2.0;
            panelY = height / 2.0 - panelH / 2.0 + theme.scale(10);
            sidebarW = theme.scale(196);
        }

        private double moduleViewportHeight() {
            double pad = theme.scale(14);
            return panelH - pad * 2 - theme.scale(26) - theme.scale(12);
        }

        private double categoryListTop() {
            return panelY + theme.scale(86);
        }

        private double categoryListBottom() {
            return panelY + panelH - theme.scale(128);
        }

        @Override
        protected void onCalculateWidgetPositions() {
            layoutPanel();

            double pad = theme.scale(14);
            searchBox.x = panelX + sidebarW + pad;
            searchBox.y = panelY + pad;
            searchBox.width = panelW - sidebarW - pad * 2;
            searchBox.height = theme.scale(26);

            moduleView.x = panelX + sidebarW + pad;
            moduleView.y = panelY + pad + searchBox.height + theme.scale(12);
            moduleView.width = panelW - sidebarW - pad * 2;
            moduleView.height = moduleViewportHeight();
            moduleView.maxHeight = moduleView.height;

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
                double itemH = theme.scale(28);
                double y = categoryListTop() - categoryScroll;
                double listBottom = categoryListBottom();

                for (Category category : categories) {
                    if (y >= categoryListTop() && y + itemH <= listBottom
                        && mx >= panelX + theme.scale(10) && mx <= panelX + sidebarW - theme.scale(10)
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

                double generalY = panelY + panelH - theme.scale(100);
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

        @Override
        public boolean onMouseScrolled(double amount) {
            double mx = mc.mouseHandler.getScaledXPos(mc.getWindow());
            double my = mc.mouseHandler.getScaledYPos(mc.getWindow());
            if (mx >= panelX && mx <= panelX + sidebarW && my >= categoryListTop() && my <= categoryListBottom()) {
                double content = categories.size() * (theme.scale(28) + theme.scale(4));
                double max = Math.max(0, content - (categoryListBottom() - categoryListTop()));
                categoryScroll = Math.clamp(categoryScroll - amount * theme.scale(18), 0, max);
                return true;
            }
            return super.onMouseScrolled(amount);
        }

        private boolean hit(double mx, double my, double x, double y, double w, double h) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            MeteorGuiTheme theme = catTheme();
            openAnim = Math.clamp(openAnim + delta * 8, 0, 1);

            renderer.quad(0, 0, width, height, new Color(0, 0, 0, (int) (150 * openAnim)));

            double shadow = theme.scale(10);
            renderer.roundedQuad(panelX + shadow / 2, panelY + shadow / 2, panelW, panelH, theme.scale(16), new Color(0, 0, 0, 90));
            renderer.roundedQuad(panelX, panelY, panelW, panelH, theme.scale(16), new Color(14, 14, 16, 242));
            renderer.roundedQuad(panelX, panelY, sidebarW, panelH, theme.scale(16), new Color(18, 18, 22, 250));
            renderer.quad(panelX + sidebarW - theme.scale(16), panelY, theme.scale(16), panelH, new Color(18, 18, 22, 250));

            renderer.text("CatClient", panelX + theme.scale(16), panelY + theme.scale(16), theme.accentColor.get(), true);
            renderer.text("v" + MeteorClient.VERSION, panelX + theme.scale(16), panelY + theme.scale(40), theme.textSecondaryColor.get(), false);
            renderer.text("MODULES", panelX + theme.scale(16), panelY + theme.scale(66), theme.textSecondaryColor.get(), false);

            double itemH = theme.scale(28);
            double y = categoryListTop() - categoryScroll;
            double listBottom = categoryListBottom();
            for (Category category : categories) {
                if (y >= categoryListTop() && y + itemH <= listBottom) {
                    boolean active = category == selected && filter.isEmpty();
                    boolean hovered = mouseX >= panelX + theme.scale(10) && mouseX <= panelX + sidebarW - theme.scale(10)
                        && mouseY >= y && mouseY <= y + itemH;
                    if (active || hovered) {
                        renderer.roundedQuad(panelX + theme.scale(10), y, sidebarW - theme.scale(20), itemH, theme.scale(8),
                            active ? theme.accentColor.get() : new Color(32, 32, 38, 230));
                    }

                    ItemStack icon = category.icon.get();
                    if (!icon.isEmpty()) {
                        renderer.item(icon, (int) (panelX + theme.scale(14)), (int) (y + theme.scale(5)), 1.0f, false);
                    }

                    Color text = active ? new Color(20, 16, 12) : theme.textColor.get();
                    renderer.text(category.name, panelX + theme.scale(36), y + theme.scale(7), text, false);
                }
                y += itemH + theme.scale(4);
            }

            renderer.text("GENERAL", panelX + theme.scale(16), panelY + panelH - theme.scale(120), theme.textSecondaryColor.get(), false);
            drawGeneral(renderer, mouseX, mouseY, panelY + panelH - theme.scale(100), "Configs");
            drawGeneral(renderer, mouseX, mouseY, panelY + panelH - theme.scale(68), "GUI");
            drawGeneral(renderer, mouseX, mouseY, panelY + panelH - theme.scale(36), "HUD");
        }

        private void drawGeneral(GuiRenderer renderer, double mouseX, double mouseY, double y, String label) {
            MeteorGuiTheme theme = catTheme();
            double itemH = theme.scale(28);
            boolean hovered = mouseX >= panelX + theme.scale(10) && mouseX <= panelX + sidebarW - theme.scale(10)
                && mouseY >= y && mouseY <= y + itemH;
            if (hovered) renderer.roundedQuad(panelX + theme.scale(10), y, sidebarW - theme.scale(20), itemH, theme.scale(8), new Color(32, 32, 38, 230));
            renderer.text(label, panelX + theme.scale(20), y + theme.scale(7), theme.textColor.get(), false);
        }
    }

    private class WModuleGrid extends WContainer {
        @Override
        protected void onCalculateSize() {
            double gap = theme.scale(8);
            double colW = Math.max(theme.scale(240), (width > 0 ? width : theme.scale(700)) / 2.0 - gap);
            double rowH = theme.scale(58);
            int rows = (cells.size() + 1) / 2;
            width = colW * 2 + gap;
            height = Math.max(rowH, rows * (rowH + gap));
        }

        @Override
        protected void onCalculateWidgetPositions() {
            double gap = theme.scale(8);
            double colW = (width - gap) / 2.0;
            double rowH = theme.scale(58);

            for (int i = 0; i < cells.size(); i++) {
                Cell<?> cell = cells.get(i);
                int col = i % 2;
                int row = i / 2;
                cell.x = x + col * (colW + gap);
                cell.y = y + row * (rowH + gap);
                cell.width = colW;
                cell.height = rowH;
                cell.alignWidget();
            }
        }
    }

    private class WModuleCard extends WPressable {
        private final Module module;
        private double hoverAnim;
        private double enabledAnim;

        public WModuleCard(Module module) {
            this.module = module;
            this.tooltip = module.description;
            this.enabledAnim = module.isActive() ? 1 : 0;
        }

        @Override
        protected void onCalculateSize() {
            GuiTheme t = theme != null ? theme : ClickGuiScreen.this.theme;
            width = t.scale(280);
            height = t.scale(58);
        }

        @Override
        protected void onPressed(int button) {
            if (button == MOUSE_BUTTON_LEFT) module.toggle();
            else if (button == MOUSE_BUTTON_RIGHT) mc.gui.setScreen(theme.moduleScreen(module));
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            MeteorGuiTheme theme = catTheme();
            hoverAnim = Math.clamp(hoverAnim + delta * 10 * (mouseOver ? 1 : -1), 0, 1);
            enabledAnim = Math.clamp(enabledAnim + delta * 10 * (module.isActive() ? 1 : -1), 0, 1);

            Color bg = new Color(22, 22, 26, 235);
            if (hoverAnim > 0) bg = new Color(30, 30, 36, 245);
            renderer.roundedQuad(this, theme.scale(12), bg);

            if (enabledAnim > 0) {
                Color accent = theme.accentColor.get().copy();
                accent.a = (int) (36 + 40 * enabledAnim);
                renderer.roundedQuad(this, theme.scale(12), accent);
                renderer.roundedQuad(x, y + theme.scale(10), theme.scale(3), height - theme.scale(20), theme.scale(2), theme.accentColor.get());
            }

            double textMax = width - theme.scale(56);
            renderer.text(clip(module.title, textMax), x + theme.scale(14), y + theme.scale(10), module.isActive() ? theme.accentColor.get() : theme.textColor.get(), false);

            renderer.text(clip(module.description, textMax), x + theme.scale(14), y + theme.scale(28), theme.textSecondaryColor.get(), false);

            String bind = module.keybind.isSet() ? module.keybind.toString() : "Unbound";
            renderer.text(bind, x + theme.scale(14), y + theme.scale(42), theme.textSecondaryColor.get(), false);

            double toggleW = theme.scale(30);
            double toggleH = theme.scale(16);
            double toggleX = x + width - theme.scale(12) - toggleW;
            double toggleY = y + height / 2 - toggleH / 2;
            Color track = module.isActive() ? theme.accentColor.get() : new Color(48, 48, 54);
            renderer.roundedQuad(toggleX, toggleY, toggleW, toggleH, toggleH / 2, track);
            double knob = toggleH - theme.scale(4);
            double knobX = toggleX + theme.scale(2) + (toggleW - knob - theme.scale(4)) * enabledAnim;
            renderer.roundedQuad(knobX, toggleY + theme.scale(2), knob, knob, knob / 2, theme.textColor.get());
        }

        private String clip(String text, double maxWidth) {
            if (theme.textWidth(text) <= maxWidth) return text;
            String clipped = text;
            while (clipped.length() > 1 && theme.textWidth(clipped + "...") > maxWidth) {
                clipped = clipped.substring(0, clipped.length() - 1);
            }
            return clipped + "...";
        }
    }
}
