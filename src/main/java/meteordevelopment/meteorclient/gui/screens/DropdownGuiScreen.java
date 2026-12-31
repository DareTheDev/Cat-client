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
import meteordevelopment.meteorclient.gui.tabs.builtin.ModulesTab;
import meteordevelopment.meteorclient.gui.widgets.containers.WContainer;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.input.Input;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.NonNull;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.mojang.blaze3d.platform.InputConstants.KEY_DOWN;
import static com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE;
import static com.mojang.blaze3d.platform.InputConstants.KEY_K;
import static com.mojang.blaze3d.platform.InputConstants.KEY_LEFT;
import static com.mojang.blaze3d.platform.InputConstants.KEY_RETURN;
import static com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT;
import static com.mojang.blaze3d.platform.InputConstants.KEY_UP;
import static com.mojang.blaze3d.platform.InputConstants.KEY_LCONTROL;
import static com.mojang.blaze3d.platform.InputConstants.KEY_RCONTROL;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;
import static meteordevelopment.meteorclient.MeteorClient.mc;
import static meteordevelopment.meteorclient.utils.Utils.getWindowHeight;
import static meteordevelopment.meteorclient.utils.Utils.getWindowWidth;

public class DropdownGuiScreen extends TabScreen {
    private final CatGui.Blur blur = new CatGui.Blur();
    private WDropRoot rootWidget;
    private Module previewBot;

    public DropdownGuiScreen(GuiTheme theme) {
        super(theme, Tabs.get(ModulesTab.class));
    }

    @Override
    public void initWidgets() {
        rootWidget = new WDropRoot();
        add(rootWidget);
    }

    @Override
    public void extractBackground(@NonNull GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        blur.beginFrame(graphics, theme);
    }

    @Override
    protected void onRenderBefore(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (previewBot == null || mc.player == null || rootWidget == null) return;
        try {
            var state = mc.getEntityRenderDispatcher().extractEntity(mc.player, delta);
            state.nameTag = null;
            float scale = (float) theme.scale(28);
            graphics.entity(state, scale, new Vector3f(0, 0.2f, 0), new Quaternionf().rotateZ((float) Math.PI), null,
                (int) rootWidget.previewX, (int) rootWidget.previewY, (int) (rootWidget.previewX + rootWidget.previewW), (int) (rootWidget.previewY + rootWidget.previewH));
        } catch (RuntimeException ignored) {
        }
    }

