/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.bots;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.movement.elytrafly.ElytraFly;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class ElytraPilotBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<BlockPos> target = sgGeneral.add(new BlockPosSetting.Builder()
        .name("target")
        .description("Coordinates to fly to.")
        .defaultValue(BlockPos.ZERO)
        .build()
    );

    private final Setting<Boolean> fireworks = sgGeneral.add(new BoolSetting.Builder()
        .name("fireworks")
        .description("Use firework rockets while flying.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> arrive = sgGeneral.add(new DoubleSetting.Builder()
        .name("arrive-distance")
        .description("Stop when this close to the target.")
        .defaultValue(8)
        .min(2)
        .sliderMax(32)
        .build()
    );

    private int fireworkTimer;

    public ElytraPilotBot() {
        super(Categories.Bots, "elytra-pilot", "Flies to coordinates with an elytra. Defaults are tuned for long DonutSMP-style trips.");
    }

    @Override
    public void onActivate() {
        fireworkTimer = 0;
        BotSupport.enable(this, ElytraFly.class);
    }

    @Override
    public void onDeactivate() {
        BotSupport.releaseAll(this);
        BotSupport.stopPath(this);
        mc.options.keyJump.setDown(false);
        mc.options.keyUp.setDown(false);
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        Vec3 dest = Vec3.atCenterOf(target.get());
        if (mc.player.position().distanceTo(dest) <= arrive.get()) {
            info("Arrived at %s.", target.get().toShortString());
            toggle();
            return;
        }

        if (mc.player.getItemBySlot(EquipmentSlot.CHEST).getItem() != Items.ELYTRA) {
            FindItemResult elytra = InvUtils.find(Items.ELYTRA);
            if (elytra.found()) InvUtils.move().from(elytra.slot()).toArmor(2);
        }

        float yaw = (float) Rotations.getYaw(dest);
        float pitch = (float) Rotations.getPitch(dest);
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        Rotations.rotate(yaw, pitch, 40);

        if (!mc.player.isFallFlying()) {
            if (mc.player.onGround() && mc.player.position().distanceTo(dest) > 24
                && meteordevelopment.meteorclient.pathing.BaritoneUtils.IS_AVAILABLE
                && mc.player.getItemBySlot(EquipmentSlot.CHEST).getItem() != Items.ELYTRA) {
                BotSupport.pathTo(this, target.get());
                return;
            }
            BotSupport.stopPath(this);
            if (mc.player.onGround()) mc.player.jumpFromGround();
            else mc.options.keyJump.setDown(true);
            return;
        }

        BotSupport.stopPath(this);
        mc.options.keyJump.setDown(false);
        mc.options.keyUp.setDown(true);
        if (fireworks.get()) {
            if (fireworkTimer > 0) fireworkTimer--;
            else {
                FindItemResult rocket = InvUtils.findInHotbar(Items.FIREWORK_ROCKET);
                if (rocket.found()) {
                    InteractionHand hand = rocket.isOffhand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
                    if (rocket.isHotbar()) InvUtils.swap(rocket.slot(), true);
                    mc.gameMode.useItem(mc.player, hand);
                    if (rocket.isHotbar()) InvUtils.swapBack();
                    fireworkTimer = 30;
                }
            }
        }
    }
}
