/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.render;

import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.bots.BotSupport;

public class PearlPrediction extends Module {
    public PearlPrediction() {
        super(Categories.Render, "pearl-prediction", "Shows ender pearl trajectories using Meteor Trajectories.");
    }

    @Override
    public void onActivate() {
        BotSupport.enable(this, Trajectories.class);
    }

    @Override
    public void onDeactivate() {
        BotSupport.releaseAll(this);
    }
}
