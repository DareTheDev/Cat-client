/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.bots;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;

public class AutoTpaBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<String> player = sgGeneral.add(new StringSetting.Builder()
        .name("player")
        .description("Player name to send the teleport request to.")
        .defaultValue("")
        .build()
    );

    private final Setting<String> command = sgGeneral.add(new StringSetting.Builder()
        .name("command")
        .description("Command template. {player} is replaced with the target name.")
        .defaultValue("/tpa {player}")
        .build()
    );

    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay")
        .description("Seconds between requests.")
        .defaultValue(15)
        .min(3)
        .sliderMax(60)
        .build()
    );

    private int timer;

    public AutoTpaBot() {
        super(Categories.Bots, "auto-tpa", "Sends repeated /tpa or /tpahere requests to a configured player.");
    }

    @Override
    public void onActivate() {
        timer = 0;
        if (player.get().isBlank()) warning("Set a player name first.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (player.get().isBlank()) return;
        if (timer++ < delay.get() * 20) return;
        timer = 0;
        ChatUtils.sendPlayerMsg(command.get().replace("{player}", player.get().trim()));
    }
}
