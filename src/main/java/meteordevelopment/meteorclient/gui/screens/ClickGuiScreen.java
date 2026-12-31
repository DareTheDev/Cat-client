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
import meteordevelopment.meteorclient.utils.render.PlayerHeadTexture;
import meteordevelopment.meteorclient.utils.render.PlayerHeadUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.NonNull;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import static com.mojang.blaze3d.platform.InputConstants.KEY_DOWN;
import static com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE;
import static com.mojang.blaze3d.platform.InputConstants.KEY_LEFT;
import static com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT;
import static com.mojang.blaze3d.platform.InputConstants.KEY_K;
import static com.mojang.blaze3d.platform.InputConstants.KEY_LCONTROL;
import static com.mojang.blaze3d.platform.InputConstants.KEY_RCONTROL;
import static com.mojang.blaze3d.platform.InputConstants.KEY_RETURN;
import static com.mojang.blaze3d.platform.InputConstants.KEY_UP;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;
import static meteordevelopment.meteorclient.MeteorClient.mc;
import static meteordevelopment.meteorclient.utils.Utils.getWindowHeight;
import static meteordevelopment.meteorclient.utils.Utils.getWindowWidth;

public class ClickGuiScreen extends TabScreen {
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

    private final Category startCategory;
    private final CatGui.Blur blur = new CatGui.Blur();
    private WClickRoot rootWidget;
    private PlayerHeadTexture head;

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

    public void openPage(String tool) {
        if (rootWidget == null) return;
        switch (tool) {
            case "Configs" -> rootWidget.page = Page.Profiles;
            case "Theme" -> rootWidget.page = Page.Theme;
            case "Socials" -> rootWidget.page = Page.Friends;
            case "Settings" -> rootWidget.page = Page.Config;
            default -> {
            }
        }
        rootWidget.rebuildAndInvalidate();
    }

    @Override
    public void initWidgets() {
        rootWidget = new WClickRoot(startCategory);
        add(rootWidget);
        loadHead();
    }

    private void loadHead() {
        if (head != null || mc.getUser() == null) return;
        var id = mc.getUser().getProfileId();
        Thread.startVirtualThread(() -> {
            byte[] bytes = PlayerHeadUtils.fetchHead(id);
            if (bytes == null) return;
            mc.execute(() -> head = new PlayerHeadTexture(bytes, false));
        });
    }

    @Override
    public void extractBackground(@NonNull GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        blur.beginFrame(graphics, theme);
    }

