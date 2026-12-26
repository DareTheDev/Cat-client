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
        BotSupport.enable(KillAura.class);
        BotSupport.enable(AutoTotem.class);
        BotSupport.enable(AutoArmor.class);
        BotSupport.enable(AutoEat.class);
    }

    @Override
    public void onDeactivate() {
        BotSupport.disable(KillAura.class);
        BotSupport.disable(AutoTotem.class);
        BotSupport.disable(AutoArmor.class);
        BotSupport.disable(AutoEat.class);
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        BotSupport.enable(KillAura.class);
        BotSupport.enable(AutoTotem.class);
    }
}
