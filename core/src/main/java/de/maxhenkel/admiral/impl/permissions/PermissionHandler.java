package de.maxhenkel.admiral.impl.permissions;

import de.maxhenkel.admiral.annotations.RequiresPermission;
import de.maxhenkel.admiral.annotations.RequiresPermissionLevel;
import de.maxhenkel.admiral.impl.PermissionLevelManager;
import de.maxhenkel.admiral.permissions.PermissionManager;

import javax.annotation.Nullable;
import java.lang.reflect.AnnotatedElement;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class PermissionHandler<S> {

    @Nullable
    protected final PermissionManager<S> permissionManager;

    public PermissionHandler(@Nullable PermissionManager<S> permissionManager) {
        this.permissionManager = permissionManager;
    }

    public List<Permission> getPermissions(AnnotatedElement element) {
        List<Permission> permissions = new ArrayList<>();
        for (RequiresPermission requiredPermission : element.getDeclaredAnnotationsByType(RequiresPermission.class)) {
            permissions.add(new PermissionNode(requiredPermission.value()));
        }
        RequiresPermissionLevel requiredPermissionLevel = element.getDeclaredAnnotation(RequiresPermissionLevel.class);
        if (requiredPermissionLevel != null) {
            permissions.add(new PermissionLevel(requiredPermissionLevel.value()));
        }
        return permissions;
    }

    public Predicate<S> createRequirement(Predicate<Predicate<Permission>> permissionCheck) {
        return source -> permissionCheck.test(permission -> hasSourcePermission(source, permission));
    }

    /**
     * Overridden by MinecraftPermissionHandler to handle permission nodes, as they cant be checked in advance.
     */
    public boolean canExecute(S source, Permission permission) {
        return true;
    }

    protected boolean hasSourcePermission(S source, Permission permission) {
        if (permission instanceof PermissionNode) {
            return permissionManager == null || permissionManager.hasPermission(source, ((PermissionNode) permission).getPermission());
        }
        if (permission instanceof PermissionLevel) {
            PermissionLevelManager.PermissionLevelAccessor<S> permissionLevelAccessor = PermissionLevelManager.getPermissionLevelAccessor();
            if (permissionLevelAccessor == null) {
                throw new IllegalStateException("Command source does not have a permission level");
            }
            return permissionLevelAccessor.hasPermissionLevel(source, ((PermissionLevel) permission).getPermissionLevel());
        }
        throw new IllegalArgumentException(String.format("Unsupported permission %s", permission.getClass().getSimpleName()));
    }

}
