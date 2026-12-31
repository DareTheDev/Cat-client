/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.bots;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.combat.AutoArmor;
import meteordevelopment.meteorclient.systems.modules.combat.AutoTotem;
import meteordevelopment.meteorclient.systems.modules.combat.KillAura;
import meteordevelopment.meteorclient.systems.modules.player.AutoEat;
import meteordevelopment.orbit.EventHandler;

public class SmpPvpBot extends Module {
    public SmpPvpBot() {
        super(Categories.Bots, "smp-pvp-bot", "SMP PvP helper with Kill Aura, totems, armor, and eating.");
    }

    @Override
    public void onActivate() {
        BotSupport.enable(this, KillAura.class);
        BotSupport.enable(this, AutoTotem.class);
        BotSupport.enable(this, AutoArmor.class);
        BotSupport.enable(this, AutoEat.class);
    }

    @Override
    public void onDeactivate() {
        BotSupport.disable(this, AutoEat.class);
        BotSupport.releaseAll(this);
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        AutoEat eat = meteordevelopment.meteorclient.systems.modules.Modules.get().get(AutoEat.class);
        var gap = meteordevelopment.meteorclient.systems.modules.Modules.get().get(meteordevelopment.meteorclient.systems.modules.player.AutoGap.class);
        if ((eat == null || !eat.eating) && (gap == null || !gap.isEating())) BotSupport.enable(this, KillAura.class);
        BotSupport.enable(this, AutoTotem.class);
    }
}
