package de.maxhenkel.admiral.impl;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.maxhenkel.admiral.annotations.Command;
import de.maxhenkel.admiral.impl.permissions.Permission;

import javax.annotation.Nullable;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.*;
import java.util.stream.Collectors;

public class AdmiralClass<S, C> {

    private boolean registered;
    private AdmiralImpl<S, C> admiral;
    private final Class<?> clazz;
    private Object instance;
    private List<Command> commands;
    @Nullable
    private Permission permission;
    private List<AdmiralMethod<S, C>> methods;

    public AdmiralClass(AdmiralImpl<S, C> admiral, Class<?> clazz) {
        this.admiral = admiral;
        this.clazz = clazz;
        this.methods = new ArrayList<>();
    }

    public void register() {
        if (registered) {
            throw new IllegalStateException("Already registered");
        }
        try {
            Constructor<?> constructor = clazz.getDeclaredConstructor();
            constructor.setAccessible(true);
            instance = constructor.newInstance();
        } catch (Exception e) {
            throw new IllegalStateException(String.format("Class %s does not have a no-arguments constructor", clazz.getSimpleName()), e);
        }
        commands = Arrays.asList(clazz.getDeclaredAnnotationsByType(Command.class));
        permission = admiral.getPermissionHandler().getPermission(clazz);

        HashSet<Method> allMethods = new HashSet<>(Arrays.asList(clazz.getDeclaredMethods()));
        allMethods.addAll(Arrays.asList(clazz.getMethods()));

        for (Method method : allMethods) {
            method.setAccessible(true);
            if (method.getDeclaredAnnotationsByType(Command.class).length == 0) {
                continue;
            }
            methods.add(new AdmiralMethod<>(this, method));
        }

        for (AdmiralMethod<S, C> admiralMethod : methods) {
            List<AdmiralMethod.WrappedArgumentBuilder<S>> nodes = admiralMethod.register();

            List<List<String>> classPaths = getPaths();

            if (classPaths.isEmpty()) {
                classPaths.add(new ArrayList<>());
            }

            for (List<String> path : classPaths) {
                if (path.isEmpty()) {
                    for (AdmiralMethod.WrappedArgumentBuilder<S> node : nodes) {
                        if (node.builder instanceof LiteralArgumentBuilder) {
                            admiral.getDispatcher().register((LiteralArgumentBuilder) node.builder);
                        }
                    }
                    continue;
                }

                LiteralArgumentBuilder<S> last = null;
                for (int i = path.size() - 1; i >= 0; i--) {
                    LiteralArgumentBuilder<S> literal = LiteralArgumentBuilder.literal(path.get(i));
                    if (last != null) {
                        literal.then(last);
                    } else {
                        for (AdmiralMethod.WrappedArgumentBuilder<S> node : nodes) {
                            if (node.builder == null) {
                                admiralMethod.execute(literal);
                                continue;
                            } else if (node.needsExecution) {
                                admiralMethod.execute(literal);
                            }
                            literal.then(node.builder);
                        }
                    }

                    last = literal;
                }
                admiral.getDispatcher().register(last);
            }
        }

        if (commands.isEmpty() && methods.isEmpty()) {
            throw new IllegalStateException(String.format("Class %s does not contain any commands", clazz.getSimpleName()));
        }

        registered = true;
    }

    public AdmiralImpl<S, C> getAdmiral() {
        return admiral;
    }

    public List<AdmiralMethod<S, C>> getMethodsSharingNode(List<String> nodePath) {
        return methods.stream().filter(method -> method.getNodePaths().stream().anyMatch(methodNodePath -> startsWith(methodNodePath, nodePath))).collect(Collectors.toList());
    }

    private static boolean startsWith(List<String> path, List<String> prefix) {
        return path.size() >= prefix.size() && path.subList(0, prefix.size()).equals(prefix);
    }

    @Nullable
    public Permission getPermission() {
        return permission;
    }

    @Nullable
    public Object getInstance() {
        return instance;
    }

    public List<List<String>> getPaths() {
        return commands.stream().map(command -> Arrays.asList(command.value())).collect(Collectors.toList());
    }

}
