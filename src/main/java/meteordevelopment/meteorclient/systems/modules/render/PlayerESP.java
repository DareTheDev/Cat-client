/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.render;

import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;

public class PlayerESP extends Module {
    public PlayerESP() {
        super(Categories.Render, "player-esp", "Highlights players using Meteor ESP.");
    }

    @Override
    public void onActivate() {
        Modules.get().get(ESP.class).enable();
    }

    @Override
    public void onDeactivate() {
        Modules.get().get(ESP.class).disable();
    }
}
