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
import java.util.List;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public final class BotSupport {
    private BotSupport() {
    }

    public static void enable(Class<? extends Module> klass) {
        Module module = Modules.get().get(klass);
        if (module != null) module.enable();
    }

    public static void disable(Class<? extends Module> klass) {
        Module module = Modules.get().get(klass);
        if (module != null) module.disable();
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
        Rotations.rotate(Rotations.getYaw(entity), Rotations.getPitch(entity), 50);
    }

    public static void lookAt(BlockPos pos) {
        Rotations.rotate(Rotations.getYaw(pos), Rotations.getPitch(pos), 50);
    }

    public static boolean hold(Item item) {
        FindItemResult result = InvUtils.findInHotbar(item);
        if (!result.found()) result = InvUtils.find(item);
        if (!result.found()) return false;
        if (result.isHotbar()) InvUtils.swap(result.slot(), false);
        return mc.player.getMainHandItem().is(item) || mc.player.getOffhandItem().is(item);
    }

    public static boolean holdAny(Item... items) {
        for (Item item : items) {
            if (hold(item)) return true;
        }
        return false;
    }

    public static void pathTo(BlockPos pos) {
        PathManagers.get().moveTo(pos, false);
    }

    public static void stopPath() {
        PathManagers.get().stop();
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
