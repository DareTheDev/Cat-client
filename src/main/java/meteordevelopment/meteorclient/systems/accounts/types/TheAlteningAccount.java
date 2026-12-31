/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.accounts.types;

import com.mojang.util.UndashedUuid;
import meteordevelopment.meteorclient.mixin.MinecraftAccessor;
import meteordevelopment.meteorclient.systems.accounts.Account;
import meteordevelopment.meteorclient.systems.accounts.AccountType;
import meteordevelopment.meteorclient.systems.accounts.Accounts;
import meteordevelopment.meteorclient.systems.accounts.AlteningSessionService;
import meteordevelopment.meteorclient.systems.accounts.TheAlteningClient;
import meteordevelopment.meteorclient.systems.accounts.TokenAccount;
import meteordevelopment.meteorclient.utils.misc.NbtException;
import net.minecraft.client.User;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Services;

import java.util.Optional;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class TheAlteningAccount extends Account<TheAlteningAccount> implements TokenAccount {
    private static final TheAlteningClient CLIENT = new TheAlteningClient();

    private String token;
    private String accessToken;
    private String lastError;

    public TheAlteningAccount(String token) {
        super(AccountType.TheAltening, token);
        this.token = token;
    }

    @Override
    public boolean fetchInfo() {
        lastError = null;
        TheAlteningClient.AuthResult result = CLIENT.authenticate(token);
        if (!result.success()) {
            lastError = result.error();
            return false;
        }

        String apiKey = Accounts.get().getAlteningApiKey();
        if (apiKey != null && !apiKey.isBlank()) {
            TheAlteningClient.ApiResult info = CLIENT.info(apiKey, token);
            if (!info.success() && info.error() != null && info.error().toLowerCase().contains("expired")) {
                lastError = info.error();
                return false;
            }
        }

        accessToken = result.accessToken();
        cache.username = result.username();
        cache.uuid = result.uuid();
        cache.loadHead();
        return true;
    }

    @Override
    public boolean login() {
        lastError = null;
        if (accessToken == null || cache.username.isEmpty() || cache.uuid.isEmpty()) {
            lastError = "Log in again before using this TheAltening account.";
            return false;
        }

        super.login();

        try {
            setSession(new User(cache.username, UndashedUuid.fromStringLenient(cache.uuid), accessToken, Optional.empty(), Optional.empty()));
            installSessionService();
            return true;
        } catch (Exception e) {
            lastError = "Failed to switch to the TheAltening account.";
            return false;
        }
    }

    private void installSessionService() {
        Services current = mc.services();
        Services replaced = new Services(
            new AlteningSessionService(current.sessionService(), CLIENT),
            current.servicesKeySet(),
            current.profileRepository(),
            current.nameToIdCache(),
            current.profileResolver()
        );
        ((MinecraftAccessor) mc).meteor$setServices(replaced);
    }

    public String getLastError() {
        return lastError;
    }

    @Override
    public String getToken() {
        return token;
    }

    @Override
    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();

        tag.putString("type", type.name());
        tag.putString("name", name);
        tag.putString("token", token);
        tag.put("cache", cache.toTag());

        return tag;
    }

    @Override
    public TheAlteningAccount fromTag(CompoundTag tag) {
        if (tag.getString("name").isEmpty() || tag.getCompound("cache").isEmpty() || tag.getString("token").isEmpty())
            throw new NbtException();

        name = tag.getString("name").get();
        token = tag.getString("token").get();
        cache.fromTag(tag.getCompound("cache").get());

        return this;
    }
}
