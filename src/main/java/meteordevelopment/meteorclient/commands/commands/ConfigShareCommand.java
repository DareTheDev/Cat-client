/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.systems.config.ConfigShare;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;

import java.nio.file.Path;

public class ConfigShareCommand extends Command {
    public ConfigShareCommand() {
        super("share-config", "Exports or imports the current module config as a short code.", "config-code");
    }

    @Override
    public void build(LiteralArgumentBuilder<SuggestionContext> builder) {
        builder.then(literal("export").executes(_ -> {
            String code = ConfigShare.exportCode();
            if (code == null) {
                error("Could not export the config.");
                return SINGLE_SUCCESS;
            }
            mc.keyboardHandler.setClipboard(code);
            info("Config code copied to the clipboard. (%d characters)", code.length());
            return SINGLE_SUCCESS;
        }));

        builder.then(literal("import")
            .executes(_ -> {
                if (ConfigShare.importCode(mc.keyboardHandler.getClipboard())) info("Imported the config from the clipboard.");
                else error("Clipboard does not contain a valid config code.");
                return SINGLE_SUCCESS;
            })
            .then(argument("code", StringArgument.greedyString()).executes(context -> {
                if (ConfigShare.importCode(StringArgument.getString(context, "code"))) info("Imported the config code.");
                else error("That config code is not valid.");
                return SINGLE_SUCCESS;
            }))
        );

        builder.then(literal("export-file").executes(_ -> {
            Path path = MeteorClient.FOLDER.toPath().resolve("shared-config.txt");
            if (ConfigShare.exportFile(path)) info("Wrote config to %s.", path);
            else error("Could not write the config file.");
            return SINGLE_SUCCESS;
        }));

        builder.then(literal("import-file").executes(_ -> {
            Path path = MeteorClient.FOLDER.toPath().resolve("shared-config.txt");
            if (ConfigShare.importFile(path)) info("Imported config from %s.", path);
            else error("Could not import the config file.");
            return SINGLE_SUCCESS;
        }));
    }
}
