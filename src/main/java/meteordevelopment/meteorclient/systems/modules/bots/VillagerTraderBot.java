/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.bots;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.EntityHitResult;

public class VillagerTraderBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range")
        .description("Search range for villagers.")
        .defaultValue(16)
        .min(4)
        .sliderMax(32)
        .build()
    );

    private Villager target;
    private int interactTimer;

    public VillagerTraderBot() {
        super(Categories.Bots, "villager-trader", "Walks to the nearest villager and opens the trading screen.");
    }

    @Override
    public void onDeactivate() {
        BotSupport.stopPath(this);
        target = null;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (target == null || !target.isAlive() || target.isBaby()) target = findVillager();
        if (target == null) return;

        if (PlayerUtils.distanceTo(target) > 3.2) {
            BotSupport.pathTo(this, target.blockPosition());
            return;
        }

        BotSupport.stopPath(this);
        BotSupport.lookAt(target);
        if (interactTimer++ % 15 != 0) return;
        mc.gameMode.interact(mc.player, target, new EntityHitResult(target), InteractionHand.MAIN_HAND);
    }

    private Villager findVillager() {
        Villager best = null;
        double bestDist = range.get();
        for (var entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof Villager villager) || !villager.isAlive() || villager.isBaby()) continue;
            double dist = PlayerUtils.distanceTo(villager);
            if (dist < bestDist) {
                bestDist = dist;
                best = villager;
            }
        }
        return best;
    }
}
