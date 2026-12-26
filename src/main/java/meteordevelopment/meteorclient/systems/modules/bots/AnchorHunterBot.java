/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.bots;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

public class AnchorHunterBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> radius = sgGeneral.add(new IntSetting.Builder()
        .name("radius")
        .description("Search radius for respawn anchors.")
        .defaultValue(24)
        .min(8)
        .sliderMax(48)
        .build()
    );

    private final Setting<Boolean> mine = sgGeneral.add(new BoolSetting.Builder()
        .name("mine")
        .description("Path to anchors and mine them.")
        .defaultValue(true)
        .build()
    );

    public AnchorHunterBot() {
        super(Categories.Bots, "anchor-hunter", "Finds respawn anchors and optionally mines them.");
    }

    @Override
    public void onDeactivate() {
        BotSupport.stopPath();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        List<BlockPos> anchors = BotSupport.findBlocks(Blocks.RESPAWN_ANCHOR, radius.get(), 8);
        if (anchors.isEmpty()) return;

        BlockPos anchor = anchors.getFirst();
        if (!mine.get()) {
            info("Respawn anchor at %s.", anchor.toShortString());
            return;
        }

        if (PlayerUtils.distanceTo(anchor) > 4.5) {
            BotSupport.pathTo(anchor);
            return;
        }

        BlockUtils.breakBlock(anchor, true);
    }
}
