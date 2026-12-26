/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.bots;

import baritone.api.BaritoneAPI;
import baritone.api.utils.BetterBlockPos;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.pathing.BaritoneUtils;
import meteordevelopment.meteorclient.settings.BlockPosSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.world.Excavator;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;

public class AreaMinerBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<BlockPos> pos1 = sgGeneral.add(new BlockPosSetting.Builder()
        .name("pos-1")
        .description("First corner of the region.")
        .defaultValue(BlockPos.ZERO)
        .build()
    );

    private final Setting<BlockPos> pos2 = sgGeneral.add(new BlockPosSetting.Builder()
        .name("pos-2")
        .description("Second corner of the region.")
        .defaultValue(BlockPos.ZERO)
        .build()
    );

    private BlockPos current;
    private boolean usingBaritone;

    public AreaMinerBot() {
        super(Categories.Bots, "area-miner", "Mines out a selected region with Baritone when it is bundled.");
    }

    @Override
    public void onActivate() {
        current = null;
        usingBaritone = false;

        if (!pos1.get().equals(BlockPos.ZERO) || !pos2.get().equals(BlockPos.ZERO)) {
            startRegion(pos1.get(), pos2.get());
            return;
        }

        Excavator excavator = Modules.get().get(Excavator.class);
        if (excavator != null) {
            excavator.enable();
            info("Select two corners with Excavator, or set pos-1 and pos-2.");
        } else {
            error("Set pos-1 and pos-2 first.");
            toggle();
        }
    }

    @Override
    public void onDeactivate() {
        BotSupport.stopPath();
        Excavator excavator = Modules.get().get(Excavator.class);
        if (excavator != null) excavator.disable();
        usingBaritone = false;
    }

    private void startRegion(BlockPos a, BlockPos b) {
        if (BaritoneUtils.IS_AVAILABLE) {
            BetterBlockPos start = BetterBlockPos.from(a);
            BetterBlockPos end = BetterBlockPos.from(b);
            var baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
            baritone.getSelectionManager().removeAllSelections();
            baritone.getSelectionManager().addSelection(start, end);
            baritone.getBuilderProcess().clearArea(start, end);
            usingBaritone = true;
            info("Baritone is clearing the selected region.");
            return;
        }

        info("Baritone is unavailable, mining the region manually.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (usingBaritone) {
            if (!BaritoneAPI.getProvider().getPrimaryBaritone().getBuilderProcess().isActive()
                && !BaritoneAPI.getProvider().getPrimaryBaritone().getPathingBehavior().isPathing()) {
                info("Finished mining the selected region.");
                toggle();
            }
            return;
        }

        if (pos1.get().equals(BlockPos.ZERO) && pos2.get().equals(BlockPos.ZERO)) return;

        if (current == null || mc.level.getBlockState(current).isAir()) {
            current = nextBlock();
            if (current == null) {
                info("Finished mining the selected region.");
                toggle();
                return;
            }
        }

        if (PlayerUtils.distanceTo(current) > 4.5) {
            BotSupport.pathTo(current);
            return;
        }

        BlockUtils.breakBlock(current, true);
    }

    private BlockPos nextBlock() {
        BlockPos min = new BlockPos(
            Math.min(pos1.get().getX(), pos2.get().getX()),
            Math.min(pos1.get().getY(), pos2.get().getY()),
            Math.min(pos1.get().getZ(), pos2.get().getZ())
        );
        BlockPos max = new BlockPos(
            Math.max(pos1.get().getX(), pos2.get().getX()),
            Math.max(pos1.get().getY(), pos2.get().getY()),
            Math.max(pos1.get().getZ(), pos2.get().getZ())
        );

        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (mc.level.getBlockState(pos).isAir()) continue;
            if (!BlockUtils.canBreak(pos)) continue;
            double dist = PlayerUtils.distanceTo(pos);
            if (dist < bestDist) {
                bestDist = dist;
                best = pos.immutable();
            }
        }
        return best;
    }
}
