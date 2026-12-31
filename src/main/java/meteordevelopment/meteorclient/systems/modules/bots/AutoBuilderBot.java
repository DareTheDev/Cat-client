/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.bots;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.schematic.Schematic;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

import java.nio.file.Path;

public class AutoBuilderBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<String> file = sgGeneral.add(new StringSetting.Builder()
        .name("schematic-file")
        .description("Path to a .litematic, .schem, .schematic, or vanilla .nbt file.")
        .defaultValue("schematic.litematic")
        .wide()
        .build()
    );

    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay")
        .description("Ticks between block placements.")
        .defaultValue(2)
        .min(0)
        .sliderMax(20)
        .build()
    );

    private final Setting<Boolean> rotate = sgGeneral.add(new BoolSetting.Builder()
        .name("rotate")
        .description("Rotate toward blocks as they are placed.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> path = sgGeneral.add(new BoolSetting.Builder()
        .name("path")
        .description("Use Baritone to walk to the next block when it is out of reach.")
        .defaultValue(true)
        .build()
    );

    private Schematic schematic;
    private BlockPos origin;
    private int index;
    private int timer;
    private int attempts;
    private int breakIndex = -1;
    private int breakTicks;
    private float lastDestroyProgress;

    public AutoBuilderBot() {
        super(Categories.Bots, "auto-builder", "Places blocks from a loaded .litematic, .schem, or .nbt schematic.");
    }

    @Override
    public void onActivate() {
        try {
            schematic = Schematic.load(Path.of(file.get()));
            origin = mc.player.blockPosition();
            index = 0;
            timer = 0;
            attempts = 0;
            info("Loaded %d blocks from %s.", schematic.blocks.size(), file.get());
        } catch (Exception e) {
            error("Failed to load schematic: %s", e.getMessage());
            toggle();
        }
    }

    @Override
    public void onDeactivate() {
        BotSupport.stopPath(this);
        schematic = null;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (schematic == null || index >= schematic.blocks.size()) {
            if (schematic != null) {
                info("Finished building schematic.");
                toggle();
            }
            return;
        }

        if (timer > 0) {
            timer--;
            return;
        }

        Schematic.PlacedBlock next = schematic.blocks.get(index);
        BlockPos pos = origin.offset(next.pos());
        var current = mc.level.getBlockState(pos);
        if (current.equals(next.state())) {
            index++;
            attempts = 0;
            return;
        }

        if (PlayerUtils.distanceTo(pos) > 4.5) {
            if (path.get()) {
                if (!meteordevelopment.meteorclient.pathing.BaritoneUtils.IS_AVAILABLE) {
                    warning("Baritone is not loaded, cannot path to the next schematic block.");
                    return;
                }
                BotSupport.pathTo(this, pos);
            }
            return;
        }

        if (!current.isAir() && !current.canBeReplaced()) {
            if (BlockUtils.canBreak(pos)) {
                if (breakIndex != index) {
                    breakIndex = index;
                    breakTicks = 0;
                    lastDestroyProgress = 0;
                }
                float progress = ((meteordevelopment.meteorclient.mixin.MultiPlayerGameModeAccessor) mc.gameMode).meteor$getBreakingProgress();
                if (progress > lastDestroyProgress + 0.001f) {
                    breakTicks = 0;
                    lastDestroyProgress = progress;
                } else {
                    breakTicks++;
                }
                if (breakTicks > 60) {
                    warning("Skipping %s because it is not breaking.", pos.toShortString());
                    index++;
                    attempts = 0;
                    breakTicks = 0;
                    breakIndex = -1;
                    return;
                }
                if (current.requiresCorrectToolForDrops() && !mc.player.getMainHandItem().isCorrectToolForDrops(current)) {
                    FindItemResult tool = InvUtils.findFastestTool(current);
                    if (!tool.found()) {
                        warning("Skipping %s because no hotbar tool can harvest it.", pos.toShortString());
                        index++;
                        attempts = 0;
                        breakTicks = 0;
                        breakIndex = -1;
                        return;
                    }
                    InvUtils.swap(tool.slot(), false);
                }
                BlockUtils.breakBlock(pos, rotate.get());
                return;
            }
            if (mc.gameMode.isDestroying()) return;
            attempts++;
            if (attempts > 8) {
                warning("Skipping blocked schematic block at %s.", pos.toShortString());
                index++;
                attempts = 0;
                return;
            }
            warning("Cannot clear %s for the schematic.", pos.toShortString());
            return;
        }

        Item item = next.state().getBlock().asItem();
        if (!(item instanceof BlockItem)) {
            warning("Skipping unplaceable schematic block %s.", next.state().getBlock());
            index++;
            return;
        }

        FindItemResult found = BotSupport.usable(stack -> stack.is(item));
        if (!found.found()) {
            warning("Missing block: %s", item);
            return;
        }

        if (BlockUtils.place(pos, found, rotate.get(), 50)) {
            timer = delay.get();
            attempts++;
            if (attempts > 8) {
                warning("Skipping schematic block at %s because its state did not match.", pos.toShortString());
                index++;
                attempts = 0;
            }
        } else {
            attempts++;
            if (attempts > 8) {
                warning("Skipping schematic block at %s after repeated placement failures.", pos.toShortString());
                index++;
                attempts = 0;
            }
        }
    }

    @Override
    public String getInfoString() {
        if (schematic == null) return null;
        return index + "/" + schematic.blocks.size();
    }
}
