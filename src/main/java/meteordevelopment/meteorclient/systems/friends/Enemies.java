/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.friends;

import meteordevelopment.meteorclient.systems.System;
import meteordevelopment.meteorclient.systems.Systems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public class Enemies extends System<Enemies> implements Iterable<String> {
    private final List<String> enemies = new ArrayList<>();

    public Enemies() {
        super("enemies");
    }

    public static Enemies get() {
        return Systems.get(Enemies.class);
    }

    public boolean add(String name) {
        if (name == null) return false;
        name = name.trim();
        if (name.isEmpty() || name.contains(" ")) return false;
        if (get(name) != null) return false;

        Friend friend = Friends.get().get(name);
        if (friend != null) Friends.get().remove(friend);

        enemies.add(name);
        Collections.sort(enemies, String.CASE_INSENSITIVE_ORDER);
        save();
        return true;
    }

    public boolean remove(String name) {
        String existing = get(name);
        if (existing == null) return false;
        enemies.remove(existing);
        save();
        return true;
    }

    public String get(String name) {
        if (name == null) return null;
        for (String enemy : enemies) {
            if (enemy.equalsIgnoreCase(name)) return enemy;
        }
        return null;
    }

    public boolean isEnemy(Player player) {
        return player != null && get(player.getName().getString()) != null;
    }

    public boolean isEmpty() {
        return enemies.isEmpty();
    }

    @Override
    public @NonNull Iterator<String> iterator() {
        return enemies.iterator();
    }

    @Override
    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (String enemy : enemies) list.add(StringTag.valueOf(enemy));
        tag.put("enemies", list);
        return tag;
    }

    @Override
    public Enemies fromTag(CompoundTag tag) {
        enemies.clear();
        for (Tag item : tag.getListOrEmpty("enemies")) {
            String name = item.asString().orElse("");
            if (!name.isBlank() && get(name) == null) enemies.add(name);
        }
        Collections.sort(enemies, String.CASE_INSENSITIVE_ORDER);
        return this;
    }
}
