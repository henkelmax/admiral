package de.maxhenkel.admiral.impl.permissions;

public class PermissionLevel implements Permission {

    protected int permissionLevel;

    public PermissionLevel(int permissionLevel) {
        this.permissionLevel = permissionLevel;
    }

    public int getPermissionLevel() {
        return permissionLevel;
    }

}
