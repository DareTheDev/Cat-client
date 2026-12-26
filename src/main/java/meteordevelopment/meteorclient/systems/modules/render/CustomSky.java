/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.render;

import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.bots.BotSupport;
import meteordevelopment.meteorclient.systems.modules.world.Ambience;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;

public class CustomSky extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<SettingColor> color = sgGeneral.add(new ColorSetting.Builder()
        .name("color")
        .description("Sky color.")
        .defaultValue(new SettingColor(232, 160, 74))
        .onChanged(this::applyColor)
        .build()
    );

    public CustomSky() {
        super(Categories.Render, "custom-sky", "Recolors the sky using Meteor Ambience.");
    }

    @Override
    public void onActivate() {
        Ambience ambience = Modules.get().get(Ambience.class);
        ambience.customSkyColor.set(true);
        Modules.get().get(Ambience.class).overworldSkyColor.set(color.get());
        BotSupport.enable(this, Ambience.class);
    }

    @Override
    public void onDeactivate() {
        BotSupport.releaseAll(this);
    }

    private void applyColor(SettingColor value) {
        if (!isActive()) return;
        Modules.get().get(Ambience.class).overworldSkyColor.set(value);
    }
}
