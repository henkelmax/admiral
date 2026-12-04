package de.maxhenkel.admiral.annotations;

import java.lang.annotation.*;

/**
 * The equivalent of <code>.requires(Commands.hasPermission(new PermissionCheck.Require(Permission.Atom.create(Identifier.parse(value)))))</code>.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
@Repeatable(MinecraftPermissions.class)
@Documented
public @interface RequiresMinecraftPermission {

    /**
     * @return the permission identifier
     */
    String value();

}
