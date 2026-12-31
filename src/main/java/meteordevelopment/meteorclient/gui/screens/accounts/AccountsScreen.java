/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.screens.accounts;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.gui.widgets.WAccount;
import meteordevelopment.meteorclient.gui.widgets.WLabel;
import meteordevelopment.meteorclient.gui.widgets.containers.WContainer;
import meteordevelopment.meteorclient.gui.widgets.containers.WHorizontalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.widgets.pressable.WCheckbox;
import meteordevelopment.meteorclient.systems.accounts.Account;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.accounts.AccountType;
import meteordevelopment.meteorclient.systems.accounts.Accounts;
import meteordevelopment.meteorclient.systems.accounts.AlteningGenerateJoin;
import meteordevelopment.meteorclient.utils.misc.NbtUtils;
import meteordevelopment.meteorclient.utils.network.MeteorExecutor;
import meteordevelopment.meteorclient.utils.render.color.Color;
import org.jspecify.annotations.Nullable;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class AccountsScreen extends WindowScreen {
    public AccountsScreen(GuiTheme theme) {
        super(theme, "Accounts");
    }

    @Override
    public void initWidgets() {
        // Accounts
        for (Account<?> account : Accounts.get()) {
            WAccount wAccount = add(theme.account(this, account)).expandX().widget();
            wAccount.refreshScreenAction = this::reload;
        }

        // Add account
        WHorizontalList l = add(theme.horizontalList()).expandX().widget();

        addButton(l, "Cracked", () -> mc.gui.setScreen(new AddCrackedAccountScreen(theme, this)));
        addButton(l, "Altening", () -> mc.gui.setScreen(new AddAlteningAccountScreen(theme, this)));
        addButton(l, "Session", () -> mc.gui.setScreen(new AddSessionAccountScreen(theme, this)));
        addButton(l, "Microsoft", () -> mc.gui.setScreen(new AddMicrosoftAccountScreen(theme, this)));

        WLabel status = add(theme.label("")).expandX().widget();
        if (AlteningGenerateJoin.enabled()) {
            WButton generateJoin = add(theme.button("Generate & Join")).expandX().widget();
            generateJoin.action = () -> {
                if (locked || AlteningGenerateJoin.isRunning()) return;
                locked = true;
                AlteningGenerateJoin.start(this, null, new AlteningGenerateJoin.Listener() {
                    @Override
                    public void status(String message, boolean error) {
                        status.set(message == null ? "" : message);
                        status.color = error ? new Color(255, 80, 80) : new Color(180, 180, 180);
                    }

                    @Override
                    public void finished(boolean loggedIn, boolean connecting) {
                        locked = false;
                        if (loggedIn && !connecting) reload();
                    }
                });
            };
        }

        WCheckbox generateJoinToggle = add(theme.checkbox(Config.get().alteningGenerateJoin.get())).widget();
        add(theme.label("Generate & Join"));
        generateJoinToggle.action = () -> {
            Config.get().alteningGenerateJoin.set(generateJoinToggle.checked);
            reload();
        };

        WCheckbox insecure = add(theme.checkbox(Config.get().allowInsecureAlteningLogin.get())).widget();
        add(theme.label("Allow insecure TheAltening login"));
        insecure.action = () -> Config.get().allowInsecureAlteningLogin.set(insecure.checked);

        WLabel warning = add(theme.label("Warning: the alt token can be read by anyone on the network.")).expandX().widget();
        warning.color = new Color(255, 180, 80);
    }

    private void addButton(WContainer c, String text, Runnable action) {
        WButton button = c.add(theme.button(text)).expandX().widget();
        button.action = action;
    }

    public static void addAccount(@Nullable AddAccountScreen screen, AccountsScreen parent, Account<?> account) {
        if (screen != null) screen.locked = true;

        MeteorExecutor.execute(() -> {
            if (!account.fetchInfo()) {
                mc.execute(() -> {
                    if (screen != null) screen.locked = false;
                });
                return;
            }

            Accounts.get().add(account);

            if (account.login()) {
                if (account.getType() != AccountType.Cracked) account.getCache().loadHead(parent::reload);
                Accounts.get().save();
            }

            mc.execute(() -> {
                if (screen != null) {
                    screen.locked = false;
                    screen.onClose();
                }

                parent.reload();
            });
        });
    }

    @Override
    public boolean toClipboard() {
        return NbtUtils.toClipboard(Accounts.get());
    }

    @Override
    public boolean fromClipboard() {
        return NbtUtils.fromClipboard(Accounts.get());
    }
}
