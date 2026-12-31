/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.screens;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.FilterMode;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.renderer.Texture;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Locale;

import static meteordevelopment.meteorclient.MeteorClient.mc;

final class CatGui {
    static final Color RISK = new Color(232, 72, 72);

    private CatGui() {
    }

    static MeteorGuiTheme meteor(GuiTheme theme) {
        return theme instanceof MeteorGuiTheme meteor ? meteor : null;
    }

    static Color accent(GuiTheme theme) {
        MeteorGuiTheme meteor = meteor(theme);
        return meteor != null ? meteor.accentColor.get() : new Color(232, 160, 74);
    }

    static Color accentWarm(GuiTheme theme) {
        Color accent = accent(theme);
        return new Color(Math.min(255, accent.r + 28), Math.min(255, accent.g + 18), Math.max(0, accent.b - 8), accent.a);
    }

    static int opacity(GuiTheme theme) {
        MeteorGuiTheme meteor = meteor(theme);
        return meteor != null ? meteor.guiOpacity.get() : 196;
    }

    static int blur(GuiTheme theme) {
        MeteorGuiTheme meteor = meteor(theme);
        return meteor != null ? meteor.guiBlur.get() : 8;
    }

    static double animSpeed(GuiTheme theme) {
        MeteorGuiTheme meteor = meteor(theme);
        return meteor != null ? meteor.guiAnimationSpeed.get() : 1;
    }

    static boolean compact(GuiTheme theme) {
        MeteorGuiTheme meteor = meteor(theme);
        return meteor != null && meteor.guiCompact.get();
    }

    static double grid(GuiTheme theme, double units) {
        return theme.scale(compact(theme) ? units * 0.85 : units);
    }

    static Color panel(GuiTheme theme, int lift) {
        int alpha = Math.min(255, opacity(theme) + lift);
        return new Color(28 + lift, 22 + lift / 2, 18 + lift / 3, alpha);
    }

    static boolean risky(Module module) {
        String name = module.name.toLowerCase(Locale.ROOT);
        return name.contains("reach") || name.contains("hitbox") || name.contains("critical")
            || name.contains("kill-aura") || name.contains("killaura") || name.contains("crystal")
            || name.contains("anchor") || name.contains("surround") || name.contains("scaffold")
            || name.contains("flight") || name.contains("timer") || name.contains("blink")
            || name.contains("phase") || name.contains("burrow");
    }

    static String section(String category, Module module) {
        String name = (module.name + " " + module.title).toLowerCase(Locale.ROOT);
        return switch (category) {
            case "Combat" -> {
                if (contains(name, "aim", "silent", "rotation")) yield "Aim";
                if (contains(name, "crystal")) yield "Crystals";
                if (contains(name, "anchor")) yield "Anchors";
                if (contains(name, "mace", "spear")) yield "Mace & Spear";
                if (contains(name, "pearl")) yield "Pearls";
                if (contains(name, "totem", "offhand")) yield "Totems";
                if (contains(name, "hit", "aura", "critical", "reach", "knockback", "shield", "sword", "trigger")) yield "Hits";
                yield "Practice";
            }
            case "Movement" -> contains(name, "elytra", "fly", "flight", "boat") ? "Flying" : "On Foot";
            case "Render" -> {
                if (contains(name, "esp", "nametag", "name-tag", "tracer", "chams", "storage", "hole")) yield "ESP & Name Tags";
                if (contains(name, "hud", "crosshair", "overlay")) yield "HUD & Crosshair";
                yield "World";
            }
            case "World" -> {
                if (contains(name, "chunk", "donut", "base", "finder")) yield "DonutSMP";
                yield "World";
            }
            case "Bots" -> "Bots";
            case "Player" -> contains(name, "eat", "gap", "armor", "tool", "inventory") ? "Inventory" : "Player";
            default -> category;
        };
    }

    static String[] sections(String category) {
        return switch (category) {
            case "Combat" -> new String[] {"All", "Aim", "Hits", "Crystals", "Anchors", "Mace & Spear", "Pearls", "Totems", "Practice"};
            case "Movement" -> new String[] {"All", "On Foot", "Flying"};
            case "Render" -> new String[] {"All", "ESP & Name Tags", "HUD & Crosshair", "World"};
            case "World" -> new String[] {"All", "DonutSMP", "World"};
            case "Player" -> new String[] {"All", "Inventory", "Player"};
            default -> new String[] {"All"};
        };
    }

