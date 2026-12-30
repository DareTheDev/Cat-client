/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.events.meteor.KeyInputEvent;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class AnchorMacro extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Keybind> key = sgGeneral.add(new KeybindSetting.Builder()
        .name("macro-key")
        .description("Places, charges, and detonates a respawn anchor.")
        .defaultValue(Keybind.none())
        .build()
    );

    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay")
        .description("Ticks between place, charge, and detonate.")
        .defaultValue(1)
        .min(0)
        .sliderMax(5)
        .build()
    );

    private final Setting<Boolean> rotate = sgGeneral.add(new BoolSetting.Builder()
        .name("rotate")
        .description("Rotate toward the anchor.")
        .defaultValue(true)
        .build()
    );

    private BlockPos anchorPos;
    private int stage;
    private int timer;
    private int previousSlot = -1;

    public AnchorMacro() {
        super(Categories.Combat, "anchor-macro", "One-key respawn anchor place, charge, and explode.");
    }

    @Override
    public void onDeactivate() {
        reset();
    }

    @EventHandler
    private void onKey(KeyInputEvent event) {
        if (event.action != KeyAction.Press || mc.gui.screen() != null) return;
        if (key.get().matches(event.input)) start();
    }

    @EventHandler
    private void onMouse(MouseClickEvent event) {
        if (event.action != KeyAction.Press || mc.gui.screen() != null) return;
        if (key.get().matches(event.input)) start();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (stage == 0 || anchorPos == null) return;
        if (timer > 0) {
            timer--;
            return;
        }

        if (stage == 1) {
            if (!mc.level.getBlockState(anchorPos).is(Blocks.RESPAWN_ANCHOR)) {
                FindItemResult anchor = hotbarItem(Items.RESPAWN_ANCHOR);
                if (!anchor.found() || !BlockUtils.place(anchorPos, anchor, rotate.get(), 50)) {
                    reset();
                    return;
                }
            }
            stage = 2;
            timer = delay.get();
            return;
        }

        if (stage == 2) {
            var state = mc.level.getBlockState(anchorPos);
            if (!state.is(Blocks.RESPAWN_ANCHOR)) {
                reset();
                return;
            }
            if (state.getValue(BlockStateProperties.RESPAWN_ANCHOR_CHARGES) <= 0) {
                FindItemResult glow = hotbarItem(Items.GLOWSTONE);
                if (!glow.found()) {
                    warning("Need glowstone in the hotbar to charge the anchor.");
                    reset();
                    return;
                }
                interact(anchorPos, glow.slot());
            }
            stage = 3;
            timer = delay.get();
            return;
        }

        if (stage == 3) {
            int slot = mc.player.getInventory().getSelectedSlot();
            if (mc.player.getMainHandItem().is(Items.GLOWSTONE)) {
                int other = hotbarSlot(stack -> !stack.isEmpty() && !stack.is(Items.GLOWSTONE));
                if (other >= 0) slot = other;
            }
            interact(anchorPos, slot);
            reset();
        }
    }

    private void start() {
        BlockPos pos = targetPos();
        if (pos == null) {
            warning("Look at a block to place the anchor.");
            return;
        }
        if (stage != 0) return;
        previousSlot = mc.player.getInventory().getSelectedSlot();
        anchorPos = pos;
        stage = 1;
        timer = 0;
    }

    private BlockPos targetPos() {
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            if (mc.level.getBlockState(pos).is(Blocks.RESPAWN_ANCHOR)) return pos.immutable();
            BlockPos place = pos.relative(hit.getDirection());
            if (mc.level.getBlockState(place).canBeReplaced()) return place.immutable();
        }
        BlockPos front = mc.player.blockPosition().relative(mc.player.getDirection());
        if (mc.level.getBlockState(front).canBeReplaced()) return front;
        return null;
    }

    private FindItemResult hotbarItem(net.minecraft.world.item.Item item) {
        int slot = hotbarSlot(stack -> stack.is(item));
        return slot < 0 ? new FindItemResult(-1, 0) : new FindItemResult(slot, 1);
    }

    private int hotbarSlot(java.util.function.Predicate<net.minecraft.world.item.ItemStack> predicate) {
        for (int i = 0; i < 9; i++) {
            if (predicate.test(mc.player.getInventory().getItem(i))) return i;
        }
        return -1;
    }

    private void interact(BlockPos pos, int slot) {
        InvUtils.swap(slot, false);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        BlockUtils.interact(hit, InteractionHand.MAIN_HAND, true);
    }

    private void reset() {
        if (previousSlot >= 0) InvUtils.swap(previousSlot, false);
        previousSlot = -1;
        anchorPos = null;
        stage = 0;
        timer = 0;
    }
}
