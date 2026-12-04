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
import java.util.Collections;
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
        this.parameters = new ArrayList<>();
        this.commands = Arrays.asList(method.getDeclaredAnnotationsByType(Command.class));
        Permission methodPermission = getAdmiral().getPermissionHandler().getPermission(method);
        this.permission = methodPermission != null ? methodPermission : admiralClass.getPermission();
    }

    public List<WrappedArgumentBuilder<S>> register() {
        parameters = collectParameters();

        List<WrappedArgumentBuilder<S>> nodes = new ArrayList<>();

        for (List<String> path : getPaths()) {
            nodes.add(handleCommand(path));
        }
        return nodes;
    }

    private WrappedArgumentBuilder<S> handleCommand(List<String> path) {
        ArgumentBuilder<S, ?> last = null;
        AdmiralParameter<S, C, ?, ?> lastParameter = null;
        for (int i = parameters.size() - 1; i >= 0; i--) {
            MethodParameter<S, C, ?, ?> methodParameter = parameters.get(i);
            if (methodParameter.getAdmiralParameter() == null) {
                continue;
            }
            AdmiralParameter<S, C, ?, ?> admiralParameter = methodParameter.getAdmiralParameter();
            RequiredArgumentBuilder<S, ?> argument = admiralParameter.toArgument();
            if (last != null) {
                argument.then(last);
            }
            requireArgumentPermission(argument);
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
            requireLiteralPermission(path, literal);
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

    private void requireArgumentPermission(ArgumentBuilder<S, ?> argument) {
        if (permission == null) {
            return;
        }
        argument.requires(getAdmiral().getPermissionHandler().createRequirement(Collections.singletonList(permission)));
    }

    /**
     * Brigadier merges the literals of all methods with the same path and only keeps the requirement of the first one.
     * The literal therefore has to let through everyone that can execute any of these methods.
     */
    private void requireLiteralPermission(List<String> path, LiteralArgumentBuilder<S> literal) {
        List<Permission> permissions = new ArrayList<>();
        for (AdmiralMethod<S, C> method : admiralClass.getMethodsWithPath(path)) {
            if (method.permission == null) {
                return;
            }
            permissions.add(method.permission);
        }
        literal.requires(getAdmiral().getPermissionHandler().createRequirement(permissions));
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

    public AdmiralClass<S, C> getAdmiralClass() {
        return admiralClass;
    }

    public AdmiralImpl<S, C> getAdmiral() {
        return admiralClass.getAdmiral();
    }
}
