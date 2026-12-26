/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.bots;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.combat.Criticals;
import meteordevelopment.meteorclient.systems.modules.combat.KillAura;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

public class SwordPvpBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range")
        .description("Target range.")
        .defaultValue(4.5)
        .min(1)
        .sliderMax(6)
        .build()
    );

    private final Setting<Boolean> wTap = sgGeneral.add(new BoolSetting.Builder()
        .name("w-tap")
        .description("Briefly release forward after a hit to reset sprint.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> strafe = sgGeneral.add(new BoolSetting.Builder()
        .name("strafe")
        .description("Strafe around the target.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> crits = sgGeneral.add(new BoolSetting.Builder()
        .name("criticals")
        .description("Enable Meteor Criticals while the bot is active.")
        .defaultValue(true)
        .build()
    );

    private int tapTimer;
    private int strafeTimer;
    private boolean strafeLeft = true;

    public SwordPvpBot() {
        super(Categories.Bots, "sword-pvp-bot", "Sword PvP helper with Kill Aura, W-taps, strafing, and criticals.");
    }

    @Override
    public void onActivate() {
        BotSupport.enable(KillAura.class);
        if (crits.get()) BotSupport.enable(Criticals.class);
        tapTimer = 0;
        strafeTimer = 0;
    }

    @Override
    public void onDeactivate() {
        BotSupport.disable(KillAura.class);
        if (crits.get()) BotSupport.disable(Criticals.class);
        mc.options.keyUp.setDown(false);
        mc.options.keyLeft.setDown(false);
        mc.options.keyRight.setDown(false);
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        BotSupport.holdAny(Items.DIAMOND_SWORD, Items.NETHERITE_SWORD, Items.IRON_SWORD);
        Player target = BotSupport.nearestEnemy(range.get() + 2);
        if (target == null) return;

        BotSupport.lookAt(target);
        mc.options.keyUp.setDown(PlayerUtils.distanceTo(target) > 2.4);

        if (strafe.get()) {
            strafeTimer++;
            if (strafeTimer > 8) {
                strafeLeft = !strafeLeft;
                strafeTimer = 0;
            }
            mc.options.keyLeft.setDown(strafeLeft);
            mc.options.keyRight.setDown(!strafeLeft);
        }

        if (wTap.get() && mc.player.getAttackStrengthScale(0.5f) > 0.9f && PlayerUtils.distanceTo(target) <= range.get()) {
            tapTimer = 2;
        }
        if (tapTimer > 0) {
            mc.options.keyUp.setDown(false);
            tapTimer--;
            if (tapTimer == 0) mc.player.setSprinting(true);
        }
    }
}
