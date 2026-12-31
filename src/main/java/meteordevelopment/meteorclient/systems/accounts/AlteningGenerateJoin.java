/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.accounts;

import meteordevelopment.meteorclient.gui.WidgetScreen;
import meteordevelopment.meteorclient.mixin.JoinMultiplayerScreenAccessor;
import meteordevelopment.meteorclient.mixin.NetworkServerEntryAccessor;
import meteordevelopment.meteorclient.systems.accounts.types.TheAlteningAccount;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.misc.AutoReconnect;
import meteordevelopment.meteorclient.utils.network.MeteorExecutor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.server.LanServer;

import java.util.concurrent.atomic.AtomicBoolean;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public final class AlteningGenerateJoin {
    private static final AtomicBoolean RUNNING = new AtomicBoolean();
    private static final java.util.concurrent.atomic.AtomicInteger RUN = new java.util.concurrent.atomic.AtomicInteger();

    private AlteningGenerateJoin() {
    }

    public interface Listener {
        void status(String message, boolean error);

        void finished(boolean loggedIn, boolean connecting);
    }

    public static boolean isRunning() {
        return RUNNING.get();
    }

    public static boolean enabled() {
        Config config = Config.get();
        return config == null || config.alteningGenerateJoin.get();
    }

    public static void start(Screen origin, String apiKeyOverride, Listener listener) {
        if (!enabled()) {
            listener.status("Generate & Join is turned off.", true);
            listener.finished(false, false);
            return;
        }

        if (!RUNNING.compareAndSet(false, true)) {
            listener.status("Generate & Join is already running.", true);
            listener.finished(false, false);
            return;
        }

        String key = apiKeyOverride == null ? "" : apiKeyOverride.trim();
        if (key.isEmpty()) key = Accounts.get().getAlteningApiKey();
        if (key.isEmpty()) {
            RUNNING.set(false);
            listener.status("No TheAltening API key is saved.", true);
            listener.finished(false, false);
            return;
        }

        Accounts.get().setAlteningApiKey(key);
        ServerTarget target = resolveTarget(origin);
        String savedKey = key;
        int run = RUN.incrementAndGet();
        listener.status("Generating alt...", false);

        MeteorExecutor.execute(() -> {
            try {
                run(savedKey, target, origin, run, listener);
            } catch (RuntimeException e) {
                fail(listener, "Generate failed.");
            }
        });
    }

    private static void run(String key, ServerTarget target, Screen origin, int run, Listener listener) {
        TheAlteningClient.ApiResult generated = new TheAlteningClient().generate(key);
        if (!generated.success()) {
            fail(listener, generateError(generated.error()));
            return;
        }

        status(listener, "Adding account...", false);
        TheAlteningAccount account = new TheAlteningAccount(generated.token());
        if (!account.fetchInfo()) {
            fail(listener, loginError(account.getLastError()));
            return;
        }

        Accounts.get().add(account);
        status(listener, "Logging in as " + account.getUsername() + "...", false);
        if (!account.login()) {
            fail(listener, loginError(account.getLastError()));
            return;
        }

        account.getCache().loadHead();
        Accounts.get().save();

        if (target == null) {
            status(listener, "Logged in as " + account.getUsername() + ". No server selected.", false);
            finish(listener, true, false);
            return;
        }

        status(listener, "Connecting to " + target.label() + "...", false);
        mc.execute(() -> {
            if (RUN.get() != run || mc.level != null || mc.gui.screen() instanceof ConnectScreen || !stillOnOrigin(origin)) {
                RUNNING.set(false);
                listener.status("Logged in. Connection skipped because the screen changed.", false);
                listener.finished(true, false);
                return;
            }
            Screen parent = connectParent(origin);
            ConnectScreen.startConnecting(parent, mc, target.address(), target.data(), false, null);
            RUNNING.set(false);
            listener.finished(true, true);
        });
    }

    private static boolean stillOnOrigin(Screen origin) {
        Screen screen = mc.gui.screen();
        while (screen != null) {
            if (screen == origin) return true;
            if (screen instanceof WidgetScreen widget) screen = widget.parent;
            else return false;
        }
        return false;
    }

    private static void status(Listener listener, String message, boolean error) {
        mc.execute(() -> listener.status(message, error));
    }

    private static void fail(Listener listener, String message) {
        mc.execute(() -> {
            RUNNING.set(false);
            listener.status(message, true);
            listener.finished(false, false);
        });
    }

    private static void finish(Listener listener, boolean loggedIn, boolean connecting) {
        mc.execute(() -> {
            RUNNING.set(false);
            listener.finished(loggedIn, connecting);
        });
    }

    static String generateError(String error) {
        if (error == null || error.isBlank()) return "Generate failed.";
        if (error.equals("No TheAltening API key is saved.")
            || error.equals("Save a TheAltening API key first.")
            || error.equals("This TheAltening plan does not include API access.")
            || error.equals("TheAltening daily alt limit has been reached.")
            || error.equals("TheAltening API key was rejected.")
            || error.equals("TheAltening TLS certificate was rejected.")) {
            return error.equals("Save a TheAltening API key first.") ? "No TheAltening API key is saved." : error;
        }
        if (error.startsWith("Generate failed")) return error;
        return "Generate failed: " + error;
    }

    static String loginError(String error) {
        if (error == null || error.isBlank()) return "TheAltening login failed.";
        if (error.startsWith("TheAltening login failed") || error.equals("TheAltening TLS certificate was rejected.")) return error;
        return "TheAltening login failed: " + error;
    }

    private static Screen connectParent(Screen origin) {
        Screen screen = origin;
        while (screen != null) {
            if (screen instanceof JoinMultiplayerScreen) return screen;
            if (screen instanceof WidgetScreen widget) screen = widget.parent;
            else break;
        }
        return new TitleScreen();
    }

    private static ServerTarget resolveTarget(Screen origin) {
        ServerData selected = selectedServer(origin);
        if (selected != null && selected.ip != null && !selected.ip.isBlank() && ServerAddress.isValidAddress(selected.ip)) {
            return new ServerTarget(ServerAddress.parseString(selected.ip), selected);
        }

        AutoReconnect reconnect = Modules.get().get(AutoReconnect.class);
        if (reconnect != null && reconnect.lastServerConnection != null && reconnect.lastServerConnection.right() != null) {
            ServerData last = reconnect.lastServerConnection.right();
            if (last.ip != null && ServerAddress.isValidAddress(last.ip)) {
                return new ServerTarget(reconnect.lastServerConnection.left(), last);
            }
        }

        String lastIp = mc.options == null ? null : mc.options.lastMpIp;
        if (lastIp != null && !lastIp.isBlank() && ServerAddress.isValidAddress(lastIp)) {
            ServerData data = new ServerData(lastIp, lastIp, ServerData.Type.OTHER);
            return new ServerTarget(ServerAddress.parseString(lastIp), data);
        }

        return null;
    }

    private static ServerData selectedServer(Screen origin) {
        Screen screen = origin;
        while (screen != null) {
            if (screen instanceof JoinMultiplayerScreen multiplayer) {
                ServerSelectionList list = ((JoinMultiplayerScreenAccessor) multiplayer).meteor$getServerSelectionList();
                if (list == null) return null;
                ServerSelectionList.Entry entry = list.getSelected();
                if (entry instanceof ServerSelectionList.OnlineServerEntry online) return online.getServerData();
                if (entry instanceof NetworkServerEntryAccessor lanEntry) {
                    LanServer lan = lanEntry.meteor$getServerData();
                    if (lan != null && lan.getAddress() != null && !lan.getAddress().isBlank()) {
                        String name = lan.getMotd() == null || lan.getMotd().isBlank() ? lan.getAddress() : lan.getMotd();
                        return new ServerData(name, lan.getAddress(), ServerData.Type.LAN);
                    }
                }
                return null;
            }
            if (screen instanceof WidgetScreen widget) screen = widget.parent;
            else return null;
        }
        return null;
    }

    private record ServerTarget(ServerAddress address, ServerData data) {
        String label() {
            if (data.name != null && !data.name.isBlank() && !data.name.equals(data.ip)) return data.name + " (" + data.ip + ")";
            return data.ip;
        }
    }
}