    @Override
    public void removed() {
        if (rootWidget != null) rootWidget.saveLayout();
        blur.invalidate();
        super.removed();
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        boolean ctrl = Input.isKeyPressed(KEY_LCONTROL) || Input.isKeyPressed(KEY_RCONTROL);
        if (ctrl && input.key() == KEY_K && rootWidget != null) {
            rootWidget.searchBox.setFocused(true);
            return true;
        }
        if (rootWidget != null && rootWidget.keyNav(input.key())) return true;
        if (input.key() == KEY_ESCAPE) {
            onClose();
            return true;
        }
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

    private class WDropRoot extends WContainer {
        private final List<Column> columns = new ArrayList<>();
        private WTextBox searchBox;
        private String filter = "";
        private Column dragging;
        private double dragOffX, dragOffY;
        private double openAnim;
        private String tooltip;
        private double tooltipLife;
        private int navColumn;
        private int navIndex;
        double previewX, previewY, previewW, previewH;

        @Override
        public void init() {
            searchBox = theme.textBox("", "Search modules...");
            searchBox.action = this::refreshSearch;
            searchBox.actionOnUnfocused = this::refreshSearch;
            add(searchBox);
            columns.clear();
            double x = theme.scale(168);
            for (Category category : Modules.loopCategories()) {
                if (Modules.get().getGroup(category).isEmpty()) continue;
                columns.add(new Column(category, x, theme.scale(96)));
                x += theme.scale(228);
            }
            loadLayout();
        }

        void refreshSearch() {
            String next = searchBox.get().trim().toLowerCase();
            if (!next.equals(filter)) filter = next;
        }

        boolean keyNav(int key) {
            if (columns.isEmpty()) return false;
            navColumn = Math.clamp(navColumn, 0, columns.size() - 1);
            Column column = columns.get(navColumn);
            List<Module> list = modules(column);
            if (key == KEY_RIGHT) navColumn = Math.min(columns.size() - 1, navColumn + 1);
            else if (key == KEY_LEFT) navColumn = Math.max(0, navColumn - 1);
            else if (key == KEY_DOWN) navIndex = list.isEmpty() ? 0 : Math.min(list.size() - 1, navIndex + 1);
            else if (key == KEY_UP) navIndex = Math.max(0, navIndex - 1);
            else if (key == KEY_RETURN && !list.isEmpty()) {
                navIndex = Math.clamp(navIndex, 0, list.size() - 1);
                list.get(navIndex).toggle();
            } else return false;
            return true;
        }

        @Override
        protected void onCalculateSize() {
            width = getWindowWidth();
            height = getWindowHeight();
        }

        @Override
        protected void onCalculateWidgetPositions() {
            double top = Math.max(theme.scale(18), mc.getWindow().getGuiScale() * 28.0);
            searchBox.width = theme.scale(280);
            searchBox.height = theme.scale(26);
            searchBox.x = width / 2.0 - searchBox.width / 2.0;
            searchBox.y = top;
        }

        @Override
        public boolean onMouseClicked(MouseButtonEvent click, boolean doubled) {
            if (click.button() != MOUSE_BUTTON_LEFT && click.button() != MOUSE_BUTTON_RIGHT) return super.onMouseClicked(click, doubled);
            double mx = click.x();
            double my = click.y();

            double leftX = theme.scale(12);
            double leftY = searchBox.y + searchBox.height + theme.scale(10);
            double rowH = CatGui.grid(theme, 26);
            for (int i = 0; i < columns.size(); i++) {
                Column column = columns.get(i);
                if (hit(mx, my, leftX, leftY + theme.scale(40) + i * (rowH + 4), theme.scale(140), rowH)) {
                    column.visible = !column.visible;
                    return true;
                }
            }

            for (Column column : columns) {
                if (!column.visible) continue;
                if (hit(mx, my, column.x, column.y, column.w, theme.scale(32))) {
                    if (mx > column.x + column.w - theme.scale(28)) column.collapsed = !column.collapsed;
                    else {
                        dragging = column;
                        dragOffX = mx - column.x;
                        dragOffY = my - column.y;
                    }
                    return true;
                }
                if (column.collapsed) continue;
                double y = column.y + theme.scale(36) - column.scroll;
                String last = null;
                for (Module module : modules(column)) {
                    String section = CatGui.section(column.category.name, module);
                    if (!section.equals(last)) {
                        y += theme.scale(18);
                        last = section;
                    }
                    if (hit(mx, my, column.x + 6, y, column.w - 12, rowH)) {
                        if (click.button() == MOUSE_BUTTON_RIGHT || mx > column.x + column.w - theme.scale(24)) {
                            mc.gui.setScreen(theme.moduleScreen(module));
                        } else {
                            module.toggle();
                            if (column.category.name.equals("Bots")) previewBot = module;
                        }
                        return true;
                    }
                    y += rowH + 2;
                }
            }

            double barY = height - theme.scale(48);
            String[] tools = {"Configs", "Theme", "Socials", "Settings"};
            double barW = theme.scale(360);
            double barX = width / 2.0 - barW / 2.0;
            for (int i = 0; i < tools.length; i++) {
                if (hit(mx, my, barX + i * theme.scale(90), barY, theme.scale(86), theme.scale(28))) {
                    openTool(tools[i]);
                    return true;
                }
            }
            return super.onMouseClicked(click, doubled);
        }

        private void openTool(String tool) {
            switch (tool) {
                case "Configs" -> mc.gui.setScreen(new ClickGuiScreen(theme));
                case "Theme", "Settings" -> {
                    ClickGuiScreen screen = new ClickGuiScreen(theme);
                    mc.gui.setScreen(screen);
                }
                case "Socials" -> mc.gui.setScreen(new ClickGuiScreen(theme));
            }
            if (mc.gui.screen() instanceof ClickGuiScreen click) {
                click.openPage(tool);
            }
        }

        @Override
        public void onMouseMoved(double mouseX, double mouseY, double lastMouseX, double lastMouseY) {
            if (dragging != null) {
                dragging.x = mouseX - dragOffX;
                dragging.y = Math.max(searchBox.y + searchBox.height + theme.scale(10), mouseY - dragOffY);
            }
        }

        @Override
        public boolean onMouseReleased(MouseButtonEvent click) {
            dragging = null;
            return super.onMouseReleased(click);
        }

        @Override
        public boolean onMouseScrolled(double amount) {
            int scale = mc.getWindow().getGuiScale();
            double mx = mc.mouseHandler.getScaledXPos(mc.getWindow()) * scale;
            double my = mc.mouseHandler.getScaledYPos(mc.getWindow()) * scale;
            for (Column column : columns) {
                if (column.visible && hit(mx, my, column.x, column.y, column.w, column.h)) {
                    column.scroll = Math.max(0, column.scroll - amount * theme.scale(18));
                    return true;
                }
            }
            return super.onMouseScrolled(amount);
        }

        private List<Module> modules(Column column) {
            List<Module> list = new ArrayList<>();
            for (Module module : Modules.get().getGroup(column.category)) {
                if (Config.get().hiddenModules.get().contains(module)) continue;
                if (!CatGui.matches(module, filter)) continue;
                list.add(module);
            }
            list.sort((a, b) -> {
                int section = CatGui.section(column.category.name, a).compareTo(CatGui.section(column.category.name, b));
                return section != 0 ? section : String.CASE_INSENSITIVE_ORDER.compare(a.title, b.title);
            });
            return list;
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            double speed = CatGui.animSpeed(theme);
            openAnim = Math.clamp(openAnim + delta * 7 * speed, 0, 1);
            blur.draw(renderer, theme, width, height);
            renderer.quad(0, 0, width, height, new Color(10, 8, 6, (int) (70 * openAnim)));
            CatGui.warmBar(renderer, 0, 0, width, theme.scale(3), theme);

            double leftX = theme.scale(12);
            double leftY = searchBox.y + searchBox.height + theme.scale(10);
            double leftH = theme.scale(48) + columns.size() * (CatGui.grid(theme, 26) + 4);
            renderer.roundedQuad(leftX, leftY, theme.scale(140), leftH, theme.scale(14), CatGui.panel(theme, 0));
            CatGui.logo(renderer, leftX + theme.scale(10), leftY + theme.scale(8), theme.scale(22), CatGui.accent(theme));
            renderer.text("CatClient", leftX + theme.scale(38), leftY + theme.scale(12), CatGui.accent(theme), true);

            double rowH = CatGui.grid(theme, 26);
            for (int i = 0; i < columns.size(); i++) {
                Column column = columns.get(i);
                double y = leftY + theme.scale(40) + i * (rowH + 4);
                renderer.roundedQuad(leftX + theme.scale(8), y, theme.scale(124), rowH, theme.scale(8), column.visible ? CatGui.accent(theme) : CatGui.panel(theme, 16));
                renderer.text(column.category.name, leftX + theme.scale(16), y + theme.scale(6), column.visible ? new Color(28, 18, 12) : theme.textColor(), false);
            }

            renderer.text("Ctrl+K", searchBox.x + searchBox.width - theme.textWidth("Ctrl+K") - theme.scale(8), searchBox.y + theme.scale(6), theme.textSecondaryColor(), false);

            tooltip = null;
            previewBot = previewBot;
            double minColumnY = searchBox.y + searchBox.height + theme.scale(10);
            for (Column column : columns) {
                if (!column.visible) continue;
                if (column.y < minColumnY) column.y = minColumnY;
                column.collapseAnim = Math.clamp(column.collapseAnim + delta * 8 * speed * (column.collapsed ? -1 : 1), 0, 1);
                column.w = theme.scale(216);
                column.h = theme.scale(36) + column.collapseAnim * theme.scale(420);
                renderer.roundedQuad(column.x + 4, column.y + 6, column.w, column.h, theme.scale(14), new Color(0, 0, 0, 60));
                renderer.roundedQuad(column.x, column.y, column.w, column.h, theme.scale(14), CatGui.panel(theme, 4));
                if (column.category.icon.get() != null) renderer.item(column.category.icon.get(), (int) column.x + 8, (int) column.y + 8, 0.8f, false);
                renderer.text(column.category.name, column.x + theme.scale(28), column.y + theme.scale(10), theme.textColor(), true);
                int enabled = 0;
                for (Module module : Modules.get().getGroup(column.category)) if (module.isActive()) enabled++;
                String badge = Integer.toString(enabled);
                renderer.roundedQuad(column.x + column.w - theme.scale(46), column.y + theme.scale(8), theme.scale(18), theme.scale(16), theme.scale(8), CatGui.accent(theme));
                renderer.text(badge, column.x + column.w - theme.scale(42), column.y + theme.scale(9), new Color(28, 18, 12), false);
                renderer.text(column.collapsed ? "+" : "–", column.x + column.w - theme.scale(20), column.y + theme.scale(8), theme.textColor(), false);

                if (column.collapseAnim < 0.05) continue;
                double y = column.y + theme.scale(36) - column.scroll;
                String last = null;
                for (Module module : modules(column)) {
                    String section = CatGui.section(column.category.name, module);
                    if (!section.equals(last)) {
                        if (y > column.y + theme.scale(32) && y < column.y + column.h - theme.scale(8)) {
                            renderer.text(section.toUpperCase(), column.x + theme.scale(10), y, theme.textSecondaryColor(), false);
                        }
                        y += theme.scale(18);
                        last = section;
                    }
                    if (y + rowH < column.y + theme.scale(34) || y > column.y + column.h) {
                        y += rowH + 2;
                        continue;
                    }
                    boolean hover = hit(mouseX, mouseY, column.x + 6, y, column.w - 12, rowH);
                    if (module.isActive()) {
                        Color glow = CatGui.accent(theme).copy();
                        glow.a = 70;
                        renderer.roundedQuad(column.x + 6, y, column.w - 12, rowH, theme.scale(6), glow);
                    } else if (hover) {
                        renderer.roundedQuad(column.x + 6, y, column.w - 12, rowH, theme.scale(6), CatGui.panel(theme, 18));
                    }
                    drawModuleTitle(renderer, module, column.x + theme.scale(12), y + theme.scale(6), column.w - theme.scale(68));
                    if (columns.get(navColumn) == column && modules(column).indexOf(module) == navIndex) {
                        renderer.roundedQuad(column.x + 6, y, column.w - 12, rowH, theme.scale(6), new Color(255, 255, 255, 22));
                    }
                    renderer.text("i", column.x + column.w - theme.scale(36), y + theme.scale(6), theme.textSecondaryColor(), false);
                    if (CatGui.risky(module)) renderer.roundedQuad(column.x + column.w - theme.scale(48), y + theme.scale(9), theme.scale(7), theme.scale(7), theme.scale(4), CatGui.RISK);
                    renderer.text(">", column.x + column.w - theme.scale(18), y + theme.scale(6), theme.textSecondaryColor(), false);
                    if (hover && mouseX > column.x + column.w - theme.scale(40) && mouseX < column.x + column.w - theme.scale(24)) tooltip = module.description;
                    if (column.category.name.equals("Bots") && module.isActive()) previewBot = module;
                    y += rowH + 2;
                }

                if (column.category.name.equals("Bots") && previewBot != null) {
                    previewX = column.x + theme.scale(8);
                    previewY = column.y + column.h - theme.scale(92);
                    previewW = column.w - theme.scale(16);
                    previewH = theme.scale(84);
                    renderer.roundedQuad(previewX, previewY, previewW, previewH, theme.scale(10), CatGui.panel(theme, 16));
                    renderer.text(previewBot.title, previewX + theme.scale(8), previewY + theme.scale(6), theme.textColor(), false);
                    renderer.text(previewBot.isActive() ? "On" : "Off", previewX + theme.scale(8), previewY + theme.scale(22), previewBot.isActive() ? CatGui.accent(theme) : theme.textSecondaryColor(), false);
                }
            }

            double barW = theme.scale(360);
            double barX = width / 2.0 - barW / 2.0;
            double barY = height - theme.scale(48);
            renderer.roundedQuad(barX, barY, barW, theme.scale(32), theme.scale(12), CatGui.panel(theme, 8));
            String[] tools = {"Configs", "Theme", "Socials", "Settings"};
            for (int i = 0; i < tools.length; i++) {
                renderer.text(tools[i], barX + i * theme.scale(90) + theme.scale(12), barY + theme.scale(8), theme.textColor(), false);
            }

            if (tooltip != null) {
                tooltipLife = Math.min(1, tooltipLife + delta * 8 * speed);
                double tw = theme.textWidth(tooltip) + theme.scale(16);
                renderer.roundedQuad(mouseX + 12, mouseY + 12, tw, theme.scale(22), theme.scale(6), new Color(20, 16, 12, (int) (220 * tooltipLife)));
                Color tip = theme.textColor().copy();
                tip.a = (int) (255 * tooltipLife);
                renderer.text(tooltip, mouseX + 20, mouseY + 16, tip, false);
            } else tooltipLife = 0;
        }

        private void drawModuleTitle(GuiRenderer renderer, Module module, double x, double y, double maxWidth) {
            String title = clip(module.title, maxWidth);
            Color base = module.isActive() ? CatGui.accent(theme) : theme.textColor();
            if (filter.isEmpty()) {
                renderer.text(title, x, y, base, false);
                return;
            }
            int at = title.toLowerCase().indexOf(filter);
            if (at < 0) {
                renderer.text(title, x, y, base, false);
                return;
            }
            String before = title.substring(0, at);
            String match = title.substring(at, Math.min(title.length(), at + filter.length()));
            String after = title.substring(at + match.length());
            renderer.text(before, x, y, base, false);
            double mid = x + theme.textWidth(before);
            renderer.text(match, mid, y, CatGui.accent(theme), true);
            renderer.text(after, mid + theme.textWidth(match), y, base, false);
        }

        private String clip(String text, double maxWidth) {
            if (theme.textWidth(text) <= maxWidth) return text;
            String clipped = text;
            while (clipped.length() > 1 && theme.textWidth(clipped + "...") > maxWidth) clipped = clipped.substring(0, clipped.length() - 1);
            return clipped + "...";
        }

        private boolean hit(double mx, double my, double x, double y, double w, double h) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }

        private Path layoutFile() {
            return MeteorClient.FOLDER.toPath().resolve("dropdown-gui.nbt");
        }

        private void loadLayout() {
            Path file = layoutFile();
            if (!Files.exists(file)) return;
            try {
                CompoundTag tag = NbtIo.read(file);
                for (Column column : columns) {
                    CompoundTag entry = tag.getCompoundOrEmpty(column.category.name);
                    if (entry.isEmpty()) continue;
                    column.x = entry.getDoubleOr("x", column.x);
                    column.y = entry.getDoubleOr("y", column.y);
                    column.visible = entry.getBooleanOr("visible", true);
                    column.collapsed = entry.getBooleanOr("collapsed", false);
                }
            } catch (Exception ignored) {
            }
        }

        private void saveLayout() {
            CompoundTag tag = new CompoundTag();
            for (Column column : columns) {
                CompoundTag entry = new CompoundTag();
                entry.putDouble("x", column.x);
                entry.putDouble("y", column.y);
                entry.putBoolean("visible", column.visible);
                entry.putBoolean("collapsed", column.collapsed);
                tag.put(column.category.name, entry);
            }
            try {
                Files.createDirectories(layoutFile().getParent());
                NbtIo.write(tag, layoutFile());
            } catch (Exception ignored) {
            }
        }
    }

    private static class Column {
        final Category category;
        double x, y, w, h, scroll, collapseAnim = 1;
        boolean visible = true;
        boolean collapsed;

        Column(Category category, double x, double y) {
            this.category = category;
            this.x = x;
            this.y = y;
        }
    }
}
