package de.maxhenkel.admiral.argumenttypes;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.maxhenkel.admiral.TestUtils;
import de.maxhenkel.admiral.annotations.Command;
import de.maxhenkel.admiral.annotations.RequiresPermission;
import de.maxhenkel.admiral.annotations.RequiresPermissionLevel;
import de.maxhenkel.admiral.permissions.PermissionManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class PermissionTest {

    @Test
    @DisplayName("Method permission annotation")
    public void methodPermissionAnnotation() throws CommandSyntaxException {
        try (MockedStatic<PermissionCommands> staticMock = mockStatic(PermissionCommands.class)) {
            TestPermissionManager permissionManager = mock(TestPermissionManager.class);

            ArgumentCaptor<String> permissionCaptor = ArgumentCaptor.forClass(String.class);

            when(permissionManager.hasPermission(any(), permissionCaptor.capture())).thenReturn(true);

            TestUtils.executeCommand("permission_annotation", PermissionCommands.class, permissionManager);

            staticMock.verify(PermissionCommands::permissionAnnotation, times(1));

            assertEquals(Arrays.asList("test", "test"), permissionCaptor.getAllValues());
        }
    }

    @Test
    @DisplayName("Class permission annotation")
    public void classPermissionAnnotation() throws CommandSyntaxException {
        try (MockedStatic<PermissionCommands> staticMock = mockStatic(PermissionCommands.class)) {

            TestPermissionManager permissionManager = mock(TestPermissionManager.class);

            ArgumentCaptor<String> permissionCaptor = ArgumentCaptor.forClass(String.class);

            when(permissionManager.hasPermission(any(), permissionCaptor.capture())).thenReturn(true);

            TestUtils.executeCommand("no_permission_annotation", PermissionCommands.class, permissionManager);

            staticMock.verify(PermissionCommands::noPermissionAnnotation, times(1));

            assertEquals(Arrays.asList("parent", "parent"), permissionCaptor.getAllValues());
        }
    }

    @Test
    @DisplayName("No permission manager")
    public void noPermissionManager() {
        try (MockedStatic<PermissionCommands> staticMock = mockStatic(PermissionCommands.class)) {
            TestPermissionManager permissionManager = mock(TestPermissionManager.class);
            when(permissionManager.hasPermission(any(), any())).thenReturn(false);

            assertThrowsExactly(CommandSyntaxException.class, () -> {
                TestUtils.executeCommand("permission_annotation", PermissionCommands.class, permissionManager);
            });

            staticMock.verify(PermissionCommands::permissionAnnotation, times(0));
        }
    }

    @Test
    @DisplayName("No permission")
    public void noPermission() throws CommandSyntaxException {
        try (MockedStatic<PermissionCommands> staticMock = mockStatic(PermissionCommands.class)) {
            TestUtils.executeCommand("permission_annotation", PermissionCommands.class);

            staticMock.verify(PermissionCommands::permissionAnnotation, times(1));
        }
    }

    @Test
    @DisplayName("Multiple permissions")
    public void multiplePermissions() {
        assertThrowsExactly(IllegalStateException.class, () -> TestUtils.executeCommand("multiple_permissions", MultiplePermissionCommands.class));
    }

    private static class TestPermissionManager implements PermissionManager<TestUtils.Source> {
        @Override
        public boolean hasPermission(TestUtils.Source source, String permission) {
            throw new IllegalStateException("Not implemented");
        }
    }

    @RequiresPermission("parent")
    private static class PermissionCommands {
        @RequiresPermission("test")
        @Command("permission_annotation")
        public static int permissionAnnotation() {
            return 1;
        }

        @Command("no_permission_annotation")
        public static int noPermissionAnnotation() {
            return 1;
        }
    }

    private static class MultiplePermissionCommands {
        @RequiresPermission("test")
        @RequiresPermissionLevel(1)
        @Command("multiple_permissions")
        public static int multiplePermissions() {
            return 1;
        }
    }

}
