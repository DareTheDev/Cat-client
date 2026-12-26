/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.bots.BotSupport;

public class AutoCrystal extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> pauseOnEat = sgGeneral.add(new BoolSetting.Builder()
        .name("pause-on-eat")
        .description("Pause Crystal Aura while eating.")
        .defaultValue(true)
        .build()
    );

    public AutoCrystal() {
        super(Categories.Combat, "auto-crystal", "Crystal PvP helper that runs Meteor Crystal Aura for place/break with its range and delay settings.");
    }

    @Override
    public void onActivate() {
        BotSupport.enable(this, CrystalAura.class);
    }

    @Override
    public void onDeactivate() {
        BotSupport.releaseAll(this);
    }

    public boolean shouldPauseOnEat() {
        return isActive() && pauseOnEat.get() && mc.player.isUsingItem();
    }
}
