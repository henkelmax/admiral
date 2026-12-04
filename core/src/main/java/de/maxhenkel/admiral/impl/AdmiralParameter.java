package de.maxhenkel.admiral.impl;

import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.maxhenkel.admiral.annotations.*;

import javax.annotation.Nullable;
import java.lang.reflect.Parameter;
import java.util.Optional;

public class AdmiralParameter<S, C, A, T> {

    private final AdmiralMethod<S, C> admiralMethod;
    private final Parameter parameter;
    private final String name;
    /**
     * The type of the parameter.
     * If the parameter is an optional, the type of the optional is used.
     */
    private final Class<T> type;
    private final AdmiralArgumentType<S, C, A, T> argumentType;
    private final boolean optional;

    public AdmiralParameter(AdmiralMethod<S, C> admiralMethod, Parameter parameter) {
        this.admiralMethod = admiralMethod;
        this.parameter = parameter;
        name = getArgumentName(parameter);
        if (isJavaOptional(parameter)) {
            type = (Class<T>) ReflectionUtil.classFromType(parameter.getParameterizedType());
        } else {
            type = (Class<T>) parameter.getType();
        }
        argumentType = AdmiralArgumentType.fromClass(this, type);
        optional = isOptional(parameter);
    }

    private static String getArgumentName(Parameter parameter) {
        Name nameAnnotation = parameter.getDeclaredAnnotation(Name.class);
        return nameAnnotation != null ? nameAnnotation.value() : parameter.getName();
    }

    private static boolean isOptional(Parameter parameter) {
        if (isJavaOptional(parameter)) {
            return true;
        }
        return parameter.getDeclaredAnnotation(OptionalArgument.class) != null;
    }

    private static boolean isJavaOptional(Parameter parameter) {
        return Optional.class.isAssignableFrom(parameter.getType());
    }

    public AdmiralArgumentType<S, C, A, T> getArgumentType() {
        return argumentType;
    }

    public AdmiralMethod<S, C> getAdmiralMethod() {
        return admiralMethod;
    }

    public AdmiralClass<S, C> getAdmiralClass() {
        return admiralMethod.getAdmiralClass();
    }

    public AdmiralImpl<S, C> getAdmiral() {
        return admiralMethod.getAdmiralClass().getAdmiral();
    }

    public String getName() {
        return name;
    }

    public boolean isOptional() {
        return optional;
    }

    public RequiredArgumentBuilder<S, A> toArgument() {
        return RequiredArgumentBuilder.<S, A>argument(name, argumentType.getArgumentType(getMin(), getMax())).suggests(argumentType.getSuggestionProvider());
    }

    public Object getValue(CommandContext<S> context) throws CommandSyntaxException {
        A value = null;
        try {
            value = (A) context.getArgument(name, Object.class);
        } catch (IllegalArgumentException e) {
            if (!optional) {
                throw e;
            }
        }
        Object convertedValue = argumentType.convert(context, value);
        if (isJavaOptional(parameter)) {
            return Optional.ofNullable(convertedValue);
        }
        return convertedValue;
    }

    @Nullable
    private String getMin() {
        MinMax minMax = parameter.getDeclaredAnnotation(MinMax.class);
        if (minMax != null) {
            return minMax.min();
        }
        Min min = parameter.getDeclaredAnnotation(Min.class);
        if (min != null) {
            return min.value();
        }
        return null;
    }

    @Nullable
    private String getMax() {
        MinMax minMax = parameter.getDeclaredAnnotation(MinMax.class);
        if (minMax != null) {
            return minMax.max();
        }
        Max max = parameter.getDeclaredAnnotation(Max.class);
        if (max != null) {
            return max.value();
        }
        return null;
    }
}
