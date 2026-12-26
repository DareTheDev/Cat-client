/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.render;

import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.bots.BotSupport;

public class PlayerESP extends Module {
    public PlayerESP() {
        super(Categories.Render, "player-esp", "Highlights players using Meteor ESP.");
    }

    @Override
    public void onActivate() {
        BotSupport.enable(this, ESP.class);
    }

    @Override
    public void onDeactivate() {
        BotSupport.releaseAll(this);
    }
}
