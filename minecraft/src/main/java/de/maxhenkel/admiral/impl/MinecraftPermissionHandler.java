package de.maxhenkel.admiral.impl;

import com.mojang.serialization.MapCodec;
import de.maxhenkel.admiral.annotations.RequiresFabricPermission;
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
    protected List<Permission> getPermissions(AnnotatedElement element) {
        List<Permission> permissions = super.getPermissions(element);
        RequiresMinecraftPermission minecraftPermission = element.getDeclaredAnnotation(RequiresMinecraftPermission.class);
        if (minecraftPermission != null) {
            net.minecraft.server.permissions.Permission permission = net.minecraft.server.permissions.Permission.Atom.create(Identifier.parse(minecraftPermission.value()));
            net.minecraft.server.permissions.Permission fallbackPermission = minecraftPermission.level() < 0 ? null : levelPermission(minecraftPermission.level());
            permissions.add(new MinecraftPermission(permission, fallbackPermission));
        }
        RequiresFabricPermission fabricPermission = element.getDeclaredAnnotation(RequiresFabricPermission.class);
        if (fabricPermission != null) {
            net.minecraft.server.permissions.PermissionLevel defaultLevel = fabricPermission.level() < 0 ? null : net.minecraft.server.permissions.PermissionLevel.byId(fabricPermission.level());
            permissions.add(new FabricPermission(Identifier.parse(fabricPermission.value()), defaultLevel));
        }
        return permissions;
    }

    @Override
    public Predicate<S> createRequirement(List<Permission> permissions) {
        if (permissions.stream().anyMatch(permission -> permission instanceof FabricPermission)) {
            return createFabricRequirement(permissions);
        }
        PermissionSetCheck check = new PermissionSetCheck(permissionSet -> permissions.stream().anyMatch(permission -> hasPermission(permissionSet, permission)));
        return new PermissionProviderCheck<>(check);
    }

    /**
     * Fabric permission checks can't be combined, so the node is visible to everyone if the commands sharing it have different permissions.
     * Each command still checks its own permission when it's executed.
     */
    private Predicate<S> createFabricRequirement(List<Permission> permissions) {
        if (permissions.stream().distinct().count() > 1) {
            return PermissionProviderCheck.ALWAYS_PASS.cast();
        }
        return FabricPermissionRequirement.create((FabricPermission) permissions.getFirst());
    }

    @Override
    public boolean hasSourcePermission(S source, Permission permission) {
        return switch (permission) {
            case PermissionNode ignored -> super.hasSourcePermission(source, permission);
            case FabricPermission fabricPermission -> FabricPermissionRequirement.create(fabricPermission).test(source);
            default -> hasPermission(source.permissions(), permission);
        };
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
