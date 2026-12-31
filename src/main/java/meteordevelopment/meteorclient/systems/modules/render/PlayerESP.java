/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.render;

import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.bots.BotSupport;

public class PlayerESP extends Module {
    private boolean addedPlayer;
    private java.util.Set<?> modifiedEntities;

    public PlayerESP() {
        super(Categories.Render, "player-esp", "Highlights players using Meteor ESP.");
    }

    @Override
    public void onActivate() {
        ESP esp = meteordevelopment.meteorclient.systems.modules.Modules.get().get(ESP.class);
        addedPlayer = false;
        if (esp != null) {
            var entities = esp.settings.get("entities");
            if (entities != null && entities.get() instanceof java.util.Set<?> set) {
                @SuppressWarnings("unchecked")
                java.util.Set<net.minecraft.world.entity.EntityType<?>> types = (java.util.Set<net.minecraft.world.entity.EntityType<?>>) set;
                if (!types.contains(net.minecraft.world.entity.EntityTypes.PLAYER)) {
                    types.add(net.minecraft.world.entity.EntityTypes.PLAYER);
                    addedPlayer = true;
                    modifiedEntities = types;
                }
            }
        }
        BotSupport.enable(this, ESP.class);
    }

    @Override
    public void onDeactivate() {
        if (addedPlayer) {
            ESP esp = meteordevelopment.meteorclient.systems.modules.Modules.get().get(ESP.class);
            if (esp != null) {
                var entities = esp.settings.get("entities");
                if (entities != null && entities.get() == modifiedEntities) {
                    modifiedEntities.remove(net.minecraft.world.entity.EntityTypes.PLAYER);
                }
                modifiedEntities = null;
            }
            addedPlayer = false;
        }
        BotSupport.releaseAll(this);
    }
}