    static boolean matches(Module module, String filter) {
        if (filter == null || filter.isEmpty()) return true;
        String needle = filter.toLowerCase(Locale.ROOT);
        return module.title.toLowerCase(Locale.ROOT).contains(needle)
            || module.name.toLowerCase(Locale.ROOT).contains(needle)
            || module.description.toLowerCase(Locale.ROOT).contains(needle);
    }

    static void logo(GuiRenderer renderer, double x, double y, double size, Color accent) {
        renderer.roundedQuad(x, y + size * 0.28, size, size * 0.72, size * 0.22, accent);
        renderer.quad(x + size * 0.08, y, size * 0.28, size * 0.38, accent);
        renderer.quad(x + size * 0.64, y, size * 0.28, size * 0.38, accent);
        renderer.quad(x + size * 0.28, y + size * 0.52, size * 0.12, size * 0.12, new Color(28, 18, 12));
        renderer.quad(x + size * 0.60, y + size * 0.52, size * 0.12, size * 0.12, new Color(28, 18, 12));
    }

    static void paw(GuiRenderer renderer, double x, double y, double size, Color color) {
        renderer.roundedQuad(x + size * 0.25, y + size * 0.38, size * 0.5, size * 0.42, size * 0.18, color);
        renderer.roundedQuad(x, y + size * 0.12, size * 0.22, size * 0.22, size * 0.11, color);
        renderer.roundedQuad(x + size * 0.28, y, size * 0.22, size * 0.22, size * 0.11, color);
        renderer.roundedQuad(x + size * 0.54, y + size * 0.12, size * 0.22, size * 0.22, size * 0.11, color);
    }

    static void applyPreset(GuiTheme theme, SettingColor color) {
        MeteorGuiTheme meteor = meteor(theme);
        if (meteor == null) return;
        meteor.accentColor.set(color);
        meteor.checkboxColor.set(new SettingColor(color));
    }

    private static boolean contains(String text, String... parts) {
        for (String part : parts) if (text.contains(part)) return true;
        return false;
    }

    static void warmBar(GuiRenderer renderer, double x, double y, double w, double h, GuiTheme theme) {
        Color left = accent(theme);
        Color right = accentWarm(theme);
        left = left.copy();
        right = right.copy();
        left.a = 180;
        right.a = 40;
        renderer.quad(x, y, w, h, left, right);
    }

    static void mark(GuiRenderer renderer, double x, double y, double size, String kind, Color color) {
        double r = size * 0.22;
        renderer.roundedQuad(x, y, size, size, r, color);
        Color ink = new Color(28, 18, 12, color.a);
        switch (kind) {
            case "Combat" -> {
                renderer.quad(x + size * 0.46, y + size * 0.18, size * 0.10, size * 0.64, ink);
                renderer.quad(x + size * 0.22, y + size * 0.42, size * 0.56, size * 0.10, ink);
            }
            case "Movement" -> renderer.quad(x + size * 0.28, y + size * 0.28, size * 0.44, size * 0.44, ink);
            case "Render" -> renderer.roundedQuad(x + size * 0.28, y + size * 0.28, size * 0.44, size * 0.44, size * 0.22, ink);
            case "Player" -> renderer.roundedQuad(x + size * 0.32, y + size * 0.22, size * 0.36, size * 0.36, size * 0.18, ink);
            case "World" -> renderer.quad(x + size * 0.22, y + size * 0.48, size * 0.56, size * 0.22, ink);
            case "Bots" -> paw(renderer, x + size * 0.18, y + size * 0.18, size * 0.64, ink);
            case "Pinned" -> paw(renderer, x + size * 0.16, y + size * 0.16, size * 0.68, ink);
            default -> renderer.quad(x + size * 0.30, y + size * 0.30, size * 0.40, size * 0.40, ink);
        }
    }

    static final class Blur {
        private Integer previousBlur;

        void beginFrame(GuiGraphicsExtractor graphics, GuiTheme theme) {
            if (mc.level == null || mc.options == null) return;
            int strength = blur(theme);
            if (strength <= 0) {
                restore();
                return;
            }
            var option = mc.options.menuBackgroundBlurriness();
            if (previousBlur == null) previousBlur = option.get();
            option.set(Math.clamp(strength, 1, 10));
            graphics.blurBeforeThisStratum();
            graphics.nextStratum();
        }

        void draw(GuiRenderer renderer, GuiTheme theme, double screenW, double screenH) {
        }

        void invalidate() {
            restore();
        }

        private void restore() {
            if (previousBlur == null || mc.options == null) return;
            mc.options.menuBackgroundBlurriness().set(previousBlur);
            previousBlur = null;
        }
    }
}
