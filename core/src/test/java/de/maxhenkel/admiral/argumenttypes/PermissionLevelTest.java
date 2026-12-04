package de.maxhenkel.admiral.argumenttypes;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.maxhenkel.admiral.TestUtils;
import de.maxhenkel.admiral.annotations.Command;
import de.maxhenkel.admiral.annotations.Name;
import de.maxhenkel.admiral.annotations.RequiresPermissionLevel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.mockito.Mockito.*;

public class PermissionLevelTest {

    @Test
    @DisplayName("Method permission annotation")
    public void methodPermissionAnnotation() throws CommandSyntaxException {
        try (MockedStatic<PermissionCommands> staticMock = mockStatic(PermissionCommands.class)) {
            assertThrowsExactly(CommandSyntaxException.class, () -> TestUtils.executeCommand("permission_annotation", PermissionCommands.class, 1));
            staticMock.verify(PermissionCommands::permissionAnnotation, never());

            TestUtils.executeCommand("permission_annotation", PermissionCommands.class, 2);
            staticMock.verify(PermissionCommands::permissionAnnotation, times(1));
        }
    }

    @Test
    @DisplayName("Class permission annotation")
    public void classPermissionAnnotation() throws CommandSyntaxException {
        try (MockedStatic<PermissionCommands> staticMock = mockStatic(PermissionCommands.class)) {
            assertThrowsExactly(CommandSyntaxException.class, () -> TestUtils.executeCommand("no_permission_annotation", PermissionCommands.class, 0));
            staticMock.verify(PermissionCommands::noPermissionAnnotation, never());

            TestUtils.executeCommand("no_permission_annotation", PermissionCommands.class, 1);
            staticMock.verify(PermissionCommands::noPermissionAnnotation, times(1));
        }
    }

    @Test
    @DisplayName("Argument permission")
    public void argumentPermission() throws CommandSyntaxException {
        try (MockedStatic<ArgumentPermissionCommands> staticMock = mockStatic(ArgumentPermissionCommands.class)) {
            assertThrowsExactly(CommandSyntaxException.class, () -> TestUtils.executeCommand("permission_annotation1 1", ArgumentPermissionCommands.class, 0));
            staticMock.verify(() -> ArgumentPermissionCommands.permissionAnnotation1(1), never());

            TestUtils.executeCommand("no_permission_annotation1", ArgumentPermissionCommands.class, 0);
            staticMock.verify(ArgumentPermissionCommands::noPermissionAnnotation1, times(1));

            assertThrowsExactly(CommandSyntaxException.class, () -> TestUtils.executeCommand("permission_annotation2", ArgumentPermissionCommands.class, 0));
            staticMock.verify(ArgumentPermissionCommands::permissionAnnotation2, never());

            TestUtils.executeCommand("no_permission_annotation2 1", ArgumentPermissionCommands.class, 0);
            staticMock.verify(() -> ArgumentPermissionCommands.noPermissionAnnotation2(1), times(1));
        }
    }

    @Test
    @DisplayName("Parameter permission overloading")
    public void permissionOverloading() throws CommandSyntaxException {
        try (MockedStatic<ArgumentPermissionOverloadingCommands> staticMock = mockStatic(ArgumentPermissionOverloadingCommands.class)) {
            TestUtils.executeCommand("command 123", ArgumentPermissionOverloadingCommands.class, 0);
            staticMock.verify(() -> ArgumentPermissionOverloadingCommands.cammand2(123), times(1));

            assertThrowsExactly(CommandSyntaxException.class, () -> TestUtils.executeCommand("command test", ArgumentPermissionOverloadingCommands.class, 0));
            staticMock.verify(() -> ArgumentPermissionOverloadingCommands.cammand1(any()), never());

            TestUtils.executeCommand("command test", ArgumentPermissionOverloadingCommands.class, 1);
            staticMock.verify(() -> ArgumentPermissionOverloadingCommands.cammand1("test"), times(1));
        }
    }

    @Test
    @DisplayName("Same path permission")
    public void samePathPermission() throws CommandSyntaxException {
        try (MockedStatic<SamePathCommands> staticMock = mockStatic(SamePathCommands.class)) {
            assertThrowsExactly(CommandSyntaxException.class, () -> TestUtils.executeCommand("command", SamePathCommands.class, 0));
            staticMock.verify(SamePathCommands::admin, never());

            TestUtils.executeCommand("command 1", SamePathCommands.class, 0);
            staticMock.verify(() -> SamePathCommands.info(1), times(1));

            TestUtils.executeCommand("command", SamePathCommands.class, 2);
            staticMock.verify(SamePathCommands::admin, times(1));
        }
    }

