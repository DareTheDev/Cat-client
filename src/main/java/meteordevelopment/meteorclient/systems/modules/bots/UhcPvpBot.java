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
import meteordevelopment.meteorclient.systems.modules.combat.AutoWeb;
import meteordevelopment.meteorclient.systems.modules.combat.BowAimbot;
import meteordevelopment.meteorclient.systems.modules.combat.KillAura;
import meteordevelopment.meteorclient.systems.modules.player.AutoEat;
import meteordevelopment.meteorclient.systems.modules.player.AutoGap;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.item.Items;

public class UhcPvpBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> heal = sgGeneral.add(new BoolSetting.Builder()
        .name("heal")
        .description("Eat food or golden apples when hurt.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> bows = sgGeneral.add(new BoolSetting.Builder()
        .name("bows")
        .description("Use Bow Aimbot while holding a bow.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> traps = sgGeneral.add(new BoolSetting.Builder()
        .name("traps")
        .description("Place webs on nearby enemies.")
        .defaultValue(true)
        .build()
    );

    public UhcPvpBot() {
        super(Categories.Bots, "uhc-pvp-bot", "UHC-style PvP helper with healing, bows, and simple web traps.");
    }

    @Override
    public void onActivate() {
        BotSupport.enable(this, KillAura.class);
        if (heal.get()) {
            BotSupport.enable(this, AutoEat.class);
            BotSupport.enable(this, AutoGap.class);
        }
        if (traps.get()) BotSupport.enable(this, AutoWeb.class);
    }

    @Override
    public void onDeactivate() {
        BotSupport.disable(this, AutoEat.class);
        BotSupport.disable(this, AutoGap.class);
        BotSupport.releaseAll(this);
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (heal.get()) {
            BotSupport.enable(this, AutoEat.class);
            BotSupport.enable(this, AutoGap.class);
        } else {
            BotSupport.disable(this, AutoEat.class);
            BotSupport.disable(this, AutoGap.class);
        }
        if (traps.get()) BotSupport.enable(this, AutoWeb.class);
        else BotSupport.disable(this, AutoWeb.class);

        if (bows.get() && (mc.player.getMainHandItem().is(Items.BOW) || mc.player.getMainHandItem().is(Items.CROSSBOW))) {
            BotSupport.disable(this, KillAura.class);
            BotSupport.enable(this, BowAimbot.class);
        } else {
            BotSupport.disable(this, BowAimbot.class);
            AutoEat eat = meteordevelopment.meteorclient.systems.modules.Modules.get().get(AutoEat.class);
            AutoGap gap = meteordevelopment.meteorclient.systems.modules.Modules.get().get(AutoGap.class);
            if ((eat == null || !eat.eating) && (gap == null || !gap.isEating())) BotSupport.enable(this, KillAura.class);
        }
    }
}
