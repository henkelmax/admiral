package de.maxhenkel.admiral.impl.permissions;

public class MinecraftPermission implements Permission {

    protected net.minecraft.server.permissions.Permission permission;

    public MinecraftPermission(net.minecraft.server.permissions.Permission permission) {
        this.permission = permission;
    }

    public net.minecraft.server.permissions.Permission getPermission() {
        return permission;
    }

}
