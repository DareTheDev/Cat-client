/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.bots.BotSupport;

public class SafeAnchor extends Module {
    public SafeAnchor() {
        super(Categories.Combat, "safe-anchor", "Respawn anchor PvP helper that runs Meteor Anchor Aura.");
    }

    @Override
    public void onActivate() {
        BotSupport.enable(this, AnchorAura.class);
    }

    @Override
    public void onDeactivate() {
        BotSupport.releaseAll(this);
    }
}
