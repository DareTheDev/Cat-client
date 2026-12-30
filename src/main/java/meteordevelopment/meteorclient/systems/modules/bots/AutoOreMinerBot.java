/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.bots;

import meteordevelopment.meteorclient.pathing.BaritoneUtils;
import meteordevelopment.meteorclient.pathing.PathManagers;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.world.InfinityMiner;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

public class AutoOreMinerBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> ancientDebris = sgGeneral.add(new BoolSetting.Builder()
        .name("ancient-debris")
        .description("Mine ancient debris instead of diamonds. Useful on nether anarchy routes.")
        .defaultValue(false)
        .build()
    );

    private List<Block> previousBlocks;
    private List<Item> previousItems;
    private boolean changedMinerTargets;
    private boolean startedMine;

    public AutoOreMinerBot() {
        super(Categories.Bots, "auto-ore-miner", "Mines diamonds or ancient debris using Baritone/Infinity Miner.");
    }

    @Override
    public void onActivate() {
        InfinityMiner miner = Modules.get().get(InfinityMiner.class);
        var pick = InvUtils.find(stack -> stack.is(net.minecraft.tags.ItemTags.PICKAXES)
            && meteordevelopment.meteorclient.utils.Utils.hasEnchantment(stack, net.minecraft.world.item.enchantment.Enchantments.MENDING)
            && !meteordevelopment.meteorclient.utils.Utils.hasEnchantment(stack, net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH));
        boolean hasMendingPick = pick.found() && holdPickaxe(pick);
        if (miner != null && hasMendingPick) {
            previousBlocks = new ArrayList<>(miner.targetBlocks.get());
            previousItems = new ArrayList<>(miner.targetItems.get());
            if (ancientDebris.get()) {
                miner.targetBlocks.set(new ArrayList<>(List.of(Blocks.ANCIENT_DEBRIS)));
                miner.targetItems.set(new ArrayList<>(List.of(Items.ANCIENT_DEBRIS)));
            } else {
                miner.targetBlocks.set(new ArrayList<>(List.of(Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE)));
                miner.targetItems.set(new ArrayList<>(List.of(Items.DIAMOND)));
            }
            changedMinerTargets = true;
            BotSupport.enable(this, InfinityMiner.class);
            info("Started Infinity Miner for %s.", ancientDebris.get() ? "ancient debris" : "diamonds");
            return;
        }

        if (!BaritoneUtils.IS_AVAILABLE) {
            error("Baritone is required for Auto Ore Miner.");
            toggle();
            return;
        }

        if (ancientDebris.get()) PathManagers.get().mine(Blocks.ANCIENT_DEBRIS);
        else PathManagers.get().mine(Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE);
        startedMine = true;
        info("Baritone is pathing to the selected ores.");
    }

    private boolean holdPickaxe(meteordevelopment.meteorclient.utils.player.FindItemResult pick) {
        if (pick.isHotbar()) {
            InvUtils.swap(pick.slot(), false);
            return true;
        }
        int slot = mc.player.getInventory().getSelectedSlot();
        InvUtils.move().from(pick.slot()).toHotbar(slot);
        return mc.player.getMainHandItem().is(net.minecraft.tags.ItemTags.PICKAXES);
    }

    @Override
    public void onDeactivate() {
        InfinityMiner miner = Modules.get().get(InfinityMiner.class);
        BotSupport.releaseAll(this);
        if (miner != null && changedMinerTargets) {
            miner.targetBlocks.set(previousBlocks);
            miner.targetItems.set(previousItems);
            changedMinerTargets = false;
        }
        if (startedMine) {
            PathManagers.get().stop();
            startedMine = false;
        }
    }
}
