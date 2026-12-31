/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

public class ShieldBreaker extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range")
        .description("How close a blocking player must be.")
        .defaultValue(4.5)
        .min(1)
        .sliderMax(6)
        .build()
    );

    private final Setting<Boolean> swapBack = sgGeneral.add(new BoolSetting.Builder()
        .name("swap-back")
        .description("Return to the previous hotbar slot after the axe hit.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> autoHit = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-hit")
        .description("Hit the blocking player after swapping to an axe.")
        .defaultValue(true)
        .build()
    );

    private int previousSlot = -1;
    private int axeSlot = -1;
    private int restoreTimer;

    public ShieldBreaker() {
        super(Categories.Combat, "shield-breaker", "Swaps to an axe when a target is blocking, then swaps back.");
    }

    @Override
    public void onDeactivate() {
        restore();
    }

    @EventHandler(priority = EventPriority.HIGH)
    private void onAttack(AttackEntityEvent event) {
        if (!(event.entity instanceof Player player) || !player.isBlocking()) return;
        if (!Friends.get().shouldAttack(player)) return;
        if (swapToAxe() && swapBack.get()) restoreTimer = 2;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (restoreTimer > 0) {
            restoreTimer--;
            if (restoreTimer == 0) restore();
        }

        if (!autoHit.get()) return;

        Player target = nearestBlocking();
        if (target == null) return;
        if (mc.player.getAttackStrengthScale(0.5f) < 0.9f) return;
        if (!HitSelect.allowAttack()) return;

        swapToAxe();
        mc.gameMode.attack(mc.player, target);
        mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false);
        if (swapBack.get()) restoreTimer = 2;
    }

    private boolean swapToAxe() {
        if (mc.player.getMainHandItem().is(ItemTags.AXES)) return false;
        int slot = -1;
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getItem(i).is(ItemTags.AXES)) {
                slot = i;
                break;
            }
        }
        if (slot < 0) return false;
        previousSlot = mc.player.getInventory().getSelectedSlot();
        axeSlot = slot;
        InvUtils.swap(slot, false);
        return true;
    }

    private void restore() {
        if (previousSlot < 0 || !swapBack.get() || mc.player.getInventory().getSelectedSlot() != axeSlot) {
            previousSlot = -1;
            axeSlot = -1;
            return;
        }
        InvUtils.swap(previousSlot, false);
        previousSlot = -1;
        axeSlot = -1;
    }

    private Player nearestBlocking() {
        Player best = null;
        double bestDist = range.get();
        for (Player player : mc.level.players()) {
            if (player == mc.player || !player.isAlive() || !player.isBlocking()) continue;
            if (!Friends.get().shouldAttack(player)) continue;
            double dist = PlayerUtils.distanceTo(player);
            if (dist < bestDist) {
                bestDist = dist;
                best = player;
            }
        }
        return best;
    }
}
