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

    @Nullable
    public Permission getPermission(AnnotatedElement element) {
        List<Permission> permissions = getPermissions(element);
        if (permissions.size() > 1) {
            throw new IllegalStateException(String.format("%s has more than one permission", element));
        }
        return permissions.isEmpty() ? null : permissions.get(0);
    }

    protected List<Permission> getPermissions(AnnotatedElement element) {
        List<Permission> permissions = new ArrayList<>();
        RequiresPermission requiredPermission = element.getDeclaredAnnotation(RequiresPermission.class);
        if (requiredPermission != null) {
            permissions.add(new PermissionNode(requiredPermission.value()));
        }
        RequiresPermissionLevel requiredPermissionLevel = element.getDeclaredAnnotation(RequiresPermissionLevel.class);
        if (requiredPermissionLevel != null) {
            permissions.add(new PermissionLevel(requiredPermissionLevel.value()));
        }
        return permissions;
    }

    /**
     * @param permissions the permissions of all commands sharing the node
     * @return a requirement that passes if the source has any of the permissions
     */
    public Predicate<S> createRequirement(List<Permission> permissions) {
        return source -> permissions.stream().anyMatch(permission -> hasSourcePermission(source, permission));
    }

    public boolean hasSourcePermission(S source, Permission permission) {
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
