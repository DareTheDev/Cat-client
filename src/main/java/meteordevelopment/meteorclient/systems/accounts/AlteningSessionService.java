/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.accounts;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.exceptions.AuthenticationException;
import com.mojang.authlib.exceptions.AuthenticationUnavailableException;
import com.mojang.authlib.minecraft.InsecurePublicKeyException;
import com.mojang.authlib.minecraft.MinecraftProfileTextures;
import com.mojang.authlib.minecraft.SessionService;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.services.ProfileResult;
import com.mojang.util.UndashedUuid;

import java.net.InetAddress;
import java.util.UUID;

public class AlteningSessionService implements SessionService {
    private final SessionService delegate;
    private final TheAlteningClient client;

    public AlteningSessionService(SessionService delegate, TheAlteningClient client) {
        this.delegate = delegate;
        this.client = client;
    }

    @Override
    public void joinServer(UUID profileId, String authenticationToken, String serverId) throws AuthenticationException {
        TheAlteningClient.JoinResult result = client.join(authenticationToken, UndashedUuid.toString(profileId), serverId);
        if (!result.success()) throw new AuthenticationException(result.error());
    }

    @Override
    public ProfileResult hasJoinedServer(String profileName, String serverId, InetAddress address) throws AuthenticationUnavailableException {
        return delegate.hasJoinedServer(profileName, serverId, address);
    }

    @Override
    public Property getPackedTextures(GameProfile profile) {
        return delegate.getPackedTextures(profile);
    }

    @Override
    public MinecraftProfileTextures unpackTextures(Property packedTextures) {
        return delegate.unpackTextures(packedTextures);
    }

    @Override
    public ProfileResult fetchProfile(UUID profileId, boolean requireSecure) {
        return delegate.fetchProfile(profileId, requireSecure);
    }

    @Override
    public String getSecurePropertyValue(Property property) throws InsecurePublicKeyException {
        return delegate.getSecurePropertyValue(property);
    }
}
