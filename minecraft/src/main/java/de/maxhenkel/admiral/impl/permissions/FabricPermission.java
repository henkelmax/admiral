package de.maxhenkel.admiral.impl.permissions;

import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.PermissionLevel;

import javax.annotation.Nullable;
import java.util.Objects;

public class FabricPermission implements Permission {

    protected Identifier permission;
    @Nullable
    protected PermissionLevel defaultLevel;

    public FabricPermission(Identifier permission, @Nullable PermissionLevel defaultLevel) {
        this.permission = permission;
        this.defaultLevel = defaultLevel;
    }

    public Identifier getPermission() {
        return permission;
    }

    @Nullable
    public PermissionLevel getDefaultLevel() {
        return defaultLevel;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof FabricPermission other)) {
            return false;
        }
        return permission.equals(other.permission) && defaultLevel == other.defaultLevel;
    }

    @Override
    public int hashCode() {
        return Objects.hash(permission, defaultLevel);
    }

}
