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
import meteordevelopment.meteorclient.gui.tabs.builtin.ModulesTab;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.utils.Cell;
import meteordevelopment.meteorclient.gui.widgets.containers.WContainer;
import meteordevelopment.meteorclient.gui.widgets.containers.WHorizontalList;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.containers.WView;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.widgets.pressable.WPressable;
import meteordevelopment.meteorclient.pathing.PathManagers;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.friends.Enemies;
import meteordevelopment.meteorclient.systems.friends.Friend;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.hud.screens.HudEditorScreen;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.profiles.Profile;
import meteordevelopment.meteorclient.systems.profiles.Profiles;
import meteordevelopment.meteorclient.systems.waypoints.Waypoint;
import meteordevelopment.meteorclient.systems.waypoints.Waypoints;
import meteordevelopment.meteorclient.utils.misc.input.Input;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.item.ItemStack;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import static com.mojang.blaze3d.platform.InputConstants.KEY_F;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;
import static meteordevelopment.meteorclient.MeteorClient.mc;
import static meteordevelopment.meteorclient.utils.Utils.getWindowHeight;
import static meteordevelopment.meteorclient.utils.Utils.getWindowWidth;
import static com.mojang.blaze3d.platform.InputConstants.KEY_LCONTROL;
import static com.mojang.blaze3d.platform.InputConstants.KEY_RCONTROL;

public class ClickGuiScreen extends TabScreen {
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

    private final Category startCategory;
    private WClickRoot rootWidget;

    public ClickGuiScreen(GuiTheme theme) {
        this(theme, Tabs.get(ModulesTab.class), null);
    }

    public ClickGuiScreen(GuiTheme theme, Category startCategory) {
        this(theme, Tabs.get(ModulesTab.class), startCategory);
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
        boolean ctrl = input.key() == KEY_F && isCtrl();
        if (ctrl && rootWidget != null) {
            rootWidget.focusSearch();
            return true;
        }

        boolean handled = super.keyPressed(input);
        if (rootWidget != null) rootWidget.refreshSearch();
        return handled;
    }

    private boolean isCtrl() {
        return Input.isKeyPressed(KEY_LCONTROL) || Input.isKeyPressed(KEY_RCONTROL);
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        boolean handled = super.charTyped(input);
        if (rootWidget != null) rootWidget.refreshSearch();
        return handled;
    }

    private MeteorGuiTheme catTheme() {
        return theme instanceof MeteorGuiTheme meteor ? meteor : null;
    }

    private Color accent() {
        MeteorGuiTheme meteor = catTheme();
        return meteor != null ? meteor.accentColor.get() : new Color(232, 160, 74);
    }

    private Color text() {
        MeteorGuiTheme meteor = catTheme();
        return meteor != null ? meteor.textColor.get() : Color.WHITE;
    }

    private Color muted() {
        MeteorGuiTheme meteor = catTheme();
        return meteor != null ? meteor.textSecondaryColor.get() : new Color(150, 150, 150);
    }

    private enum Page { Modules, Pinned, Friends, Waypoints, Profiles, Gui, Config }

    private class WClickRoot extends WContainer {
        private final List<Category> categories = new ArrayList<>();
        private Category selected;
        private Page page = Page.Modules;
        private String filter = "";
        private WView moduleView;
        private WTextBox searchBox;
        private double panelX, panelY, panelW, panelH, sidebarW;
        private double openAnim;
        private double categoryScroll;
        private final List<Toast> toasts = new ArrayList<>();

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
            rebuildContent();
        }

        private void focusSearch() {
            page = Page.Modules;
            searchBox.setFocused(true);
        }

        private void refreshSearch() {
            if (page != Page.Modules && page != Page.Pinned) return;
            String next = searchBox.get().trim().toLowerCase();
            if (!next.equals(filter)) {
                filter = next;
                if (!filter.isEmpty()) page = Page.Modules;
                rebuildContent();
                invalidate();
            }
        }

