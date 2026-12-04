package de.maxhenkel.admiral.impl;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.maxhenkel.admiral.annotations.Command;
import de.maxhenkel.admiral.impl.permissions.Permission;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class AdmiralMethod<S, C> {

    private final AdmiralClass<S, C> admiralClass;
    private final Method method;
    private List<MethodParameter<S, C, ?, ?>> parameters;
    private List<Command> commands;
    @Nullable
    private Permission permission;

    public AdmiralMethod(AdmiralClass<S, C> admiralClass, Method method) {
        this.admiralClass = admiralClass;
        this.method = method;
        this.parameters = collectParameters();
        this.commands = Arrays.asList(method.getDeclaredAnnotationsByType(Command.class));
        Permission methodPermission = getAdmiral().getPermissionHandler().getPermission(method);
        this.permission = methodPermission != null ? methodPermission : admiralClass.getPermission();
    }

    public List<WrappedArgumentBuilder<S>> register() {
        List<WrappedArgumentBuilder<S>> nodes = new ArrayList<>();

        for (List<String> path : getPaths()) {
            nodes.add(handleCommand(path));
        }
        return nodes;
    }

    private WrappedArgumentBuilder<S> handleCommand(List<String> path) {
        List<String> nodePath = getNodePath(path);
        List<AdmiralParameter<S, C, ?, ?>> arguments = getArguments();
        ArgumentBuilder<S, ?> last = null;
        AdmiralParameter<S, C, ?, ?> lastParameter = null;
        for (int i = arguments.size() - 1; i >= 0; i--) {
            AdmiralParameter<S, C, ?, ?> admiralParameter = arguments.get(i);
            RequiredArgumentBuilder<S, ?> argument = admiralParameter.toArgument();
            if (last != null) {
                argument.then(last);
            }
            requirePermission(nodePath.subList(0, path.size() + i + 1), argument);
            if (lastParameter == null || lastParameter.isOptional()) {
                execute(argument);
            }
            last = argument;
            lastParameter = admiralParameter;
        }

        boolean firstPass = true;
        for (int i = path.size() - 1; i >= 0; i--) {
            LiteralArgumentBuilder<S> literal = LiteralArgumentBuilder.literal(path.get(i));
            if (last != null) {
                literal.then(last);
            }
            requirePermission(nodePath.subList(0, i + 1), literal);
            if ((lastParameter == null || lastParameter.isOptional()) && firstPass) {
                execute(literal);
            }
            last = literal;
            firstPass = false;
        }

        return new WrappedArgumentBuilder<>(last, (lastParameter == null || lastParameter.isOptional()) && firstPass);
    }

    public static class WrappedArgumentBuilder<S> {
        @Nullable
        public final ArgumentBuilder<S, ?> builder;
        public final boolean needsExecution;

        public WrappedArgumentBuilder(ArgumentBuilder<S, ?> builder, boolean needsExecution) {
            this.builder = builder;
            this.needsExecution = needsExecution;
        }
    }

    protected void execute(ArgumentBuilder<S, ?> builder) {
        builder.executes(this::onExecute);
    }

    /**
     * Brigadier merges nodes with the same name and parent and only keeps the requirement of the first one.
     * The node therefore has to let through everyone that can execute any of the methods sharing it.
     *
     * @param nodePath the names of this node and its parents, starting below the class literals
     */
    private void requirePermission(List<String> nodePath, ArgumentBuilder<S, ?> node) {
        List<Permission> permissions = new ArrayList<>();
        for (AdmiralMethod<S, C> method : admiralClass.getMethodsSharingNode(nodePath)) {
            if (method.permission == null) {
                return;
            }
            permissions.add(method.permission);
        }
        node.requires(getAdmiral().getPermissionHandler().createRequirement(permissions));
    }

    private int onExecute(CommandContext<S> context) throws CommandSyntaxException {
        if (permission != null && !getAdmiral().getPermissionHandler().hasSourcePermission(context.getSource(), permission)) {
            StringReader input = new StringReader(context.getInput());
            input.setCursor(input.getTotalLength());
            throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().createWithContext(input);
        }
        try {
            Object[] args = new Object[parameters.size()];
            for (int i = 0; i < parameters.size(); i++) {
                MethodParameter<S, C, ?, ?> methodParameter = parameters.get(i);
                Parameter parameter = methodParameter.getParameter();
                AdmiralParameter<S, C, ?, ?> admiralParameter = methodParameter.getAdmiralParameter();
                if (admiralParameter == null) {
                    if (parameter.getType().isAssignableFrom(CommandContext.class)) {
                        args[i] = context;
                        continue;
                    }
                    throw new IllegalArgumentException(String.format("Invalid parameter type: %s", parameter.getType().getSimpleName()));
                }
                args[i] = admiralParameter.getValue(context);
            }
            Object result = method.invoke(admiralClass.getInstance(), args);
            if (result instanceof Integer) {
                return (int) result;
            }
            // TODO Command result object
            return 1;
        } catch (Exception e) {
            RuntimeException nonCommandSyntaxException = ExceptionUtils.getAsCommandSyntaxException(e);
            Log.LOGGER.log(Level.SEVERE, "Error while executing command", nonCommandSyntaxException);
            throw nonCommandSyntaxException;
        }
    }

    private List<MethodParameter<S, C, ?, ?>> collectParameters() {
        List<Parameter> list = Arrays.asList(method.getParameters());
        List<MethodParameter<S, C, ?, ?>> parameters = new ArrayList<>(list.size());
        boolean wasOptional = false;
        for (Parameter parameter : list) {
            if (parameter.getType().isAssignableFrom(CommandContext.class)) {
                parameters.add(new MethodParameter<>(parameter));
                continue;
            }
            AdmiralParameter<S, C, ?, ?> admiralParameter = new AdmiralParameter<>(this, parameter);
            parameters.add(new MethodParameter<>(parameter, admiralParameter));
            if (!admiralParameter.isOptional() && wasOptional) {
                throw new IllegalStateException("Optional parameters must be at the end of the parameter list");
            }
            wasOptional = admiralParameter.isOptional();
        }

        return parameters;
    }

    public List<List<String>> getPaths() {
        return commands.stream().map(command -> new ArrayList<>(Arrays.asList(command.value()))).collect(Collectors.toList());
    }

    /**
     * @return the names of all nodes of each command, which are the literals of the path followed by the arguments
     */
    public List<List<String>> getNodePaths() {
        return getPaths().stream().map(this::getNodePath).collect(Collectors.toList());
    }

    private List<String> getNodePath(List<String> path) {
        List<String> nodePath = new ArrayList<>(path);
        for (AdmiralParameter<S, C, ?, ?> argument : getArguments()) {
            nodePath.add(argument.getName());
        }
        return nodePath;
    }

    private List<AdmiralParameter<S, C, ?, ?>> getArguments() {
        List<AdmiralParameter<S, C, ?, ?>> arguments = new ArrayList<>();
        for (MethodParameter<S, C, ?, ?> parameter : parameters) {
            if (parameter.getAdmiralParameter() != null) {
                arguments.add(parameter.getAdmiralParameter());
            }
        }
        return arguments;
    }

    public AdmiralClass<S, C> getAdmiralClass() {
        return admiralClass;
    }

    public AdmiralImpl<S, C> getAdmiral() {
        return admiralClass.getAdmiral();
    }
}
