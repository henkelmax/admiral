package de.maxhenkel.admiral.annotations;

import de.maxhenkel.admiral.permissions.PermissionManager;

import java.lang.annotation.*;

/**
 * Sets the permission node for a command.
 * Permissions must be handled by the {@link PermissionManager}.
 * <br/>
 * <b>NOTE</b>: Using this will make the command visible to the user, even if they don't have the permission to execute it.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
@Repeatable(Permissions.class)
@Documented
public @interface RequiresPermission {

    /**
     * @return the permission node
     */
    String value();

}
