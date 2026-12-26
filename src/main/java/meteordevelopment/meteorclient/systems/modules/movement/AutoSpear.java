/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.movement;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.bots.BotSupport;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class AutoSpear extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range")
        .description("Attack range while holding a spear.")
        .defaultValue(3.5)
        .min(1)
        .sliderMax(6)
        .build()
    );

    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay")
        .description("Ticks between spear attacks.")
        .defaultValue(8)
        .min(1)
        .sliderMax(20)
        .build()
    );

    private int timer;

    public AutoSpear() {
        super(Categories.Movement, "auto-spear", "Automatically attacks nearby players while holding a spear.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (timer > 0) {
            timer--;
            return;
        }

        ItemStack stack = mc.player.getMainHandItem();
        if (!isSpear(stack)) return;

        Player target = BotSupport.nearestEnemy(range.get());
        if (target == null || PlayerUtils.distanceTo(target) > range.get()) return;
        if (!Friends.get().shouldAttack(target)) return;

        BotSupport.lookAt(target);
        mc.gameMode.attack(mc.player, target);
        mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false);
        timer = delay.get();
    }

    private boolean isSpear(ItemStack stack) {
        return stack.is(Items.DIAMOND_SPEAR)
            || stack.getItem().toString().toLowerCase().contains("spear");
    }
}
