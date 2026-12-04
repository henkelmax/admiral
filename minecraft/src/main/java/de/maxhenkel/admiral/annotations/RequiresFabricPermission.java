package de.maxhenkel.admiral.annotations;

import java.lang.annotation.*;

/**
 * The equivalent of <code>.requires(PermissionPredicates.require(Identifier.parse(value), PermissionLevel.byId(level)))</code>.
 * Requires <code>fabric-permission-api-v1</code>.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
@Documented
public @interface RequiresFabricPermission {

    /**
     * @return the permission identifier
     */
    String value();

    /**
     * @return the permission level that grants this permission if no permission mod defines it, or -1 to deny it by default
     */
    int level() default -1;

}
