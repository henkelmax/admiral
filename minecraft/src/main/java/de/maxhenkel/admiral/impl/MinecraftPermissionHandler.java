package de.maxhenkel.admiral.impl;

import com.mojang.serialization.MapCodec;
import de.maxhenkel.admiral.annotations.RequiresMinecraftPermission;
import de.maxhenkel.admiral.impl.permissions.*;
import de.maxhenkel.admiral.permissions.PermissionManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.permissions.PermissionSetSupplier;

import javax.annotation.Nullable;
import java.lang.reflect.AnnotatedElement;
import java.util.List;
import java.util.function.Predicate;

public class MinecraftPermissionHandler<S extends PermissionSetSupplier> extends PermissionHandler<S> {

    public MinecraftPermissionHandler(@Nullable PermissionManager<S> permissionManager) {
        super(permissionManager);
    }

    @Override
    public List<Permission> getPermissions(AnnotatedElement element) {
        List<Permission> permissions = super.getPermissions(element);
        for (RequiresMinecraftPermission requiredPermission : element.getDeclaredAnnotationsByType(RequiresMinecraftPermission.class)) {
            net.minecraft.server.permissions.Permission permission = net.minecraft.server.permissions.Permission.Atom.create(Identifier.parse(requiredPermission.value()));
            net.minecraft.server.permissions.Permission fallbackPermission = requiredPermission.level() < 0 ? null : levelPermission(requiredPermission.level());
            permissions.add(new MinecraftPermission(permission, fallbackPermission));
        }
        return permissions;
    }

    @Override
    public Predicate<S> createRequirement(Predicate<Predicate<Permission>> permissionCheck) {
        PermissionSetCheck check = new PermissionSetCheck(permissionSet -> permissionCheck.test(permission -> hasPermission(permissionSet, permission)));
        return new PermissionProviderCheck<>(check);
    }

    @Override
    public boolean canExecute(S source, Permission permission) {
        if (permission instanceof PermissionNode) {
            return hasSourcePermission(source, permission);
        }
        return true;
    }

    private static boolean hasPermission(PermissionSet permissionSet, Permission permission) {
        return switch (permission) {
            case PermissionNode ignored -> true;
            case PermissionLevel level -> permissionSet.hasPermission(levelPermission(level.getPermissionLevel()));
            case MinecraftPermission minecraftPermission -> hasMinecraftPermission(permissionSet, minecraftPermission);
            default -> throw new IllegalArgumentException(String.format("Unsupported permission %s", permission.getClass().getSimpleName()));
        };
    }

    private static boolean hasMinecraftPermission(PermissionSet permissionSet, MinecraftPermission permission) {
        if (permissionSet.hasPermission(permission.getPermission())) {
            return true;
        }
        return permission.getFallbackPermission() != null && permissionSet.hasPermission(permission.getFallbackPermission());
    }

    private static net.minecraft.server.permissions.Permission levelPermission(int level) {
        return new net.minecraft.server.permissions.Permission.HasCommandLevel(net.minecraft.server.permissions.PermissionLevel.byId(level));
    }

    private static class PermissionSetCheck implements PermissionCheck {

        private final Predicate<PermissionSet> predicate;

        public PermissionSetCheck(Predicate<PermissionSet> predicate) {
            this.predicate = predicate;
        }

        @Override
        public boolean check(PermissionSet permissionSet) {
            return predicate.test(permissionSet);
        }

        @Override
        public MapCodec<? extends PermissionCheck> codec() {
            // This is only used for the command report. As we don't want to have loader specific registration code, this is the cleanest way of doing this at the moment.
            return PermissionCheck.AlwaysPass.MAP_CODEC;
        }
    }

}
