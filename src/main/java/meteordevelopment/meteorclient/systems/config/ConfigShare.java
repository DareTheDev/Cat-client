/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.config;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

public final class ConfigShare {
    private ConfigShare() {
    }

    public static String exportCode() {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            NbtIo.writeCompressed(Modules.get().toTag(), out);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
        } catch (Exception e) {
            MeteorClient.LOG.error("Failed to export config code.", e);
            return null;
        }
    }

    public static boolean importCode(String code) {
        if (code == null || code.isBlank()) return false;
        try {
            byte[] data = Base64.getUrlDecoder().decode(code.trim());
            if (data.length > 1_000_000) return false;
            CompoundTag tag = NbtIo.readCompressed(new ByteArrayInputStream(data), NbtAccounter.create(2_000_000));
            if (!validModules(tag)) return false;
            Modules.get().fromTag(tag);
            Modules.get().save();
            return true;
        } catch (Exception e) {
            MeteorClient.LOG.error("Failed to import config code.", e);
            return false;
        }
    }

    private static boolean validModules(CompoundTag tag) {
        if (tag == null || !tag.contains("modules")) return false;
        var modules = tag.getListOrEmpty("modules");
        if (modules.isEmpty()) return false;
        for (var entry : modules) {
            if (!(entry instanceof CompoundTag module) || module.getStringOr("name", "").isBlank()) return false;
        }
        return true;
    }

    public static boolean exportFile(Path path) {
        String code = exportCode();
        if (code == null) return false;
        try {
            Files.writeString(path, code);
            return true;
        } catch (Exception e) {
            MeteorClient.LOG.error("Failed to write config file.", e);
            return false;
        }
    }

    public static boolean importFile(Path path) {
        try {
            return importCode(Files.readString(path));
        } catch (Exception e) {
            MeteorClient.LOG.error("Failed to read config file.", e);
            return false;
        }
    }
}