        private void rebuildContent() {
            moduleView.clear();
            searchBox.visible = page == Page.Modules || page == Page.Pinned;

            switch (page) {
                case Modules, Pinned -> rebuildModules();
                case Friends -> buildFriends();
                case Waypoints -> buildWaypoints();
                case Profiles -> buildProfiles();
                case Gui -> moduleView.add(theme.settings(theme.settings)).expandX();
                case Config -> moduleView.add(theme.settings(Config.get().settings)).expandX();
            }
        }

        private void rebuildModules() {
            WModuleGrid grid = new WModuleGrid();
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
            } else if (page == Page.Pinned) {
                for (Module module : Modules.get().getAll()) {
                    if (module.favorite && !Config.get().hiddenModules.get().contains(module)) modules.add(module);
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

        private void buildFriends() {
            WTable table = theme.table();
            table.add(theme.label("Friends")).expandX();
            table.row();
            addNameRow(table, "Add friend", name -> {
                if (Friends.get().add(new Friend(name))) rebuildAndInvalidate();
            });

            if (Friends.get().isEmpty()) {
                table.add(theme.label("No friends yet."));
                table.row();
            } else {
                for (Friend friend : Friends.get()) {
                    table.add(theme.label(friend.getName())).expandX();
                    WButton remove = table.add(theme.button("Remove")).widget();
                    remove.action = () -> {
                        Friends.get().remove(friend);
                        rebuildAndInvalidate();
                    };
                    table.row();
                }
            }

            table.add(theme.horizontalSeparator()).expandX();
            table.row();
            table.add(theme.label("Enemies")).expandX();
            table.row();
            addNameRow(table, "Add enemy", name -> {
                if (Enemies.get().add(name)) rebuildAndInvalidate();
            });

            if (Enemies.get().isEmpty()) {
                table.add(theme.label("No enemies yet."));
                table.row();
            } else {
                for (String enemy : Enemies.get()) {
                    table.add(theme.label(enemy)).expandX();
                    WButton remove = table.add(theme.button("Remove")).widget();
                    remove.action = () -> {
                        Enemies.get().remove(enemy);
                        rebuildAndInvalidate();
                    };
                    table.row();
                }
            }

            moduleView.add(table).expandX();
        }

        private void addNameRow(WTable table, String placeholder, java.util.function.Consumer<String> add) {
            WHorizontalList row = theme.horizontalList();
            WTextBox box = row.add(theme.textBox("", placeholder)).expandX().widget();
            WButton button = row.add(theme.button("Add")).widget();
            button.action = () -> add.accept(box.get().trim());
            table.add(row).expandX();
            table.row();
        }

        private void buildWaypoints() {
            WTable table = theme.table();
            if (!meteordevelopment.meteorclient.utils.Utils.canUpdate()) {
                table.add(theme.label("Join a world to manage waypoints."));
                moduleView.add(table).expandX();
                return;
            }

            WButton create = table.add(theme.button("Save current position")).expandX().widget();
            create.action = () -> {
                String name = "Waypoint " + (countWaypoints() + 1);
                Waypoint waypoint = new Waypoint.Builder()
                    .name(name)
                    .pos(mc.player.blockPosition())
                    .dimension(PlayerUtils.getDimension())
                    .build();
                Waypoints.get().add(waypoint);
                rebuildAndInvalidate();
            };
            table.row();

            boolean any = false;
            for (Waypoint waypoint : Waypoints.get()) {
                any = true;
                String label = waypoint.name.get() + "  " + waypoint.pos.get().getX() + ", " + waypoint.pos.get().getY() + ", " + waypoint.pos.get().getZ();
                table.add(theme.label(label)).expandX();

                WButton go = table.add(theme.button("Go to")).widget();
                go.action = () -> {
                    if (PathManagers.get().isPathing()) PathManagers.get().stop();
                    PathManagers.get().moveTo(waypoint.getPos());
                    pushToast("Pathing to " + waypoint.name.get());
                };

                WButton remove = table.add(theme.button("Remove")).widget();
                remove.action = () -> {
                    Waypoints.get().remove(waypoint);
                    rebuildAndInvalidate();
                };
                table.row();
            }

            if (!any) table.add(theme.label("No waypoints saved."));
            moduleView.add(table).expandX();
        }

        private int countWaypoints() {
            int count = 0;
            for (Waypoint ignored : Waypoints.get()) count++;
            return count;
        }

        private void buildProfiles() {
            WTable table = theme.table();
            addNameRow(table, "New profile name", name -> {
                if (name.isEmpty() || Profiles.get().get(name) != null) return;
                Profile profile = new Profile();
                profile.name.set(name);
                profile.modules.set(true);
                profile.hud.set(true);
                profile.macros.set(true);
                profile.waypoints.set(true);
                Profiles.get().add(profile);
                profile.save();
                pushToast("Saved profile " + name);
                rebuildAndInvalidate();
            });

            boolean any = false;
            for (Profile profile : Profiles.get()) {
                any = true;
                table.add(theme.label(profile.name.get())).expandX();
                WButton load = table.add(theme.button("Load")).widget();
                load.action = () -> {
                    profile.load();
                    pushToast("Loaded profile " + profile.name.get());
                };
                WButton save = table.add(theme.button("Save")).widget();
                save.action = () -> {
                    profile.save();
                    pushToast("Saved profile " + profile.name.get());
                };
                table.row();
            }

            if (!any) table.add(theme.label("No profiles yet."));
            moduleView.add(table).expandX();

            WHorizontalList share = theme.horizontalList();
            WButton exportCode = share.add(theme.button("Export code")).widget();
            exportCode.action = () -> {
                String code = meteordevelopment.meteorclient.systems.config.ConfigShare.exportCode();
                if (code == null) {
                    pushToast("Could not export config");
                    return;
                }
                mc.keyboardHandler.setClipboard(code);
                pushToast("Config code copied");
            };
            WButton importCode = share.add(theme.button("Import code")).widget();
            importCode.action = () -> {
                if (meteordevelopment.meteorclient.systems.config.ConfigShare.importCode(mc.keyboardHandler.getClipboard())) {
                    pushToast("Imported config code");
                } else {
                    pushToast("Clipboard has no config code");
                }
            };
            moduleView.add(share).expandX();
        }

        private void rebuildAndInvalidate() {
            rebuildContent();
            invalidate();
        }

        private void pushToast(String text) {
            toasts.add(new Toast(text));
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
            panelW = Math.min(theme.scale(1040), width - theme.scale(40));
            panelH = Math.min(theme.scale(620), height - theme.scale(48));
            panelX = width / 2.0 - panelW / 2.0;
            panelY = height / 2.0 - panelH / 2.0;
            sidebarW = theme.scale(208);
        }

        private double headerH() {
            return theme.scale(58);
        }

        private double footerH() {
            return theme.scale(32);
        }

        private double moduleViewportHeight() {
            double search = (page == Page.Modules || page == Page.Pinned) ? theme.scale(34) : 0;
            return panelH - headerH() - footerH() - search - theme.scale(16);
        }

        private double categoryListTop() {
            return panelY + theme.scale(78);
        }

        private double categoryListBottom() {
            return generalTop() - theme.scale(8);
        }

        private List<Tab> extraTabs() {
            List<Tab> extras = new ArrayList<>();
            for (Tab tab : Tabs.get()) {
                String name = tab.name;
                if (name.equals("Modules") || name.equals("Friends") || name.equals("Config") || name.equals("GUI") || name.equals("HUD") || name.equals("Profiles")) continue;
                extras.add(tab);
            }
            return extras;
        }

        private double generalTop() {
            int rows = 6 + extraTabs().size();
            return panelY + panelH - theme.scale(36) - rows * (theme.scale(26) + theme.scale(3));
        }

        @Override
        protected void onCalculateWidgetPositions() {
            layoutPanel();

            double pad = theme.scale(14);
            boolean searching = page == Page.Modules || page == Page.Pinned;
            searchBox.visible = searching;
            searchBox.x = panelX + sidebarW + pad;
            searchBox.y = panelY + headerH();
            searchBox.width = panelW - sidebarW - pad * 2;
            searchBox.height = theme.scale(26);

            moduleView.x = panelX + sidebarW + pad;
            moduleView.y = panelY + headerH() + (searching ? searchBox.height + theme.scale(10) : theme.scale(4));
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
        public boolean onMouseClicked(MouseButtonEvent click, boolean doubled) {
            if (click.button() == MOUSE_BUTTON_LEFT) {
                double mx = click.x();
                double my = click.y();
                double itemH = theme.scale(26);
                double y = categoryListTop() - categoryScroll;
                double listBottom = categoryListBottom();

                if (hit(mx, my, panelX + theme.scale(10), y, sidebarW - theme.scale(20), itemH) && y + itemH <= listBottom && y >= categoryListTop()) {
                    page = Page.Pinned;
                    filter = "";
                    searchBox.set("");
                    rebuildAndInvalidate();
                    return true;
                }
                y += itemH + theme.scale(3);

                for (Category category : categories) {
                    if (y >= categoryListTop() && y + itemH <= listBottom
                        && hit(mx, my, panelX + theme.scale(10), y, sidebarW - theme.scale(20), itemH)) {
                        selected = category;
                        page = Page.Modules;
                        filter = "";
                        searchBox.set("");
                        rebuildAndInvalidate();
                        return true;
                    }
                    y += itemH + theme.scale(3);
                }

                double generalY = generalTop();
                Page[] pages = {Page.Friends, Page.Waypoints, Page.Profiles, Page.Gui, Page.Config};
                for (int i = 0; i < pages.length; i++) {
                    if (hit(mx, my, panelX + theme.scale(10), generalY + i * (itemH + theme.scale(3)), sidebarW - theme.scale(20), itemH)) {
                        if (pages[i] == Page.Gui || pages[i] == Page.Config || pages[i] == Page.Friends || pages[i] == Page.Waypoints || pages[i] == Page.Profiles) {
                            page = pages[i];
                            rebuildAndInvalidate();
                        }
                        return true;
                    }
                }

                List<Tab> extras = extraTabs();
                for (int i = 0; i < extras.size(); i++) {
                    double extraY = generalY + (pages.length + i) * (itemH + theme.scale(3));
                    if (hit(mx, my, panelX + theme.scale(10), extraY, sidebarW - theme.scale(20), itemH)) {
                        extras.get(i).openScreen(theme);
                        return true;
                    }
                }

                if (hit(mx, my, panelX + theme.scale(10), panelY + panelH - theme.scale(36), sidebarW - theme.scale(20), theme.scale(26))) {
                    mc.gui.setScreen(new HudEditorScreen(theme));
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
                double content = (categories.size() + 1) * (theme.scale(26) + theme.scale(3));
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
            openAnim = Math.clamp(openAnim + delta * 8, 0, 1);

            renderer.quad(0, 0, width, height, new Color(0, 0, 0, (int) (160 * openAnim)));

            double radius = theme.scale(14);
            renderer.roundedQuad(panelX + theme.scale(4), panelY + theme.scale(6), panelW, panelH, radius, new Color(0, 0, 0, 80));
            renderer.roundedQuad(panelX, panelY, panelW, panelH, radius, new Color(21, 21, 21, 245));
            renderer.roundedQuad(panelX, panelY, sidebarW, panelH, radius, new Color(28, 28, 28, 250));
            renderer.quad(panelX + sidebarW - radius, panelY, radius, panelH, new Color(28, 28, 28, 250));

            String player = mc.getUser() != null ? mc.getUser().getName() : "Player";
            renderer.text("CatClient", panelX + theme.scale(16), panelY + theme.scale(12), accent(), true);
            renderer.text("Hello, " + player, panelX + theme.scale(16), panelY + theme.scale(32), text(), false);
            String clock = LocalTime.now().format(CLOCK);
            renderer.text(clock, panelX + panelW - theme.scale(16) - theme.textWidth(clock), panelY + theme.scale(16), muted(), false);
            renderer.text("v" + MeteorClient.VERSION, panelX + panelW - theme.scale(16) - theme.textWidth("v" + MeteorClient.VERSION), panelY + theme.scale(32), muted(), false);

            double itemH = theme.scale(26);
            double y = categoryListTop() - categoryScroll;
            double listBottom = categoryListBottom();
            drawSidebarItem(renderer, mouseX, mouseY, y, listBottom, "Pinned", page == Page.Pinned && filter.isEmpty(), null);
            y += itemH + theme.scale(3);

            for (Category category : categories) {
                boolean active = page == Page.Modules && category == selected && filter.isEmpty();
                drawSidebarItem(renderer, mouseX, mouseY, y, listBottom, category.name, active, category.icon.get());
                y += itemH + theme.scale(3);
            }

            double generalY = generalTop();
            String[] labels = {"Friends", "Waypoints", "Profiles", "GUI", "Config"};
            Page[] pages = {Page.Friends, Page.Waypoints, Page.Profiles, Page.Gui, Page.Config};
            for (int i = 0; i < labels.length; i++) {
                drawGeneral(renderer, mouseX, mouseY, generalY + i * (itemH + theme.scale(3)), labels[i], page == pages[i]);
            }
            List<Tab> extras = extraTabs();
            for (int i = 0; i < extras.size(); i++) {
                drawGeneral(renderer, mouseX, mouseY, generalY + (labels.length + i) * (itemH + theme.scale(3)), extras.get(i).name, false);
            }
            drawGeneral(renderer, mouseX, mouseY, panelY + panelH - theme.scale(36), "HUD Editor", false);

            int enabled = 0;
            int total = 0;
            for (Module module : Modules.get().getAll()) {
                if (Config.get().hiddenModules.get().contains(module)) continue;
                total++;
                if (module.isActive()) enabled++;
            }
            String footer = enabled + " enabled / " + total + " modules";
            renderer.text(footer, panelX + sidebarW + theme.scale(14), panelY + panelH - theme.scale(22), muted(), false);

            renderToasts(renderer, delta);
        }

        private void drawSidebarItem(GuiRenderer renderer, double mouseX, double mouseY, double y, double listBottom, String label, boolean active, ItemStack icon) {
            double itemH = theme.scale(26);
            if (y < categoryListTop() || y + itemH > listBottom) return;

            boolean hovered = hit(mouseX, mouseY, panelX + theme.scale(10), y, sidebarW - theme.scale(20), itemH);
            if (active || hovered) {
                renderer.roundedQuad(panelX + theme.scale(10), y, sidebarW - theme.scale(20), itemH, theme.scale(7),
                    active ? accent() : new Color(40, 40, 40, 230));
            }

            double textX = panelX + theme.scale(18);
            if (icon != null && !icon.isEmpty()) {
                renderer.item(icon, (int) (panelX + theme.scale(14)), (int) (y + theme.scale(4)), 1.0f, false);
                textX = panelX + theme.scale(36);
            }

            Color color = active ? new Color(20, 16, 12) : text();
            renderer.text(label, textX, y + theme.scale(6), color, false);
        }

        private void drawGeneral(GuiRenderer renderer, double mouseX, double mouseY, double y, String label, boolean active) {
            double itemH = theme.scale(26);
            boolean hovered = hit(mouseX, mouseY, panelX + theme.scale(10), y, sidebarW - theme.scale(20), itemH);
            if (active || hovered) {
                renderer.roundedQuad(panelX + theme.scale(10), y, sidebarW - theme.scale(20), itemH, theme.scale(7),
                    active ? accent() : new Color(40, 40, 40, 230));
            }
            renderer.text(label, panelX + theme.scale(18), y + theme.scale(6), active ? new Color(20, 16, 12) : text(), false);
        }

        private void renderToasts(GuiRenderer renderer, double delta) {
            double y = theme.scale(16);
            for (int i = toasts.size() - 1; i >= 0; i--) {
                Toast toast = toasts.get(i);
                toast.life -= delta;
                if (toast.life <= 0) {
                    toasts.remove(i);
                    continue;
                }
                double w = theme.textWidth(toast.text) + theme.scale(24);
                double x = width - w - theme.scale(16);
                renderer.roundedQuad(x, y, w, theme.scale(26), theme.scale(8), new Color(28, 28, 28, 235));
                renderer.quad(x, y + theme.scale(6), theme.scale(3), theme.scale(14), accent());
                renderer.text(toast.text, x + theme.scale(12), y + theme.scale(6), text(), false);
                y += theme.scale(32);
            }
        }
    }

    private static class Toast {
        private final String text;
        private double life = 2.2;

        private Toast(String text) {
            this.text = text;
        }
    }

    private class WModuleGrid extends WContainer {
        @Override
        protected void onCalculateSize() {
            double gap = theme.scale(8);
            double colW = Math.max(theme.scale(240), (width > 0 ? width : theme.scale(700)) / 2.0 - gap);
            double rowH = theme.scale(52);
            int rows = (cells.size() + 1) / 2;
            width = colW * 2 + gap;
            height = Math.max(rowH, rows * (rowH + gap));
        }

        @Override
        protected void onCalculateWidgetPositions() {
            double gap = theme.scale(8);
            double colW = (width - gap) / 2.0;
            double rowH = theme.scale(52);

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
        private double pinX, pinY, pinS;

        public WModuleCard(Module module) {
            this.module = module;
            this.tooltip = module.description;
            this.enabledAnim = module.isActive() ? 1 : 0;
        }

        @Override
        protected void onCalculateSize() {
            width = theme.scale(280);
            height = theme.scale(52);
        }

        @Override
        public boolean onMouseReleased(MouseButtonEvent click) {
            if (pressed && click.button() == MOUSE_BUTTON_LEFT
                && click.x() >= pinX && click.x() <= pinX + pinS
                && click.y() >= pinY && click.y() <= pinY + pinS) {
                module.favorite = !module.favorite;
                Modules.get().save();
                pressed = false;
                if (rootWidget != null && rootWidget.page == Page.Pinned) rootWidget.rebuildAndInvalidate();
                return true;
            }
            return super.onMouseReleased(click);
        }

        @Override
        protected void onPressed(int button) {
            if (button == MOUSE_BUTTON_LEFT) {
                module.toggle();
                if (rootWidget != null) rootWidget.pushToast(module.title + (module.isActive() ? " enabled" : " disabled"));
            } else if (button == MOUSE_BUTTON_RIGHT) {
                mc.gui.setScreen(theme.moduleScreen(module));
            }
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            hoverAnim = Math.clamp(hoverAnim + delta * 10 * (mouseOver ? 1 : -1), 0, 1);
            enabledAnim = Math.clamp(enabledAnim + delta * 10 * (module.isActive() ? 1 : -1), 0, 1);

            Color bg = hoverAnim > 0 ? new Color(32, 32, 32, 245) : new Color(24, 24, 24, 240);
            renderer.roundedQuad(this, theme.scale(10), bg);

            if (enabledAnim > 0) {
                Color wash = accent().copy();
                wash.a = (int) (28 + 36 * enabledAnim);
                renderer.roundedQuad(this, theme.scale(10), wash);
                renderer.roundedQuad(x, y + theme.scale(10), theme.scale(3), height - theme.scale(20), theme.scale(2), accent());
            }

            double textMax = width - theme.scale(78);
            renderer.text(clip(module.title, textMax), x + theme.scale(14), y + theme.scale(8), module.isActive() ? accent() : text(), false);
            renderer.text(clip(module.description, textMax), x + theme.scale(14), y + theme.scale(28), muted(), false);

            String bind = module.keybind.isSet() ? module.keybind.toString() : "";
            if (!bind.isEmpty()) {
                renderer.text(bind, x + width - theme.scale(52) - theme.textWidth(bind), y + theme.scale(8), muted(), false);
            }

            renderer.text("i", x + width - theme.scale(48), y + theme.scale(28), muted(), false);

            pinS = theme.scale(14);
            pinX = x + width - theme.scale(22);
            pinY = y + theme.scale(28);
            renderer.text(module.favorite ? "*" : "+", pinX, pinY, module.favorite ? accent() : muted(), false);

            double toggleW = theme.scale(28);
            double toggleH = theme.scale(14);
            double toggleX = x + width - theme.scale(12) - toggleW;
            double toggleY = y + theme.scale(8);
            Color track = module.isActive() ? accent() : new Color(52, 52, 52);
            renderer.roundedQuad(toggleX, toggleY, toggleW, toggleH, toggleH / 2, track);
            double knob = toggleH - theme.scale(4);
            double knobX = toggleX + theme.scale(2) + (toggleW - knob - theme.scale(4)) * enabledAnim;
            renderer.roundedQuad(knobX, toggleY + theme.scale(2), knob, knob, knob / 2, text());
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