    @Test
    @DisplayName("Class literal permission")
    public void classLiteralPermission() throws CommandSyntaxException {
        try (MockedStatic<ClassLiteralCommands> staticMock = mockStatic(ClassLiteralCommands.class)) {
            assertThrowsExactly(CommandSyntaxException.class, () -> TestUtils.executeCommand("command", ClassLiteralCommands.class, 0));
            staticMock.verify(ClassLiteralCommands::command, never());

            TestUtils.executeCommand("command", ClassLiteralCommands.class, 1);
            staticMock.verify(ClassLiteralCommands::command, times(1));
        }
    }

    @Test
    @DisplayName("Shared path prefix permission")
    public void sharedPathPrefixPermission() throws CommandSyntaxException {
        try (MockedStatic<SharedPathPrefixCommands> staticMock = mockStatic(SharedPathPrefixCommands.class)) {
            TestUtils.executeCommand("command info", SharedPathPrefixCommands.class, 0);
            staticMock.verify(SharedPathPrefixCommands::info, times(1));

            assertThrowsExactly(CommandSyntaxException.class, () -> TestUtils.executeCommand("command admin", SharedPathPrefixCommands.class, 0));
            staticMock.verify(SharedPathPrefixCommands::admin, never());

            TestUtils.executeCommand("command admin", SharedPathPrefixCommands.class, 2);
            staticMock.verify(SharedPathPrefixCommands::admin, times(1));
        }
    }

    @Test
    @DisplayName("Shared argument permission")
    public void sharedArgumentPermission() throws CommandSyntaxException {
        try (MockedStatic<SharedArgumentCommands> staticMock = mockStatic(SharedArgumentCommands.class)) {
            TestUtils.executeCommand("command 1 2", SharedArgumentCommands.class, 0);
            staticMock.verify(() -> SharedArgumentCommands.unrestricted(1, 2), times(1));

            assertThrowsExactly(CommandSyntaxException.class, () -> TestUtils.executeCommand("command 1", SharedArgumentCommands.class, 0));
            staticMock.verify(() -> SharedArgumentCommands.restricted(anyInt()), never());

            TestUtils.executeCommand("command 1", SharedArgumentCommands.class, 2);
            staticMock.verify(() -> SharedArgumentCommands.restricted(1), times(1));
        }
    }

    @RequiresPermissionLevel(1)
    private static class PermissionCommands {
        @RequiresPermissionLevel(2)
        @Command("permission_annotation")
        public static int permissionAnnotation() {
            return 1;
        }

        @Command("no_permission_annotation")
        public static int noPermissionAnnotation() {
            return 1;
        }
    }

    private static class ArgumentPermissionCommands {
        @RequiresPermissionLevel(1)
        @Command("permission_annotation1")
        public static int permissionAnnotation1(int value) {
            return 1;
        }

        @Command("no_permission_annotation1")
        public static int noPermissionAnnotation1() {
            return 1;
        }

        @RequiresPermissionLevel(1)
        @Command("permission_annotation2")
        public static int permissionAnnotation2() {
            return 1;
        }

        @Command("no_permission_annotation2")
        public static int noPermissionAnnotation2(int value) {
            return 1;
        }
    }

    private static class SamePathCommands {
        @Command("command")
        @RequiresPermissionLevel(2)
        public static int admin() {
            return 1;
        }

        @Command("command")
        public static int info(int value) {
            return 1;
        }
    }

    @Command("command")
    @RequiresPermissionLevel(1)
    private static class ClassLiteralCommands {
        @Command
        public static int command() {
            return 1;
        }
    }

    private static class SharedPathPrefixCommands {
        @Command({"command", "admin"})
        @RequiresPermissionLevel(2)
        public static int admin() {
            return 1;
        }

        @Command({"command", "info"})
        public static int info() {
            return 1;
        }
    }

    private static class SharedArgumentCommands {
        @Command("command")
        @RequiresPermissionLevel(2)
        public static int restricted(@Name("value") int value) {
            return 1;
        }

        @Command("command")
        public static int unrestricted(@Name("value") int value, @Name("extra") int extra) {
            return 1;
        }
    }

    private static class ArgumentPermissionOverloadingCommands {
        @RequiresPermissionLevel(1)
        @Command("command")
        public static int cammand1(@Name("string") String value) {
            return 1;
        }

        @Command("command")
        public static int cammand2(@Name("int") int value) {
            return 1;
        }

    }

}
