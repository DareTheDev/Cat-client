/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.bots.BotSupport;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

public class AimAssist extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range")
        .description("Maximum distance to assist aim.")
        .defaultValue(4.5)
        .min(1)
        .sliderMax(8)
        .build()
    );

    private final Setting<Double> fov = sgGeneral.add(new DoubleSetting.Builder()
        .name("fov")
        .description("Only assist when the target is inside this field of view.")
        .defaultValue(80)
        .range(10, 180)
        .sliderMax(180)
        .build()
    );

    private final Setting<Double> speed = sgGeneral.add(new DoubleSetting.Builder()
        .name("speed")
        .description("How quickly the camera turns toward the target.")
        .defaultValue(0.25)
        .range(0.05, 1)
        .sliderMax(1)
        .build()
    );

    public AimAssist() {
        super(Categories.Combat, "aim-assist", "Gently turns your view toward the nearest enemy player.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        Player target = BotSupport.nearestEnemy(range.get());
        if (target == null) return;

        float yaw = (float) Rotations.getYaw(target);
        float pitch = (float) Rotations.getPitch(target);
        float yawDiff = Mth.wrapDegrees(yaw - mc.player.getYRot());
        if (Math.abs(yawDiff) > fov.get() / 2) return;

        mc.player.setYRot(mc.player.getYRot() + yawDiff * speed.get().floatValue());
        mc.player.setXRot(mc.player.getXRot() + (pitch - mc.player.getXRot()) * speed.get().floatValue());
    }
}
