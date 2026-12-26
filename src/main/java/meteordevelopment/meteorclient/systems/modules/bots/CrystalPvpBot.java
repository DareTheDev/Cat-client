/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.bots;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.combat.AutoArmor;
import meteordevelopment.meteorclient.systems.modules.combat.AutoTotem;
import meteordevelopment.meteorclient.systems.modules.combat.CrystalAura;
import meteordevelopment.meteorclient.systems.modules.combat.Surround;
import meteordevelopment.orbit.EventHandler;

public class CrystalPvpBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> totem = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-totem")
        .description("Keep a totem in the offhand during the fight.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> armor = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-armor")
        .description("Replace broken armor during the fight.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> surround = sgGeneral.add(new BoolSetting.Builder()
        .name("surround")
        .description("Surround yourself with obsidian while fighting.")
        .defaultValue(false)
        .build()
    );

    public CrystalPvpBot() {
        super(Categories.Bots, "crystal-pvp-bot", "Plays crystal PvP by running Crystal Aura with totem and armor handling.");
    }

    @Override
    public void onActivate() {
        BotSupport.enable(CrystalAura.class);
        if (totem.get()) BotSupport.enable(AutoTotem.class);
        if (armor.get()) BotSupport.enable(AutoArmor.class);
        if (surround.get()) BotSupport.enable(Surround.class);
    }

    @Override
    public void onDeactivate() {
        BotSupport.disable(CrystalAura.class);
        if (totem.get()) BotSupport.disable(AutoTotem.class);
        if (armor.get()) BotSupport.disable(AutoArmor.class);
        if (surround.get()) BotSupport.disable(Surround.class);
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (totem.get()) BotSupport.enable(AutoTotem.class);
        if (armor.get()) BotSupport.enable(AutoArmor.class);
        BotSupport.enable(CrystalAura.class);
    }
}
