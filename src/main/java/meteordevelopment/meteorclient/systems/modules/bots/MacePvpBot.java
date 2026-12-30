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
import meteordevelopment.meteorclient.systems.modules.combat.AutoTotem;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

public class MacePvpBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range")
        .description("Target range.")
        .defaultValue(5)
        .min(1)
        .sliderMax(8)
        .build()
    );

    public MacePvpBot() {
        super(Categories.Bots, "mace-pvp-bot", "Mace PvP helper that jumps for smash attacks and keeps a totem ready.");
    }

    @Override
    public void onActivate() {
        BotSupport.enable(this, AutoTotem.class);
    }

    @Override
    public void onDeactivate() {
        BotSupport.releaseAll(this);
        releaseMovement();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (!BotSupport.hold(Items.MACE)) {
            releaseMovement();
            return;
        }

        Player target = BotSupport.nearestEnemy(range.get() + 3);
        if (target == null) {
            releaseMovement();
            return;
        }

        BotSupport.lookAt(target);
        mc.options.keyUp.setDown(PlayerUtils.distanceTo(target) > 2.2);

        if (mc.player.onGround() && PlayerUtils.distanceTo(target) < range.get() + 1) {
            mc.player.jumpFromGround();
        }

        boolean falling = !mc.player.onGround() && mc.player.getDeltaMovement().y < 0;
        if (falling && PlayerUtils.distanceTo(target) <= range.get() && mc.player.getAttackStrengthScale(0.5f) > 0.9f) {
            mc.gameMode.attack(mc.player, target);
            mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false);
        }
    }

    private void releaseMovement() {
        mc.options.keyJump.setDown(false);
        mc.options.keyUp.setDown(false);
    }
}
