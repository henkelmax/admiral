⚠️ **Warning**
This project is still in early development and might contain bugs.
Please report any issues you find.

# Admiral

An open-source annotation based command handling library for [Brigadier](https://github.com/Mojang/brigadier).

This project contains four different modules:

- `admiral-core` The core module containing the annotation processor and all built-in argument types
  from [Brigadier](https://github.com/Mojang/brigadier).
- `admiral-minecraft` A module containing all Minecraft-specific argument types, compiled with official Minecraft
  mappings.
- `admiral-fabric` A module containing everything from the `core` and `minecraft` modules, compiled with Fabric
  intermediary mappings.
- `admiral-neoforge` A module containing everything from the `core` and `minecraft` modules, compiled with official
  mappings for NeoForge.
- `admiral-forge` A module containing everything from the `core` and `minecraft` modules, compiled with SRG mappings.

## Links

- [Modrinth](https://modrinth.com/mod/admiral)
- [Issues](https://github.com/henkelmax/admiral/issues)
- [License](LICENSE)

## Minecraft Versions

- `26.4` (Branch [master](https://github.com/henkelmax/admiral/tree/master))
- `26.3` (Branch [26.3](https://github.com/henkelmax/admiral/tree/26.3))
- `26.2` (Branch [26.2](https://github.com/henkelmax/admiral/tree/26.2))
- `26.1`, `26.1.1`, `26.1.2` (Branch [26.1](https://github.com/henkelmax/admiral/tree/26.1))
- `1.21.11` (Branch [1.21.11](https://github.com/henkelmax/admiral/tree/1.21.11))
- `1.21.2`, `1.21.3`, `1.21.4`, `1.21.5`, `1.21.6`, `1.21.7`, `1.21.8`, `1.21.9`, `1.21.10` (
  Branch [1.21.10](https://github.com/henkelmax/admiral/tree/1.21.10))
- `1.20.5`, `1.20.6`, `1.21`, `1.21.1` (Branch [1.21.1](https://github.com/henkelmax/admiral/tree/1.21.1))
- `1.20.3`, `1.20.4` (Branch [1.20.4](https://github.com/henkelmax/admiral/tree/1.20.4), not actively developed anymore)
- `1.20.2` (Branch [1.20.2](https://github.com/henkelmax/admiral/tree/1.20.2), not actively developed anymore)
- `1.19.4`, `1.20` and `1.20.1` (Branch [1.20.1](https://github.com/henkelmax/admiral/tree/1.20.1), not actively
  developed anymore)
- `1.19`, `1.19.1` and `1.19.2` (Branch [1.19.2](https://github.com/henkelmax/admiral/tree/1.19.2), not actively
  developed anymore)

## Usage

Registering your command class:

``` java
CommandDispatcher<CommandSourceStack> dispatcher = ...;
CommandBuildContext commandBuildContext  = ...;

MinecraftAdmiral.builder(dispatcher, commandBuildContext).addCommandClasses(MyCommands.class).build();
```

Defining your command class:

``` java
@Command("example")
public class MyCommands {
    /*
     * Is executed when the command "/example string <name>" is executed.
     * The name argument is required and has to be a string.
     * The context parameter is optional.
     */
    @Command("string")
    public int string(CommandContext<CommandSourceStack> context, String name) throws CommandSyntaxException {
        System.out.println(name);
        return 1;
    }

    /*
     * Is executed when the command "/example player <player>" is executed.
     * If the method doesn't return an int or Integer, the command will return 1 by default if executed successfully.
     * The @Name annotation is optional and can be used to specify the name of the argument. Defaults to "arg0", "arg1", ...
     */
    @Command("player")
    public void player(@Name("player") ServerPlayer player) {
        System.out.println(player.getName().getString());
    }

    /*
     * Is executed when the command "/example <number> <longNumber>" is executed.
     * The number argument is required and has to be an integer between 10 and 20.
     * The longNumber argument is required and has to be a long between 0 and Long.MAX_VALUE.
     * The optionalDouble argument is optional and has to be a double.
     * The bool argument is optional and has to be a boolean.
     * After using an optional argument, all following arguments have to be optional as well.
     */
    @Command()
    public void example(@MinMax(min = "10", max = "20") int number, @Min("0") long longNumber, Optional<Double> optionalDouble, @OptionalArgument Boolean bool) {
        System.out.println(number);
        System.out.println(longNumber);
        System.out.println(optionalDouble.orElse(0D));
        if (bool != null) {
            System.out.println(bool);
        }
    }

    /*
     * Is executed when the command "/example admin <nbt>" is executed.
     * This command can only be executed by players with permission level 4 (OPs).
     */
    @Command("admin")
    @RequiresPermissionLevel(4)
    public void admin(CompoundTag nbt) {
        System.out.println(nbt.toString());
    }

    /*
     * Is executed when the command "/example permission test" is executed.
     * This command can only be executed by players with the permission node "admiral.test.perm1".
     * You need to set a permission manager in the Admiral builder for this to work.
     * Note that @RequiresPermission will show the command to users without the permission, they just won't be able to execute it.
     */
    @Command({"permission", "test"})
    @RequiresPermission("admiral.test.perm1")
    public void permission() {
        System.out.println("This command can only be executed by players with the permission 'admiral.test.perm1'");
    }

    /*
     * Is executed when the command "/example minecraftpermission" is executed.
     * Uses Minecrafts permissions, meaning it won't get shown to players that don't have the "admiral:test" permission.
     * Note that this permission needs to be granted by a permission mod.
     */
    @Command("minecraftpermission")
    @RequiresMinecraftPermission("admiral:test")
    public void minecraftPermission() {
        System.out.println("This command can only be executed by players with the Minecraft permission 'admiral:test'");
    }

    /*
     * Is executed when the command "/example minecraftpermission level" is executed.
     * The "level" parameter acts as an override, so setting this to 0 would mean the whole annotation is redundant.
     */
    @Command({"minecraftpermission", "level"})
    @RequiresMinecraftPermission(value = "admiral:test", level = 2)
    public void minecraftPermissionLevel() {
        System.out.println("This command can only be executed by players with the Minecraft permission 'admiral:test' or permission level 2");
    }

    /*
     * Is executed when the command "/example fabricpermission" is executed.
     * Uses fabric-permission-api-v1 with a default fallback.
     * Unlike @RequiresMinecraftPermission this is an actual fallback and not an override.
     * Note that this can only be used if fabric-permission-api-v1 is actually present!
     */
    @Command("fabricpermission")
    @RequiresFabricPermission(value = "admiral:test", level = 0)
    public void fabricPermission() {
        System.out.println("This command can be executed by everyone, unless a permission mod denies 'admiral:test'");
    }
}
```

Permission annotations can't be stacked and a permission annotation on a method takes precedence over class level ones.

## Setup

It is generally recommended to use [Shadow](https://github.com/johnrengelman/shadow) to shade Admiral into your mod.
This avoids conflicts with other mods using different versions of Admiral.

Alternatively use the following setup to include Admiral in your mod.

### Fabric

``` gradle
repositories {
    // See https://docs.modrinth.com/maven
    maven {
        url = 'https://api.modrinth.com/maven'
        content {
            includeGroup "maven.modrinth"
        }
    }
}

dependencies {
    include(modImplementation("maven.modrinth:admiral:${admiral_version}+${minecraft_version}+fabric"))
}
```

### NeoForge/Forge

Alternatively you can use [JarJar](https://docs.minecraftforge.net/en/fg-6.x/dependencies/jarinjar/) to include the
Admiral jar in your mod:

``` gradle
jarJar.enable()

repositories {
    // See https://docs.modrinth.com/maven
    maven {
        url = 'https://api.modrinth.com/maven'
        content {
            includeGroup 'maven.modrinth'
        }
    }
}

dependencies {
    // For NeoForge
    jarJar(group: 'maven.modrinth', name: 'admiral', version: "${admiral_version}+${minecraft_version}+neoforge")
    // For Forge
    jarJar(group: 'maven.modrinth', name: 'admiral', version: "${admiral_version}+${minecraft_version}+forge")
}
```

## Supported Argument Types

### Core

| Class                     | Argument Type (Core)               | Argument Type (Minecraft)      | Comment                    |
|---------------------------|------------------------------------|--------------------------------|----------------------------|
| `String`                  | `StringArgumentType::string`       | `StringArgument::string`       |                            |
| `GreedyString`            | `StringArgumentType::greedyString` | `StringArgument::greedyString` |                            |
| `Word`                    | `StringArgumentType::word`         | `StringArgument::word`         |                            |
| `Long` <br/> `long`       | `LongArgumentType::longArg`        | `LongArgument::longArg`        | Can have `@Min` and `@Max` |
| `Integer` <br/> `int`     | `IntegerArgumentType::integer`     | `IntegerArgument::integer`     | Can have `@Min` and `@Max` |
| `Double` <br/> `double`   | `DoubleArgumentType::doubleArg`    | `DoubleArgument::doubleArg`    | Can have `@Min` and `@Max` |
| `Float` <br/> `float`     | `FloatArgumentType::floatArg`      | `FloatArgument::floatArg`      | Can have `@Min` and `@Max` |
| `Boolean` <br/> `boolean` | `BoolArgumentType::bool`           | `BooleanArgument::bool`        |                            |

### Minecraft

| Class                            | Argument Type                                | Comment                                |
|----------------------------------|----------------------------------------------|----------------------------------------|
| `Entity`                         | `EntityArgument::entity`                     |                                        |
| `ServerPlayer`                   | `EntityArgument::player`                     |                                        |
| `Entities`                       | `EntityArgument::entities`                   | Fails if no entity was found           |
| `Players`                        | `EntityArgument::players`                    | Fails if no player was found           |
| `OptionalEntities`               | `EntityArgument::entities`                   |                                        |
| `OptionalPlayers`                | `EntityArgument::players`                    |                                        |
| `WaypointTransmitter`            | `EntityArgument::entity`                     |                                        |
| `DisplaySlot`                    | `ScoreboardSlotArgument::displaySlot`        |                                        |
| `Style`                          | `StyleArgument::style`                       |                                        |
| `ScoreHolder`                    | `ScoreHolderArgument::scoreHolder`           |                                        |
| `ScoreHolders`                   | `ScoreHolderArgument::scoreHolders`          |                                        |
| `Slot`                           | `SlotArgument::slot`                         |                                        |
| `SlotRange`                      | `SlotsArgument::slots`                       |                                        |
| `Team`                           | `TeamArgument::team`                         |                                        |
| `Time`                           | `TimeArgument::time`                         | Can have `@Min` and `@Max`             |
| `MinMaxBounds.Ints`              | `RangeArgument::intRange`                    |                                        |
| `MinMaxBounds.Doubles`           | `RangeArgument::floatRange`                  |                                        |
| `BlockPos`                       | `BlockPosArgument::blockPos`                 |                                        |
| `LoadedBlockPos`                 | `BlockPosArgument::blockPos`                 |                                        |
| `SpawnableBlockPos`              | `BlockPosArgument::blockPos`                 |                                        |
| `ColumnPos`                      | `ColumnPosArgument::columnPos`               |                                        |
| `Rotation`                       | `RotationArgument::rotation`                 |                                        |
| `Swizzle`                        | `SwizzleArgument::swizzle`                   |                                        |
| `Vec2`                           | `Vec2Argument::vec2`                         |                                        |
| `UncenteredVec2`                 | `Vec2Argument::vec2`                         | Does not center the X and Z coordinate |
| `Vec3`                           | `Vec3Argument::vec3`                         |                                        |
| `UncenteredVec3`                 | `Vec3Argument::vec3`                         | Does not center the X and Z coordinate |
| `AngleArgument.SingleAngle`      | `AngleArgument::angle`                       |                                        |
| `TeamColor`                      | `TeamColorArgument::teamColor`               |                                        |
| `Component`                      | `ComponentArgument::textComponent`           |                                        |
| `HexColor`                       | `HexColorArgument::hexColor`                 |                                        |
| `CompoundTag`                    | `CompoundTagArgument::compoundTag`           |                                        |
| `EntityAnchorArgument.Anchor`    | `EntityAnchorArgument::anchor`               |                                        |
| `GameType`                       | `GameModeArgument::gameMode`                 |                                        |
| `GameProfileArgument.Result`     | `GameProfileArgument::gameProfile`           |                                        |
| `Heightmap.Types`                | `HeightmapTypeArgument::heightmap`           |                                        |
| `MessageArgument.Message`        | `MessageArgument::message`                   |                                        |
| `NbtPathArgument.NbtPath`        | `NbtPathArgument::nbtPath`                   |                                        |
| `Tag`                            | `NbtTagArgument::nbtTag`                     |                                        |
| `ObjectiveCriteria`              | `ObjectiveCriteriaArgument::criteria`        |                                        |
| `OperationArgument.Operation`    | `OperationArgument::operation`               |                                        |
| `Identifier`                     | `IdentifierArgument::id`                     |                                        |
| `Mirror`                         | `TemplateMirrorArgument::templateMirror`     |                                        |
| `Rotation`                       | `TemplateRotationArgument::templateRotation` |                                        |
| `UUID`                           | `UuidArgument::uuid`                         |                                        |
| `FunctionArgument.Result`        | `FunctionArgument::functions`                |                                        |
| `BlockPredicateArgument.Result`  | `BlockPredicateArgument::blockPredicate`     |                                        |
| `BlockInput`                     | `BlockStateArgument::block`                  |                                        |
| `ParticleOptions`                | `ParticleArgument::particle`                 |                                        |
| `ItemInput`                      | `ItemArgument::item`                         |                                        |
| `ItemPredicateArgument.Result`   | `ItemPredicateArgument::itemPredicate`       |                                        |
| `ServerLevel`                    | `DimensionArgument::dimension`               |                                        |
| `Objective`                      | `ObjectiveArgument::objective`               |                                        |
| `AttributeReference`             | `ResourceArgument::resource`                 |                                        |
| `EntityReference`                | `ResourceArgument::resource`                 |                                        |
| `SummonableEntityReference`      | `ResourceArgument::resource`                 |                                        |
| `MobEffectReference`             | `ResourceArgument::resource`                 |                                        |
| `EnchantmentReference`           | `ResourceArgument::resource`                 |                                        |
| `AdvancementHolder`              | `ResourceArgument::resource`                 |                                        |
| `RecipeHolder`                   | `ResourceArgument::resource`                 |                                        |
| `Feature`                        | `FeatureArgument::feature`                   |                                        |
| `StructureReference`             | `ResourceArgument::resource`                 |                                        |
| `StructureTemplatePoolReference` | `ResourceArgument::resource`                 |                                        |
| `BiomeResourceOrTag`             | `ResourceOrTagArgument::resourceOrTag`       |                                        |
| `PoiTypeResourceOrTag`           | `ResourceOrTagArgument::resourceOrTag`       |                                        |
| `StructureResourceOrTag`         | `ResourceOrTagArgument::resourceOrTag`       |                                        |
| `LootTable`                      | `LootTableArgument::lootTable`               |                                        |
| `LootItemFunction`               | `LootModifierArgument::lootModifier`         |                                        |
| `LootItemCondition`              | `LootPredicateArgument::lootPredicate`       |                                        |
| `Dialog`                         | `DialogArgument::dialog`                     |                                        |
| `GameTestInstances`              | `ResourceSelectorArgument::resourceSelector` |                                        |
