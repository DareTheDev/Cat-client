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
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.HashSet;
import java.util.Set;

public class BaseAlertBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> chunkRadius = sgGeneral.add(new IntSetting.Builder()
        .name("chunk-radius")
        .description("Loaded chunk radius to scan for storage.")
        .defaultValue(4)
        .min(1)
        .sliderMax(8)
        .build()
    );

    private final Set<String> seen = new HashSet<>();
    private int timer;

    public BaseAlertBot() {
        super(Categories.Bots, "base-alert", "Scans nearby chunks for chests and shulkers and alerts when a possible base is found.");
    }

    @Override
    public void onActivate() {
        seen.clear();
        timer = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (timer++ % 40 != 0) return;

        int found = 0;
        BlockPos first = null;
        BlockPos origin = mc.player.chunkPosition() == null ? mc.player.blockPosition() : mc.player.blockPosition();
        int pcx = origin.getX() >> 4;
        int pcz = origin.getZ() >> 4;

        for (int cx = pcx - chunkRadius.get(); cx <= pcx + chunkRadius.get(); cx++) {
            for (int cz = pcz - chunkRadius.get(); cz <= pcz + chunkRadius.get(); cz++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (!(be instanceof ChestBlockEntity) && !(be instanceof ShulkerBoxBlockEntity)) continue;
                    BlockPos pos = be.getBlockPos();
                    if (seen.add(mc.level.dimension().identifier() + ":" + pos.toShortString())) {
                        found++;
                        if (first == null) first = pos.immutable();
                    }
                }
            }
        }

        if (found > 0 && first != null) {
            warning("Possible base storage: %d new containers, first at %s.", found, first.toShortString());
        }
    }
}
