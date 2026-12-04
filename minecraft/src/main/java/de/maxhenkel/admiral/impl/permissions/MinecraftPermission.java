package de.maxhenkel.admiral.impl.permissions;

import javax.annotation.Nullable;

public class MinecraftPermission implements Permission {

    protected net.minecraft.server.permissions.Permission permission;
    @Nullable
    protected net.minecraft.server.permissions.Permission fallbackPermission;

    public MinecraftPermission(net.minecraft.server.permissions.Permission permission, @Nullable net.minecraft.server.permissions.Permission fallbackPermission) {
        this.permission = permission;
        this.fallbackPermission = fallbackPermission;
    }

    public net.minecraft.server.permissions.Permission getPermission() {
        return permission;
    }

    @Nullable
    public net.minecraft.server.permissions.Permission getFallbackPermission() {
        return fallbackPermission;
    }

}
