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
import net.minecraft.world.level.block.Blocks;

public class AutoOreMinerBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> ancientDebris = sgGeneral.add(new BoolSetting.Builder()
        .name("ancient-debris")
        .description("Mine ancient debris instead of diamonds. Useful on nether anarchy routes.")
        .defaultValue(false)
        .build()
    );

    public AutoOreMinerBot() {
        super(Categories.Bots, "auto-ore-miner", "Mines diamonds or ancient debris using Baritone/Infinity Miner.");
    }

    @Override
    public void onActivate() {
        InfinityMiner miner = Modules.get().get(InfinityMiner.class);
        if (miner != null) {
            miner.enable();
            info("Started Infinity Miner. Configure its target blocks for safer routes.");
            return;
        }

        if (!BaritoneUtils.IS_AVAILABLE) {
            error("Baritone is required for Auto Ore Miner.");
            toggle();
            return;
        }

        if (ancientDebris.get()) PathManagers.get().mine(Blocks.ANCIENT_DEBRIS);
        else PathManagers.get().mine(Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE);
        info("Baritone is pathing to the selected ores.");
    }

    @Override
    public void onDeactivate() {
        InfinityMiner miner = Modules.get().get(InfinityMiner.class);
        if (miner != null) miner.disable();
        BotSupport.stopPath();
    }
}
