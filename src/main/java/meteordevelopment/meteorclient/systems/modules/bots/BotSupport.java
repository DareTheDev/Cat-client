/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.bots;

import meteordevelopment.meteorclient.pathing.PathManagers;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public final class BotSupport {
    private static final Map<Module, Set<Class<? extends Module>>> leases = new IdentityHashMap<>();
    private static final Map<Class<? extends Module>, Integer> leaseCounts = new HashMap<>();
    private static final Map<Class<? extends Module>, Boolean> startedByLease = new HashMap<>();
    private static Module pathOwner;
    private static Double aimYaw;
    private static Double aimPitch;

    private BotSupport() {
    }

    public static void enable(Module owner, Class<? extends Module> klass) {
        Module module = Modules.get().get(klass);
        if (module == null) return;

        Set<Class<? extends Module>> held = leases.computeIfAbsent(owner, ignored -> new HashSet<>());
        if (!held.add(klass)) {
            if (!module.isActive()) module.enable();
            return;
        }

        int count = leaseCounts.getOrDefault(klass, 0);
        if (count == 0) startedByLease.put(klass, !module.isActive());
        leaseCounts.put(klass, count + 1);
        if (!module.isActive()) module.enable();
    }

    public static void disable(Module owner, Class<? extends Module> klass) {
        Set<Class<? extends Module>> held = leases.get(owner);
        if (held == null || !held.remove(klass)) return;

        int count = leaseCounts.getOrDefault(klass, 1) - 1;
        if (count <= 0) {
            leaseCounts.remove(klass);
            boolean started = startedByLease.getOrDefault(klass, false);
            startedByLease.remove(klass);
            Module module = Modules.get().get(klass);
            if (started && module != null && module.isActive()) module.disable();
        } else {
            leaseCounts.put(klass, count);
        }
    }

    public static void releaseAll(Module owner) {
        Set<Class<? extends Module>> held = leases.get(owner);
        if (held == null) return;
        for (Class<? extends Module> klass : new ArrayList<>(held)) disable(owner, klass);
        leases.remove(owner);
        clearLook();
    }

    public static void clearLook() {
        aimYaw = null;
        aimPitch = null;
    }

    public static Player nearestEnemy(double range) {
        Player best = null;
        double bestDist = range;

        for (Player player : mc.level.players()) {
            if (player == mc.player || !player.isAlive() || player.isSpectator()) continue;
            if (!Friends.get().shouldAttack(player)) continue;

            double dist = PlayerUtils.distanceTo(player);
            if (dist < bestDist) {
                bestDist = dist;
                best = player;
            }
        }

        return best;
    }

    public static void lookAt(LivingEntity entity) {
        smoothLook(Rotations.getYaw(entity), Rotations.getPitch(entity));
    }

    public static void lookAt(BlockPos pos) {
        smoothLook(Rotations.getYaw(pos), Rotations.getPitch(pos));
    }

    private static void smoothLook(double targetYaw, double targetPitch) {
        float yaw = aimYaw != null ? aimYaw.floatValue() : mc.player.getYRot();
        float pitch = aimPitch != null ? aimPitch.floatValue() : mc.player.getXRot();
        double yawDelta = net.minecraft.util.Mth.wrapDegrees(targetYaw - yaw);
        double pitchDelta = targetPitch - pitch;
        double speed = 28;
        double nextYaw = yaw + Math.max(-speed, Math.min(speed, yawDelta));
        double nextPitch = pitch + Math.max(-speed, Math.min(speed, pitchDelta));
        aimYaw = nextYaw;
        aimPitch = nextPitch;
        Rotations.rotate(nextYaw, nextPitch, 50);
    }

    public static boolean hold(Item item) {
        if (mc.player.getMainHandItem().is(item)) return true;

        FindItemResult hotbar = InvUtils.findInHotbar(item);
        if (hotbar.found() && hotbar.isHotbar()) {
            InvUtils.swap(hotbar.slot(), false);
            return mc.player.getMainHandItem().is(item);
        }

        FindItemResult found = InvUtils.find(item);
        if (!found.found()) return false;

        int dest = mc.player.getInventory().getSelectedSlot();
        if (found.isOffhand()) InvUtils.move().fromOffhand().toHotbar(dest);
        else InvUtils.move().from(found.slot()).toHotbar(dest);

        return mc.player.getMainHandItem().is(item);
    }

    public static boolean holdAny(Item... items) {
        for (Item item : items) {
            if (hold(item)) return true;
        }
        return false;
    }

    public static FindItemResult usable(java.util.function.Predicate<net.minecraft.world.item.ItemStack> predicate) {
        FindItemResult hotbar = InvUtils.findInHotbar(predicate);
        if (hotbar.found()) return hotbar;

        FindItemResult found = InvUtils.find(predicate);
        if (!found.found()) return found;

        int dest = mc.player.getInventory().getSelectedSlot();
        InvUtils.move().from(found.slot()).toHotbar(dest);
        return InvUtils.findInHotbar(predicate);
    }

    public static void pathTo(Module owner, BlockPos pos) {
        pathOwner = owner;
        PathManagers.get().moveTo(pos, false);
    }

    public static void stopPath(Module owner) {
        if (pathOwner != owner) return;
        PathManagers.get().stop();
        pathOwner = null;
    }

    public static List<BlockPos> findBlocks(Block block, int radius, int limit) {
        List<BlockPos> found = new ArrayList<>();
        BlockPos origin = mc.player.blockPosition();

        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-radius, -radius / 2, -radius), origin.offset(radius, radius / 2, radius))) {
            if (mc.level.getBlockState(pos).is(block)) {
                found.add(pos.immutable());
                if (found.size() >= limit) break;
            }
        }

        found.sort((a, b) -> Double.compare(PlayerUtils.distanceTo(a), PlayerUtils.distanceTo(b)));
        return found;
    }

    public static boolean inRange(BlockPos pos, double range) {
        return PlayerUtils.distanceTo(pos) <= range;
    }

    public static AABB box(BlockPos pos) {
        return new AABB(pos);
    }
}
