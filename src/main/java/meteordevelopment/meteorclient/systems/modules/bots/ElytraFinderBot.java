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
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

public class ElytraFinderBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> radius = sgGeneral.add(new IntSetting.Builder()
        .name("radius")
        .description("Search radius for End city blocks.")
        .defaultValue(48)
        .min(16)
        .sliderMax(96)
        .build()
    );

    private BlockPos city;
    private int scanTimer;

    public ElytraFinderBot() {
        super(Categories.Bots, "elytra-finder", "Searches the End for city blocks and paths toward them.");
    }

    @Override
    public void onActivate() {
        city = null;
        scanTimer = 0;
        if (mc.level.dimension() != Level.END) {
            warning("Go to the End first. This bot looks for End city blocks such as purpur.");
        }
    }

    @Override
    public void onDeactivate() {
        BotSupport.stopPath(this);
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (city != null) {
            if (PlayerUtils.distanceTo(city) < 6) {
                info("Reached possible End city at %s. Look for the ship and item frames.", city.toShortString());
                toggle();
                return;
            }
            BotSupport.pathTo(this, city);
            return;
        }

        if (scanTimer++ % 20 != 0) return;
        city = findCity();
        if (city != null) info("Found End city blocks at %s.", city.toShortString());
    }

    private BlockPos findCity() {
        BlockPos origin = mc.player.blockPosition();
        int r = radius.get();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-r, -24, -r), origin.offset(r, 24, r))) {
            var state = mc.level.getBlockState(pos);
            if (state.is(Blocks.PURPUR_BLOCK) || state.is(Blocks.PURPUR_PILLAR) || state.is(Blocks.END_STONE_BRICKS)) {
                return pos.immutable();
            }
        }
        return null;
    }
}