    @Override
    public void removed() {
        blur.invalidate();
        super.removed();
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (rootWidget != null && rootWidget.binding != null) {
            if (input.key() == KEY_ESCAPE) rootWidget.binding = null;
            else {
                rootWidget.binding.keybind.set(true, input.key(), 0);
                Modules.get().setModuleToBind(null);
                rootWidget.binding = null;
            }
            return true;
        }

        boolean ctrl = Input.isKeyPressed(KEY_LCONTROL) || Input.isKeyPressed(KEY_RCONTROL);
        if (ctrl && input.key() == KEY_K && rootWidget != null) {
            rootWidget.focusSearch();
            return true;
        }
        if (rootWidget != null && rootWidget.keyNav(input.key())) return true;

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

    private Color accent() { return CatGui.accent(theme); }
    private Color text() { return theme.textColor(); }
    private Color muted() { return theme.textSecondaryColor(); }

    private enum Page { Modules, Pinned, Friends, Waypoints, Profiles, Theme, Config }

    private class WClickRoot extends WContainer {
        private final List<Category> categories = new ArrayList<>();
        private Category selected;
        private Page page = Page.Modules;
        private String filter = "";
        private String section = "All";
        private WView moduleView;
        private WTextBox searchBox;
        private double panelX, panelY, panelW, panelH, sidebarW;
        private double openAnim;
        private double categoryScroll;
        private int navIndex;
        private Module binding;
        private String tooltip;
        private double tooltipLife;
        private final List<Toast> toasts = new ArrayList<>();
        private final List<Module> visible = new ArrayList<>();

        WClickRoot(Category startCategory) {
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

        void focusSearch() {
            page = Page.Modules;
            searchBox.setFocused(true);
        }

        boolean keyNav(int key) {
            if (page != Page.Modules && page != Page.Pinned) return false;
            if (visible.isEmpty()) return false;
            if (key == KEY_DOWN) navIndex = Math.min(visible.size() - 1, navIndex + 2);
            else if (key == KEY_UP) navIndex = Math.max(0, navIndex - 2);
            else if (key == KEY_RIGHT) navIndex = Math.min(visible.size() - 1, navIndex + 1);
            else if (key == KEY_LEFT) navIndex = Math.max(0, navIndex - 1);
            else if (key == KEY_RETURN) {
                visible.get(navIndex).toggle();
                pushToast(visible.get(navIndex).title + (visible.get(navIndex).isActive() ? " enabled" : " disabled"));
            } else return false;
            return true;
        }

        void refreshSearch() {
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
            visible.clear();
            searchBox.visible = page == Page.Modules || page == Page.Pinned;

            switch (page) {
                case Modules, Pinned -> rebuildModules();
                case Friends -> buildFriends();
                case Waypoints -> buildWaypoints();
                case Profiles -> buildProfiles();
                case Theme -> buildTheme();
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
                    if (CatGui.matches(module, filter)) modules.add(module);
                }
            } else if (page == Page.Pinned) {
                for (Module module : Modules.get().getAll()) {
                    if (module.favorite && !Config.get().hiddenModules.get().contains(module)) modules.add(module);
                }
            } else if (selected != null) {
                for (Module module : Modules.get().getGroup(selected)) {
                    if (Config.get().hiddenModules.get().contains(module)) continue;
                    if (!section.equals("All") && !CatGui.section(selected.name, module).equals(section)) continue;
                    modules.add(module);
                }
            }

            modules.sort((a, b) -> String.CASE_INSENSITIVE_ORDER.compare(a.title, b.title));
            visible.addAll(modules);
            if (navIndex >= visible.size()) navIndex = Math.max(0, visible.size() - 1);
            for (int i = 0; i < modules.size(); i++) grid.add(new WModuleCard(modules.get(i), i)).expandX();
            moduleView.add(grid).expandX();
        }

        private void buildTheme() {
            WTable table = theme.table();
            table.add(theme.label("Accent presets")).expandX();
            table.row();
            WHorizontalList presets = theme.horizontalList();
            preset(presets, "Cat Orange", new SettingColor(232, 160, 74));
            preset(presets, "Amber", new SettingColor(242, 184, 75));
            preset(presets, "Copper", new SettingColor(196, 112, 74));
            preset(presets, "Moss", new SettingColor(122, 158, 92));
            preset(presets, "Slate", new SettingColor(126, 146, 168));
            table.add(presets).expandX();
            table.row();
            table.add(theme.settings(theme.settings)).expandX();
            moduleView.add(table).expandX();
        }

        private void preset(WHorizontalList list, String name, SettingColor color) {
            WButton button = list.add(theme.button(name)).widget();
            button.action = () -> {
                CatGui.applyPreset(theme, color);
                pushToast(name);
            };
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
                Waypoint waypoint = new Waypoint.Builder()
                    .name("Waypoint " + (countWaypoints() + 1))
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
                table.add(theme.label(waypoint.name.get() + "  " + waypoint.pos.get().getX() + ", " + waypoint.pos.get().getY() + ", " + waypoint.pos.get().getZ())).expandX();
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
            double topInset = Math.max(theme.scale(28), mc.getWindow().getGuiScale() * 42.0);
            panelW = Math.min(theme.scale(1080), width - theme.scale(48));
            panelH = Math.min(theme.scale(640), height - topInset - theme.scale(16));
            panelX = width / 2.0 - panelW / 2.0;
            panelY = Math.max(topInset, height / 2.0 - panelH / 2.0);
            if (panelY + panelH > height - theme.scale(12)) panelY = Math.max(topInset, height - theme.scale(12) - panelH);
            sidebarW = theme.scale(220);
        }

        private double headerH() { return CatGui.grid(theme, 64); }
        private double pillH() { return page == Page.Modules && filter.isEmpty() ? CatGui.grid(theme, 32) : 0; }
        private double footerH() { return CatGui.grid(theme, 28); }

        private double moduleViewportHeight() {
            return panelH - headerH() - pillH() - footerH() - CatGui.grid(theme, 16);
        }

        private double categoryListTop() { return panelY + CatGui.grid(theme, 92); }
        private double userCardTop() { return panelY + panelH - CatGui.grid(theme, 56); }
        private double categoryListBottom() { return generalTop() - CatGui.grid(theme, 22); }

        private List<Tab> extraTabs() {
            List<Tab> extras = new ArrayList<>();
            for (Tab tab : Tabs.get()) {
                String name = tab.name;
                if (name.equals("Modules") || name.equals("Friends") || name.equals("Config") || name.equals("GUI") || name.equals("HUD") || name.equals("Profiles") || name.equals("Bots")) continue;
                extras.add(tab);
            }
            return extras;
        }

        @Override
        protected void onCalculateWidgetPositions() {
            layoutPanel();
            double pad = CatGui.grid(theme, 16);
            boolean searching = page == Page.Modules || page == Page.Pinned;
            searchBox.visible = searching;
            double hintW = theme.textWidth("Ctrl+K");
            searchBox.width = CatGui.grid(theme, 176);
            searchBox.height = CatGui.grid(theme, 24);
            searchBox.x = panelX + panelW - CatGui.grid(theme, 52) - hintW - CatGui.grid(theme, 10) - searchBox.width;
            searchBox.y = panelY + CatGui.grid(theme, 18);

            moduleView.x = panelX + sidebarW + pad;
            moduleView.y = panelY + headerH() + pillH();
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
                if (hit(mx, my, panelX + panelW - CatGui.grid(theme, 72), panelY + CatGui.grid(theme, 16), CatGui.grid(theme, 24), CatGui.grid(theme, 24))) {
                    page = Page.Pinned;
                    filter = "";
                    searchBox.set("");
                    rebuildAndInvalidate();
                    return true;
                }

                double itemH = CatGui.grid(theme, 28);
                double y = categoryListTop() - categoryScroll;
                double listBottom = categoryListBottom();
                if (clickSidebar(mx, my, y, listBottom, itemH, () -> {
                    page = Page.Pinned;
                    section = "All";
                    clearSearch();
                })) return true;
                y += itemH + CatGui.grid(theme, 4);

                for (Category category : categories) {
                    Category chosen = category;
                    if (clickSidebar(mx, my, y, listBottom, itemH, () -> {
                        selected = chosen;
                        page = Page.Modules;
                        section = "All";
                        clearSearch();
                    })) return true;
                    y += itemH + CatGui.grid(theme, 4);
                }
                for (Tab tab : extraTabs()) {
                    if (y >= categoryListTop() && y + itemH <= listBottom && hit(mx, my, panelX + CatGui.grid(theme, 10), y, sidebarW - CatGui.grid(theme, 20), itemH)) {
                        tab.openScreen(theme);
                        return true;
                    }
                    y += itemH + CatGui.grid(theme, 4);
                }

                double generalY = generalTop();
                Page[] pages = {Page.Friends, Page.Waypoints, Page.Profiles, Page.Theme, Page.Config};
                for (int i = 0; i < pages.length; i++) {
                    if (hit(mx, my, panelX + CatGui.grid(theme, 10), generalY + i * (itemH + CatGui.grid(theme, 4)), sidebarW - CatGui.grid(theme, 20), itemH)) {
                        page = pages[i];
                        rebuildAndInvalidate();
                        return true;
                    }
                }
                if (hit(mx, my, panelX + CatGui.grid(theme, 10), generalY + pages.length * (itemH + CatGui.grid(theme, 4)), sidebarW - CatGui.grid(theme, 20), itemH)) {
                    mc.gui.setScreen(new HudEditorScreen(theme));
                    return true;
                }

                if (page == Page.Modules && filter.isEmpty() && selected != null) {
                    String[] pills = CatGui.sections(selected.name);
                    double px = panelX + sidebarW + CatGui.grid(theme, 16);
                    double py = panelY + headerH();
                    for (String pill : pills) {
                        double pw = theme.textWidth(pill) + CatGui.grid(theme, 16);
                        if (hit(mx, my, px, py, pw, CatGui.grid(theme, 22))) {
                            section = pill;
                            rebuildAndInvalidate();
                            return true;
                        }
                        px += pw + CatGui.grid(theme, 6);
                    }
                }
            }
            return super.onMouseClicked(click, doubled);
        }

        private boolean clickSidebar(double mx, double my, double y, double listBottom, double itemH, Runnable action) {
            if (y >= categoryListTop() && y + itemH <= listBottom && hit(mx, my, panelX + CatGui.grid(theme, 10), y, sidebarW - CatGui.grid(theme, 20), itemH)) {
                action.run();
                return true;
            }
            return false;
        }

        private void clearSearch() {
            filter = "";
            searchBox.set("");
            rebuildAndInvalidate();
        }

        private double generalTop() {
            double row = CatGui.grid(theme, 28) + CatGui.grid(theme, 4);
            return userCardTop() - CatGui.grid(theme, 8) - row * 6;
        }

        @Override
        public boolean onMouseScrolled(double amount) {
            int scale = mc.getWindow().getGuiScale();
            double mx = mc.mouseHandler.getScaledXPos(mc.getWindow()) * scale;
            double my = mc.mouseHandler.getScaledYPos(mc.getWindow()) * scale;
            if (mx >= panelX && mx <= panelX + sidebarW && my >= categoryListTop() && my <= categoryListBottom()) {
                double content = (categories.size() + 1 + extraTabs().size()) * (CatGui.grid(theme, 28) + CatGui.grid(theme, 4));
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
            double speed = CatGui.animSpeed(theme);
            openAnim = Math.clamp(openAnim + delta * 7 * speed, 0, 1);
            blur.draw(renderer, theme, width, height);
            renderer.quad(0, 0, width, height, new Color(12, 8, 6, (int) (90 * openAnim)));

            double scale = 0.96 + 0.04 * openAnim;
            double drawX = panelX + panelW * (1 - scale) / 2.0;
            double drawY = panelY + panelH * (1 - scale) / 2.0 + (1 - openAnim) * theme.scale(10);
            double drawW = panelW * scale;
            double drawH = panelH * scale;

            double radius = CatGui.grid(theme, 16);
            renderer.roundedQuad(drawX + theme.scale(6), drawY + theme.scale(10), drawW, drawH, radius, new Color(0, 0, 0, (int) (70 * openAnim)));
            renderer.roundedQuad(drawX, drawY, drawW, drawH, radius, CatGui.panel(theme, 0));
            renderer.roundedQuad(drawX, drawY, sidebarW, drawH, radius, CatGui.panel(theme, 10));
            renderer.quad(drawX + sidebarW - radius, drawY, radius, drawH, CatGui.panel(theme, 10));
            CatGui.warmBar(renderer, drawX + sidebarW, drawY, drawW - sidebarW, CatGui.grid(theme, 3), theme);
            if (searchBox.isFocused()) {
                renderer.roundedQuad(searchBox.x - 2, searchBox.y - 2, searchBox.width + 4, searchBox.height + 4, CatGui.grid(theme, 6), accent());
            }

            CatGui.logo(renderer, panelX + CatGui.grid(theme, 16), panelY + CatGui.grid(theme, 14), CatGui.grid(theme, 28), accent());
            renderer.text("CatClient", panelX + CatGui.grid(theme, 52), panelY + CatGui.grid(theme, 14), accent(), true);
            renderer.text("v" + MeteorClient.VERSION, panelX + CatGui.grid(theme, 52), panelY + CatGui.grid(theme, 34), muted(), false);

            String player = mc.getUser() != null ? mc.getUser().getName() : "Player";
            renderer.text("Hello, " + player, panelX + sidebarW + CatGui.grid(theme, 16), panelY + CatGui.grid(theme, 18), text(), true);
            String clock = LocalTime.now().format(CLOCK);
            renderer.text(clock, panelX + panelW / 2.0 - theme.textWidth(clock) / 2.0, panelY + CatGui.grid(theme, 20), muted(), false);
            renderer.roundedQuad(panelX + panelW - CatGui.grid(theme, 72), panelY + CatGui.grid(theme, 16), CatGui.grid(theme, 24), CatGui.grid(theme, 24), CatGui.grid(theme, 8), page == Page.Pinned ? accent() : CatGui.panel(theme, 18));
            CatGui.paw(renderer, panelX + panelW - CatGui.grid(theme, 68), panelY + CatGui.grid(theme, 20), CatGui.grid(theme, 16), page == Page.Pinned ? new Color(28, 18, 12) : accent());
            renderer.text("Ctrl+K", searchBox.x + searchBox.width + CatGui.grid(theme, 8), panelY + CatGui.grid(theme, 22), muted(), false);

            renderer.text("MODULES", panelX + CatGui.grid(theme, 16), panelY + CatGui.grid(theme, 72), muted(), false);

            double itemH = CatGui.grid(theme, 28);
            double y = categoryListTop() - categoryScroll;
            double listBottom = categoryListBottom();
            drawSidebarItem(renderer, mouseX, mouseY, y, listBottom, "Pinned", page == Page.Pinned && filter.isEmpty(), null, enabledCount(null, true));
            y += itemH + CatGui.grid(theme, 4);
            for (Category category : categories) {
                boolean active = page == Page.Modules && category == selected && filter.isEmpty();
                drawSidebarItem(renderer, mouseX, mouseY, y, listBottom, category.name, active, null, enabledCount(category, false));
                y += itemH + CatGui.grid(theme, 4);
            }
            for (Tab tab : extraTabs()) {
                drawSidebarItem(renderer, mouseX, mouseY, y, listBottom, tab.name, false, null, -1);
                y += itemH + CatGui.grid(theme, 4);
            }

            renderer.text("GENERAL", panelX + CatGui.grid(theme, 16), generalTop() - CatGui.grid(theme, 18), muted(), false);
            double generalY = generalTop();
            String[] labels = {"Friends", "Waypoints", "Profiles", "Theme", "Config", "HUD Editor"};
            Page[] pages = {Page.Friends, Page.Waypoints, Page.Profiles, Page.Theme, Page.Config, null};
            for (int i = 0; i < labels.length; i++) {
                drawSidebarItem(renderer, mouseX, mouseY, generalY + i * (itemH + CatGui.grid(theme, 4)), panelY + panelH, labels[i], pages[i] != null && page == pages[i], null, -1);
            }

            if (page == Page.Modules && filter.isEmpty() && selected != null) {
                double px = panelX + sidebarW + CatGui.grid(theme, 16);
                double py = panelY + headerH();
                for (String pill : CatGui.sections(selected.name)) {
                    double pw = theme.textWidth(pill) + CatGui.grid(theme, 16);
                    boolean on = pill.equals(section);
                    renderer.roundedQuad(px, py, pw, CatGui.grid(theme, 22), CatGui.grid(theme, 11), on ? accent() : CatGui.panel(theme, 16));
                    renderer.text(pill, px + CatGui.grid(theme, 8), py + CatGui.grid(theme, 4), on ? new Color(28, 18, 12) : text(), false);
                    px += pw + CatGui.grid(theme, 6);
                }
            }

            drawUserCard(renderer);
            int enabled = 0;
            int total = 0;
            for (Module module : Modules.get().getAll()) {
                if (Config.get().hiddenModules.get().contains(module)) continue;
                total++;
                if (module.isActive()) enabled++;
            }
            renderer.text(enabled + " enabled / " + total + " modules", panelX + sidebarW + CatGui.grid(theme, 16), panelY + panelH - CatGui.grid(theme, 20), muted(), false);
            if (!filter.isEmpty()) {
                renderer.text(visible.size() + " matches", panelX + panelW - CatGui.grid(theme, 16) - theme.textWidth(visible.size() + " matches"), panelY + panelH - CatGui.grid(theme, 20), accent(), false);
            }

            if (tooltip != null) {
                tooltipLife = Math.min(1, tooltipLife + delta * 8 * speed);
                double tw = theme.textWidth(tooltip) + CatGui.grid(theme, 16);
                renderer.roundedQuad(mouseX + 12, mouseY + 12, tw, CatGui.grid(theme, 22), CatGui.grid(theme, 6), new Color(20, 16, 12, (int) (220 * tooltipLife)));
                Color tip = text().copy();
            tip.a = (int) (255 * tooltipLife);
            renderer.text(tooltip, mouseX + 20, mouseY + 16, tip, false);
            } else tooltipLife = 0;

            renderToasts(renderer, delta);
        }

        private int enabledCount(Category category, boolean pinned) {
            int count = 0;
            Iterable<Module> modules = pinned ? Modules.get().getAll() : Modules.get().getGroup(category);
            for (Module module : modules) {
                if (pinned && !module.favorite) continue;
                if (module.isActive()) count++;
            }
            return count;
        }

        private void drawSidebarItem(GuiRenderer renderer, double mouseX, double mouseY, double y, double listBottom, String label, boolean active, ItemStack icon, int badge) {
            double itemH = CatGui.grid(theme, 28);
            if (y < categoryListTop() - itemH || y + itemH > listBottom + CatGui.grid(theme, 220)) return;
            if (y + itemH > listBottom && y < categoryListBottom()) return;

            boolean hovered = hit(mouseX, mouseY, panelX + CatGui.grid(theme, 10), y, sidebarW - CatGui.grid(theme, 20), itemH);
            if (active || hovered) {
                renderer.roundedQuad(panelX + CatGui.grid(theme, 10), y, sidebarW - CatGui.grid(theme, 20), itemH, CatGui.grid(theme, 8),
                    active ? accent() : CatGui.panel(theme, 22));
            }
            if (active) CatGui.paw(renderer, panelX + CatGui.grid(theme, 12), y + CatGui.grid(theme, 8), CatGui.grid(theme, 12), new Color(28, 18, 12));

            double textX = panelX + CatGui.grid(theme, 28);
            CatGui.mark(renderer, panelX + CatGui.grid(theme, 26), y + CatGui.grid(theme, 6), CatGui.grid(theme, 16), label, active ? new Color(28, 18, 12) : accent());
            textX = panelX + CatGui.grid(theme, 48);
            renderer.text(label, textX, y + CatGui.grid(theme, 7), active ? new Color(28, 18, 12) : text(), false);
            if (badge >= 0) {
                String text = Integer.toString(badge);
                double bw = theme.textWidth(text) + CatGui.grid(theme, 10);
                double bx = panelX + sidebarW - CatGui.grid(theme, 18) - bw;
                renderer.roundedQuad(bx, y + CatGui.grid(theme, 6), bw, CatGui.grid(theme, 16), CatGui.grid(theme, 8), active ? new Color(28, 18, 12, 80) : accent());
                renderer.text(text, bx + CatGui.grid(theme, 5), y + CatGui.grid(theme, 7), active ? new Color(28, 18, 12) : new Color(28, 18, 12), false);
            }
        }

        private void drawUserCard(GuiRenderer renderer) {
            double y = userCardTop();
            renderer.roundedQuad(panelX + CatGui.grid(theme, 10), y, sidebarW - CatGui.grid(theme, 20), CatGui.grid(theme, 44), CatGui.grid(theme, 10), CatGui.panel(theme, 18));
            PlayerHeadTexture texture = head != null ? head : PlayerHeadUtils.STEVE_HEAD;
            if (texture != null) renderer.texture(panelX + CatGui.grid(theme, 18), y + CatGui.grid(theme, 8), CatGui.grid(theme, 28), CatGui.grid(theme, 28), texture.needsRotate() ? 90 : 0, texture);
            String name = mc.getUser() != null ? mc.getUser().getName() : "Player";
            renderer.text(name, panelX + CatGui.grid(theme, 54), y + CatGui.grid(theme, 8), text(), false);
            renderer.text("CatClient", panelX + CatGui.grid(theme, 54), y + CatGui.grid(theme, 24), muted(), false);
        }

        private void renderToasts(GuiRenderer renderer, double delta) {
            double y = CatGui.grid(theme, 16);
            for (int i = toasts.size() - 1; i >= 0; i--) {
                Toast toast = toasts.get(i);
                toast.life -= delta;
                if (toast.life <= 0) {
                    toasts.remove(i);
                    continue;
                }
                double w = theme.textWidth(toast.text) + CatGui.grid(theme, 24);
                double x = width - w - CatGui.grid(theme, 16);
                renderer.roundedQuad(x, y, w, CatGui.grid(theme, 26), CatGui.grid(theme, 8), CatGui.panel(theme, 8));
                renderer.quad(x, y + CatGui.grid(theme, 6), CatGui.grid(theme, 3), CatGui.grid(theme, 14), accent());
                renderer.text(toast.text, x + CatGui.grid(theme, 12), y + CatGui.grid(theme, 6), text(), false);
                y += CatGui.grid(theme, 32);
            }
        }
    }

    private static class Toast {
        private final String text;
        private double life = 2.2;
        private Toast(String text) { this.text = text; }
    }

    private class WModuleGrid extends WContainer {
        @Override
        protected void onCalculateSize() {
            double gap = CatGui.grid(theme, 8);
            double colW = Math.max(theme.scale(240), (width > 0 ? width : theme.scale(700)) / 2.0 - gap);
            double rowH = CatGui.grid(theme, 64);
            int rows = (cells.size() + 1) / 2;
            width = colW * 2 + gap;
            height = Math.max(rowH, rows * (rowH + gap));
        }

        @Override
        protected void onCalculateWidgetPositions() {
            double gap = CatGui.grid(theme, 8);
            double colW = (width - gap) / 2.0;
            double rowH = CatGui.grid(theme, 64);
            for (int i = 0; i < cells.size(); i++) {
                Cell<?> cell = cells.get(i);
                cell.x = x + (i % 2) * (colW + gap);
                cell.y = y + (i / 2) * (rowH + gap);
                cell.width = colW;
                cell.height = rowH;
                cell.alignWidget();
            }
        }
    }

    private class WModuleCard extends WPressable {
        private final Module module;
        private final int index;
        private double hoverAnim;
        private double enabledAnim;
        private double bindX, bindY, bindW, bindH;
        private double infoX, infoY, infoS;

        WModuleCard(Module module, int index) {
            this.module = module;
            this.index = index;
            this.enabledAnim = module.isActive() ? 1 : 0;
        }

        @Override
        protected void onCalculateSize() {
            width = theme.scale(280);
            height = CatGui.grid(theme, 64);
        }

        @Override
        public boolean onMouseReleased(MouseButtonEvent click) {
            if (pressed && click.button() == MOUSE_BUTTON_LEFT
                && click.x() >= bindX && click.x() <= bindX + bindW
                && click.y() >= bindY && click.y() <= bindY + bindH) {
                if (rootWidget != null) rootWidget.binding = module;
                pressed = false;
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
            double speed = CatGui.animSpeed(theme);
            hoverAnim = Math.clamp(hoverAnim + delta * 10 * speed * (mouseOver ? 1 : -1), 0, 1);
            enabledAnim = Math.clamp(enabledAnim + delta * 10 * speed * (module.isActive() ? 1 : -1), 0, 1);

            double lift = hoverAnim * theme.scale(2);
            Color bg = CatGui.panel(theme, pressed ? 4 : 14 + (int) (10 * hoverAnim));
            renderer.roundedQuad(x, y - lift, width, height, CatGui.grid(theme, 14), bg);

            if (enabledAnim > 0) {
                Color glow = accent().copy();
                glow.a = (int) (36 + 50 * enabledAnim);
                renderer.roundedQuad(x, y - lift, width, height, CatGui.grid(theme, 12), glow);
            }
            if (rootWidget != null && rootWidget.navIndex == index) {
                renderer.roundedQuad(x, y - lift, width, height, CatGui.grid(theme, 12), new Color(255, 255, 255, 18));
            }

            double textMax = width - CatGui.grid(theme, 72);
            drawTitle(renderer, clip(module.title, textMax), x + CatGui.grid(theme, 14), y - lift + CatGui.grid(theme, 10));

            infoS = CatGui.grid(theme, 14);
            infoX = x + CatGui.grid(theme, 16) + theme.textWidth(clip(module.title, textMax));
            infoY = y - lift + CatGui.grid(theme, 10);
            renderer.roundedQuad(infoX, infoY, infoS, infoS, infoS / 2, CatGui.panel(theme, 28));
            renderer.text("i", infoX + CatGui.grid(theme, 4), infoY, muted(), false);
            if (mouseX >= infoX && mouseX <= infoX + infoS && mouseY >= infoY && mouseY <= infoY + infoS && rootWidget != null) {
                rootWidget.tooltip = module.description;
            }

            if (CatGui.risky(module)) {
                renderer.roundedQuad(infoX + infoS + CatGui.grid(theme, 4), infoY + CatGui.grid(theme, 3), CatGui.grid(theme, 8), CatGui.grid(theme, 8), CatGui.grid(theme, 4), CatGui.RISK);
            }

            String bind = module.keybind.isSet() ? module.keybind.toString() : "none";
            String line = rootWidget != null && rootWidget.binding == module ? "KeyBind: ..." : "KeyBind: " + bind;
            bindX = x + CatGui.grid(theme, 14);
            bindY = y - lift + CatGui.grid(theme, 34);
            bindW = theme.textWidth(line);
            bindH = CatGui.grid(theme, 16);
            renderer.text(line, bindX, bindY, muted(), false);

            double toggleW = CatGui.grid(theme, 32);
            double toggleH = CatGui.grid(theme, 16);
            double toggleX = x + width - CatGui.grid(theme, 12) - toggleW;
            double toggleY = y - lift + CatGui.grid(theme, 12);
            renderer.roundedQuad(toggleX, toggleY, toggleW, toggleH, toggleH / 2, module.isActive() ? accent() : new Color(58, 50, 44));
            double knob = toggleH - CatGui.grid(theme, 4);
            double knobX = toggleX + CatGui.grid(theme, 2) + (toggleW - knob - CatGui.grid(theme, 4)) * enabledAnim;
            renderer.roundedQuad(knobX, toggleY + CatGui.grid(theme, 2), knob, knob, knob / 2, text());
        }

        private void drawTitle(GuiRenderer renderer, String title, double x, double y) {
            String filter = rootWidget != null ? rootWidget.filter : "";
            Color base = module.isActive() ? accent() : text();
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
            String match = title.substring(at, at + filter.length());
            String after = title.substring(at + filter.length());
            renderer.text(before, x, y, base, false);
            double mid = x + theme.textWidth(before);
            renderer.text(match, mid, y, accent(), true);
            renderer.text(after, mid + theme.textWidth(match), y, base, false);
        }

        private String clip(String text, double maxWidth) {
            if (theme.textWidth(text) <= maxWidth) return text;
            String clipped = text;
            while (clipped.length() > 1 && theme.textWidth(clipped + "...") > maxWidth) clipped = clipped.substring(0, clipped.length() - 1);
            return clipped + "...";
        }
    }
}
