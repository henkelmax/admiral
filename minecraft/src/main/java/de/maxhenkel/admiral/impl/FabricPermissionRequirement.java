package de.maxhenkel.admiral.impl;

import de.maxhenkel.admiral.impl.permissions.FabricPermission;
import net.fabricmc.fabric.api.permission.v1.PermissionContextOwner;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;

import java.util.function.Predicate;

/**
 * Kept separate from {@link MinecraftPermissionHandler}, so the Fabric Permission API is only needed when using Fabric permissions.
 */
public class FabricPermissionRequirement {

    @SuppressWarnings("unchecked")
    public static <S> Predicate<S> create(FabricPermission permission) {
        Predicate<? extends PermissionContextOwner> requirement;
        if (permission.getDefaultLevel() == null) {
            requirement = PermissionPredicates.require(permission.getPermission());
        } else {
            requirement = PermissionPredicates.require(permission.getPermission(), permission.getDefaultLevel());
        }
        return (Predicate<S>) requirement;
    }

}
