/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.bots;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

public class TreeFarmerBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> radius = sgGeneral.add(new IntSetting.Builder()
        .name("radius")
        .description("Search radius for logs and saplings.")
        .defaultValue(16)
        .min(4)
        .sliderMax(32)
        .build()
    );

    public TreeFarmerBot() {
        super(Categories.Bots, "tree-farmer", "Chops nearby trees and replants saplings.");
    }

    @Override
    public void onDeactivate() {
        BotSupport.stopPath(this);
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        BlockPos log = findLog();
        if (log != null) {
            if (PlayerUtils.distanceTo(log) > 4.5) {
                BotSupport.pathTo(this, log);
                return;
            }
            BotSupport.stopPath(this);
            BlockUtils.breakBlock(log, true);
            return;
        }

        BlockPos dirt = findPlantSpot();
        if (dirt == null) return;
        FindItemResult sapling = BotSupport.usable(stack -> stack.is(ItemTags.SAPLINGS));
        if (!sapling.found()) return;
        if (PlayerUtils.distanceTo(dirt) > 4.5) {
            BotSupport.pathTo(this, dirt);
            return;
        }
        BotSupport.stopPath(this);
        BlockUtils.place(dirt.above(), sapling, true, 50);
    }

    private BlockPos findLog() {
        BlockPos origin = mc.player.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-radius.get(), -4, -radius.get()), origin.offset(radius.get(), 12, radius.get()))) {
            if (!mc.level.getBlockState(pos).is(BlockTags.LOGS)) continue;
            double dist = PlayerUtils.distanceTo(pos);
            if (dist < bestDist) {
                bestDist = dist;
                best = pos.immutable();
            }
        }
        return best;
    }

    private BlockPos findPlantSpot() {
        BlockPos origin = mc.player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-radius.get(), -2, -radius.get()), origin.offset(radius.get(), 2, radius.get()))) {
            if (mc.level.getBlockState(pos).is(BlockTags.DIRT) && mc.level.getBlockState(pos.above()).isAir()) {
                return pos.immutable();
            }
        }
        return null;
    }
}
