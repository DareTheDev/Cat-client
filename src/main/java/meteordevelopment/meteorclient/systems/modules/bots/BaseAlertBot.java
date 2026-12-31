/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.bots;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.waypoints.Waypoint;
import meteordevelopment.meteorclient.systems.waypoints.Waypoints;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.render.MeteorToast;
import meteordevelopment.meteorclient.utils.world.Dimension;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.item.Items;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.Set;

public class BaseAlertBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgRtp = settings.createGroup("RTP");

    private final Setting<Integer> chunkRadius = sgGeneral.add(new IntSetting.Builder()
        .name("chunk-radius")
        .description("Loaded chunk radius to scan for bases.")
        .defaultValue(4)
        .min(1)
        .sliderMax(8)
        .build()
    );

    private final Setting<Integer> storageThreshold = sgGeneral.add(new IntSetting.Builder()
        .name("storage-threshold")
        .description("Storage blocks that count as a base.")
        .defaultValue(2)
        .min(1)
        .sliderMax(16)
        .build()
    );

    private final Setting<Integer> builtThreshold = sgGeneral.add(new IntSetting.Builder()
        .name("built-threshold")
        .description("Player-built blocks that count as a base even with little storage.")
        .defaultValue(24)
        .min(1)
        .sliderMax(80)
        .build()
    );

    private final Setting<Boolean> sound = sgGeneral.add(new BoolSetting.Builder()
        .name("sound")
        .description("Play a sound when a base is found.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> rtpMode = sgRtp.add(new BoolSetting.Builder()
        .name("rtp-mode")
        .description("Run the RTP command, wait for chunks, scan, then repeat.")
        .defaultValue(false)
        .build()
    );

    private final Setting<String> rtpCommand = sgRtp.add(new StringSetting.Builder()
        .name("rtp-command")
        .description("Command used to random-teleport. Use a teleport command when testing locally.")
        .defaultValue("/rtp")
        .visible(rtpMode::get)
        .build()
    );

    private final Setting<Integer> rtpDelay = sgRtp.add(new IntSetting.Builder()
        .name("rtp-delay")
        .description("Seconds to wait after a scan before the next RTP.")
        .defaultValue(8)
        .min(2)
        .sliderMax(60)
        .visible(rtpMode::get)
        .build()
    );

    private final Setting<Integer> chunkWait = sgRtp.add(new IntSetting.Builder()
        .name("chunk-wait")
        .description("Seconds to wait for chunks to load after RTP.")
        .defaultValue(4)
        .min(1)
        .sliderMax(20)
        .visible(rtpMode::get)
        .build()
    );

    private final Setting<Boolean> stopOnFind = sgRtp.add(new BoolSetting.Builder()
        .name("stop-on-find")
        .description("Stop RTP cycling after a base is found.")
        .defaultValue(true)
        .visible(rtpMode::get)
        .build()
    );

    private final Setting<Boolean> disconnectSafe = sgRtp.add(new BoolSetting.Builder()
        .name("disconnect-safe")
        .description("Stop the bot if health drops low or the world unloads.")
        .defaultValue(true)
        .visible(rtpMode::get)
        .build()
    );

    private final Set<String> seen = new HashSet<>();
    private int timer;
    private Stage stage = Stage.Idle;
    private int stageTicks;
    private BlockPos lastPos;
    private int finds;

    public BaseAlertBot() {
        super(Categories.Bots, "base-alert", "Scans for bases and can RTP, alert, log coordinates, and add waypoints.");
    }

    @Override
    public void onActivate() {
        seen.clear();
        timer = 0;
        finds = 0;
        stage = rtpMode.get() ? Stage.SendRtp : Stage.Idle;
        stageTicks = 0;
        lastPos = mc.player != null ? mc.player.blockPosition() : null;
    }

    @Override
    public void onDeactivate() {
        stage = Stage.Idle;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.level == null) {
            if (disconnectSafe.get()) toggle();
            return;
        }

        if (disconnectSafe.get() && rtpMode.get() && mc.player.getHealth() <= 6) {
            warning("Stopping base hunter because health is low.");
            toggle();
            return;
        }

        if (rtpMode.get()) tickRtp();
        else if (timer++ % 40 == 0) scan(false);
    }

    private void tickRtp() {
        stageTicks++;
        switch (stage) {
            case SendRtp -> {
                ChatUtils.sendPlayerMsg(rtpCommand.get().trim());
                lastPos = mc.player.blockPosition();
                stage = Stage.WaitTeleport;
                stageTicks = 0;
                info("Sent %s.", rtpCommand.get().trim());
            }
            case WaitTeleport -> {
                boolean moved = lastPos != null && mc.player.blockPosition().distSqr(lastPos) > 64;
                if (moved || stageTicks > 40) {
                    stage = Stage.WaitChunks;
                    stageTicks = 0;
                }
            }
            case WaitChunks -> {
                if (chunksReady() || stageTicks > chunkWait.get() * 20) {
                    boolean found = scan(true);
                    if (found && stopOnFind.get()) {
                        info("Base found. RTP cycling stopped.");
                        toggle();
                        return;
                    }
                    stage = Stage.Cooldown;
                    stageTicks = 0;
                }
            }
            case Cooldown -> {
                if (stageTicks >= rtpDelay.get() * 20) {
                    stage = Stage.SendRtp;
                    stageTicks = 0;
                }
            }
            case Idle -> stage = Stage.SendRtp;
        }
    }

    private boolean chunksReady() {
        int pcx = mc.player.chunkPosition().x();
        int pcz = mc.player.chunkPosition().z();
        int r = Math.min(2, chunkRadius.get());
        for (int cx = pcx - r; cx <= pcx + r; cx++) {
            for (int cz = pcz - r; cz <= pcz + r; cz++) {
                if (mc.level.getChunkSource().getChunkNow(cx, cz) == null) return false;
            }
        }
        return true;
    }

    private boolean scan(boolean rtp) {
        int storage = 0;
        int beds = 0;
        int spawners = 0;
        int built = 0;
        BlockPos first = null;
        BlockPos origin = mc.player.blockPosition();
        int pcx = origin.getX() >> 4;
        int pcz = origin.getZ() >> 4;

        for (int cx = pcx - chunkRadius.get(); cx <= pcx + chunkRadius.get(); cx++) {
            for (int cz = pcz - chunkRadius.get(); cz <= pcz + chunkRadius.get(); cz++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;

                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (!isInteresting(be)) continue;
                    BlockPos pos = be.getBlockPos();
                    if (be instanceof SpawnerBlockEntity) spawners++;
                    else storage++;
                    if (first == null) first = pos.immutable();
                }

                if (rtp) built += countBuilt(chunk);
            }
        }

        beds = countBeds(origin);

        boolean hit = storage + spawners >= storageThreshold.get() || beds > 0 || built >= builtThreshold.get();
        if (!hit || first == null && beds == 0 && built < builtThreshold.get()) return false;
        if (first == null) first = origin;

        String key = mc.level.dimension().identifier() + ":" + (first.getX() >> 4) + ":" + (first.getZ() >> 4);
        if (!seen.add(key)) return false;

        finds++;
        String detail = storage + " storage, " + spawners + " spawners, " + beds + " beds, " + built + " built blocks at " + first.toShortString();
        warning("Possible base: %s", detail);
        mc.gui.toastManager().addToast(new MeteorToast.Builder("Base found").icon(Items.CHEST).text(first.toShortString()).build());
        if (sound.get()) mc.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1f, 1.2f);

        Waypoint waypoint = new Waypoint.Builder()
            .name("Base " + first.getX() + " " + first.getZ())
            .icon("Chest")
            .pos(first)
            .dimension(PlayerUtils.getDimension() == null ? Dimension.Overworld : PlayerUtils.getDimension())
            .build();
        Waypoints.get().add(waypoint);
        log(detail);
        return true;
    }

    private boolean isInteresting(BlockEntity be) {
        return be instanceof ChestBlockEntity
            || be instanceof BarrelBlockEntity
            || be instanceof ShulkerBoxBlockEntity
            || be instanceof EnderChestBlockEntity
            || be instanceof SpawnerBlockEntity;
    }

    private int countBeds(BlockPos origin) {
        int beds = 0;
        int r = 16;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-r, -8, -r), origin.offset(r, 8, r))) {
            if (mc.level.getBlockState(pos).getBlock() instanceof BedBlock) beds++;
        }
        return beds / 2;
    }

    private int countBuilt(LevelChunk chunk) {
        int built = 0;
        int minY = Math.max(mc.level.getMinY(), mc.player.blockPosition().getY() - 16);
        int maxY = Math.min(mc.level.getMaxY(), mc.player.blockPosition().getY() + 16);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int baseX = chunk.getPos().getMinBlockX();
        int baseZ = chunk.getPos().getMinBlockZ();
        for (int x = 0; x < 16; x += 2) {
            for (int z = 0; z < 16; z += 2) {
                for (int y = minY; y <= maxY; y += 2) {
                    BlockState state = chunk.getBlockState(pos.set(baseX + x, y, baseZ + z));
                    if (isBuilt(state)) built++;
                }
            }
        }
        return built;
    }

    private boolean isBuilt(BlockState state) {
        if (state.isAir()) return false;
        return state.is(Blocks.CHEST)
            || state.is(Blocks.BARREL)
            || state.is(Blocks.ENDER_CHEST)
            || state.is(Blocks.CRAFTING_TABLE)
            || state.is(Blocks.FURNACE)
            || state.getBlock() instanceof BedBlock
            || state.is(Blocks.OBSIDIAN)
            || state.is(Blocks.OAK_PLANKS);
    }

    private void log(String detail) {
        try {
            Path file = MeteorClient.FOLDER.toPath().resolve("base-hunter.log");
            Files.createDirectories(file.getParent());
            Files.writeString(file, detail + System.lineSeparator(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            MeteorClient.LOG.warn("Could not write base hunter log.", e);
        }
    }

    @Override
    public String getInfoString() {
        return rtpMode.get() ? stage.name() : String.valueOf(finds);
    }

    private enum Stage { Idle, SendRtp, WaitTeleport, WaitChunks, Cooldown }
}
