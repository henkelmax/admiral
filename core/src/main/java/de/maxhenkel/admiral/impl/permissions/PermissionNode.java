package de.maxhenkel.admiral.impl.permissions;

public class PermissionNode implements Permission {

    protected String permission;

    public PermissionNode(String permission) {
        this.permission = permission;
    }

    public String getPermission() {
        return permission;
    }

}
