/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.screens.accounts;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WLabel;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.widgets.pressable.WCheckbox;
import meteordevelopment.meteorclient.systems.accounts.Accounts;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.accounts.AlteningGenerateJoin;
import meteordevelopment.meteorclient.systems.accounts.TheAlteningClient;
import meteordevelopment.meteorclient.systems.accounts.types.TheAlteningAccount;
import meteordevelopment.meteorclient.utils.network.MeteorExecutor;
import meteordevelopment.meteorclient.utils.render.color.Color;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class AddAlteningAccountScreen extends AddAccountScreen {
    private WLabel status;
    private String tokenValue = "";
    private String apiKeyValue;

    public AddAlteningAccountScreen(GuiTheme theme, AccountsScreen parent) {
        super(theme, "Add The Altening Account", parent);
    }

    @Override
    public void initWidgets() {
        WTable t = add(theme.table()).widget();

        status = t.add(theme.label("")).expandX().widget();
        t.row();

        if (apiKeyValue == null) apiKeyValue = Accounts.get().getAlteningApiKey();

        t.add(theme.label("Token: "));
        WTextBox token = t.add(theme.textBox(tokenValue)).minWidth(400).expandX().widget();
        token.setFocused(true);
        token.action = () -> tokenValue = token.get();
        t.row();

        t.add(theme.label("API key: "));
        WTextBox apiKey = t.add(theme.textBox(apiKeyValue)).minWidth(400).expandX().widget();
        apiKey.action = () -> apiKeyValue = apiKey.get();
        t.row();

        WButton saveKey = t.add(theme.button("Save API key")).expandX().widget();
        saveKey.action = () -> {
            Accounts.get().setAlteningApiKey(apiKey.get());
            setStatus("API key saved.", false);
        };
        t.row();

        WButton generate = t.add(theme.button("Generate alt")).expandX().widget();
        generate.action = () -> {
            String key = apiKey.get().trim();
            if (key.isEmpty()) key = Accounts.get().getAlteningApiKey();
            if (key.isEmpty()) {
                setStatus("No TheAltening API key is saved.", true);
                return;
            }

            Accounts.get().setAlteningApiKey(key);
            locked = true;
            setStatus("Generating alt...", false);
            String savedKey = key;
            MeteorExecutor.execute(() -> {
                TheAlteningClient.ApiResult result = new TheAlteningClient().generate(savedKey);
                mc.execute(() -> {
                    locked = false;
                    if (!result.success()) {
                        setStatus(result.error(), true);
                        return;
                    }
                    token.set(result.token());
                    tokenValue = result.token();
                    setStatus(result.expires() == null ? "Generated a new alt token." : "Generated a new alt token. Expires " + result.expires() + ".", false);
                });
            });
        };
        t.row();

        add = t.add(theme.button("Add")).expandX().widget();
        add.action = () -> addToken(token.get().trim(), apiKey.get().trim());
        t.row();

        if (AlteningGenerateJoin.enabled()) {
            WButton generateJoin = t.add(theme.button("Generate & Join")).expandX().widget();
            generateJoin.action = () -> {
                if (locked || AlteningGenerateJoin.isRunning()) return;
                locked = true;
                AlteningGenerateJoin.start(this, apiKey.get(), new AlteningGenerateJoin.Listener() {
                    @Override
                    public void status(String message, boolean error) {
                        setStatus(message, error);
                    }

                    @Override
                    public void finished(boolean loggedIn, boolean connecting) {
                        locked = false;
                        if (loggedIn && !connecting) {
                            onClose();
                            parent.reload();
                        }
                    }
                });
            };
            t.row();
        }

        t.add(theme.label("Generate & Join: "));
        WCheckbox generateJoinToggle = t.add(theme.checkbox(Config.get().alteningGenerateJoin.get())).widget();
        generateJoinToggle.action = () -> {
            tokenValue = token.get();
            apiKeyValue = apiKey.get();
            Config.get().alteningGenerateJoin.set(generateJoinToggle.checked);
            reload();
        };
        t.row();

        t.add(theme.label("Allow insecure TheAltening login: "));
        WCheckbox insecure = t.add(theme.checkbox(Config.get().allowInsecureAlteningLogin.get())).widget();
        insecure.action = () -> Config.get().allowInsecureAlteningLogin.set(insecure.checked);
        t.row();

        WLabel warning = t.add(theme.label("Warning: the alt token can be read by anyone on the network.")).expandX().widget();
        warning.color = new Color(255, 180, 80);
        t.row();

        enterAction = add.action;
    }

    private void addToken(String token, String apiKey) {
        if (token.isEmpty()) {
            setStatus("Enter a TheAltening token.", true);
            return;
        }

        if (!apiKey.isEmpty()) Accounts.get().setAlteningApiKey(apiKey);

        locked = true;
        setStatus("Checking token...", false);
        TheAlteningAccount account = new TheAlteningAccount(token);

        MeteorExecutor.execute(() -> {
            if (!apiKey.isEmpty() || !Accounts.get().getAlteningApiKey().isBlank()) {
                TheAlteningClient.ApiResult info = new TheAlteningClient().info(Accounts.get().getAlteningApiKey(), token);
                if (!info.success()) {
                    mc.execute(() -> {
                        locked = false;
                        setStatus(info.error(), true);
                    });
                    return;
                }
            }

            if (!account.fetchInfo()) {
                mc.execute(() -> {
                    locked = false;
                    setStatus(account.getLastError() == null ? "Invalid TheAltening token." : account.getLastError(), true);
                });
                return;
            }

            Accounts.get().add(account);
            boolean loggedIn = account.login();
            if (loggedIn) {
                account.getCache().loadHead(parent::reload);
                Accounts.get().save();
            }

            mc.execute(() -> {
                locked = false;
                if (!loggedIn) {
                    setStatus(account.getLastError() == null ? "TheAltening login failed." : account.getLastError(), true);
                    return;
                }
                onClose();
                parent.reload();
            });
        });
    }

    private void setStatus(String message, boolean error) {
        if (status == null) return;
        status.set(message == null ? "" : message);
        status.color = error ? new Color(255, 80, 80) : new Color(180, 180, 180);
    }
}
