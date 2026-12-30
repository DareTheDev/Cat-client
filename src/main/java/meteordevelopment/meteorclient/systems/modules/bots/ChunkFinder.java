/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.bots;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.ChunkDataEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.HashMap;
import java.util.Map;

public class ChunkFinder extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> radius = sgGeneral.add(new IntSetting.Builder()
        .name("radius")
        .description("Chunk radius to scan.")
        .defaultValue(6)
        .min(1)
        .sliderMax(12)
        .build()
    );

    private final Setting<Integer> storageThreshold = sgGeneral.add(new IntSetting.Builder()
        .name("storage-threshold")
        .description("Storage blocks at or below Y=0 that mark a chunk as unusual.")
        .defaultValue(3)
        .min(1)
        .sliderMax(16)
        .build()
    );

    private final Setting<Integer> entityThreshold = sgGeneral.add(new IntSetting.Builder()
        .name("entity-threshold")
        .description("Block entities in a chunk that mark it as unusual.")
        .defaultValue(12)
        .min(1)
        .sliderMax(40)
        .build()
    );

    private final Setting<SettingColor> newColor = sgGeneral.add(new ColorSetting.Builder()
        .name("new-chunk-color")
        .description("Color for chunks first seen this session.")
        .defaultValue(new SettingColor(80, 180, 255, 40))
        .build()
    );

    private final Setting<SettingColor> oldColor = sgGeneral.add(new ColorSetting.Builder()
        .name("old-chunk-color")
        .description("Color for chunks that were already loaded earlier.")
        .defaultValue(new SettingColor(180, 180, 180, 25))
        .build()
    );

    private final Setting<SettingColor> unusualColor = sgGeneral.add(new ColorSetting.Builder()
        .name("unusual-color")
        .description("Color for chunks with unusual underground storage or block-entity counts.")
        .defaultValue(new SettingColor(232, 160, 74, 55))
        .build()
    );

    private final Map<Long, ChunkMark> marks = new HashMap<>();
    private int scanTimer;

    public ChunkFinder() {
        super(Categories.Bots, "chunk-finder", "Highlights new versus old chunks and chunks with unusual underground storage.");
    }

    @Override
    public void onActivate() {
        marks.clear();
        scanTimer = 0;
    }

    @Override
    public void onDeactivate() {
        marks.clear();
    }

    @EventHandler
    private void onChunk(ChunkDataEvent event) {
        long key = event.chunk().getPos().pack();
        marks.putIfAbsent(key, new ChunkMark(true));
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (scanTimer++ % 20 != 0) return;
        if (mc.player == null || mc.level == null) return;

        int pcx = mc.player.chunkPosition().x();
        int pcz = mc.player.chunkPosition().z();
        int r = radius.get();

        for (int cx = pcx - r; cx <= pcx + r; cx++) {
            for (int cz = pcz - r; cz <= pcz + r; cz++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;

                long key = ChunkPos.pack(cx, cz);
                ChunkMark mark = marks.computeIfAbsent(key, ignored -> new ChunkMark(false));
                mark.storage = 0;
                mark.entities = 0;
                mark.spawners = 0;

                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    mark.entities++;
                    BlockPos pos = be.getBlockPos();
                    if (be instanceof SpawnerBlockEntity) mark.spawners++;
                    if (pos.getY() <= 0 && isStorage(be)) mark.storage++;
                }

                mark.unusual = mark.storage >= storageThreshold.get()
                    || mark.entities >= entityThreshold.get()
                    || mark.spawners > 0;
            }
        }

        marks.entrySet().removeIf(entry -> {
            int cx = ChunkPos.getX(entry.getKey());
            int cz = ChunkPos.getZ(entry.getKey());
            return Math.abs(cx - pcx) > r || Math.abs(cz - pcz) > r;
        });
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null) return;
        int y = mc.player.blockPosition().getY();

        for (Map.Entry<Long, ChunkMark> entry : marks.entrySet()) {
            ChunkMark mark = entry.getValue();
            int cx = ChunkPos.getX(entry.getKey());
            int cz = ChunkPos.getZ(entry.getKey());
            if (Math.abs(cx - mc.player.chunkPosition().x()) > radius.get()) continue;
            if (Math.abs(cz - mc.player.chunkPosition().z()) > radius.get()) continue;

            SettingColor color = mark.unusual ? unusualColor.get() : (mark.fresh ? newColor.get() : oldColor.get());
            double x1 = cx << 4;
            double z1 = cz << 4;
            event.renderer.box(x1, y, z1, x1 + 16, y + 0.05, z1 + 16, color, color, ShapeMode.Both, 0);
        }
    }

    private static boolean isStorage(BlockEntity be) {
        String name = be.getClass().getSimpleName();
        return name.contains("Chest") || name.contains("Barrel") || name.contains("Shulker") || name.contains("Hopper");
    }

    private static final class ChunkMark {
        final boolean fresh;
        int storage;
        int entities;
        int spawners;
        boolean unusual;

        ChunkMark(boolean fresh) {
            this.fresh = fresh;
        }
    }
}
