package de.maxhenkel.admiral.impl;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import de.maxhenkel.admiral.arguments.*;
import de.maxhenkel.admiral.argumenttype.ArgumentTypeSupplier;
import de.maxhenkel.admiral.argumenttype.RangedArgumentTypeSupplier;
import de.maxhenkel.admiral.argumenttype.RawArgumentTypeConverter;
import de.maxhenkel.admiral.impl.arguments.ReferenceBase;
import de.maxhenkel.admiral.impl.arguments.ResourceOrTagBase;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.*;
import net.minecraft.commands.arguments.blocks.BlockInput;
import net.minecraft.commands.arguments.blocks.BlockPredicateArgument;
import net.minecraft.commands.arguments.blocks.BlockStateArgument;
import net.minecraft.commands.arguments.coordinates.*;
import net.minecraft.commands.arguments.item.FunctionArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.commands.arguments.item.ItemPredicateArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.commands.FunctionCommand;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.SlotRange;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.TeamColor;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import net.minecraft.world.waypoints.WaypointTransmitter;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

public class MinecraftArgumentTypes {

    private static boolean registered;

    public static void register() {
        if (registered) {
            return;
        }
        ArgumentTypeRegistryImpl.addRegistrations(MinecraftArgumentTypes::registerInternal);
        registered = true;
    }

    private static void registerInternal(ArgumentTypeRegistryImpl argumentRegistry) {
        // Replace primitive types with Minecrafts types, as Minecraft now wraps them
        argumentRegistry.register(String.class, StringArgument::string);
        argumentRegistry.register(GreedyString.class, StringArgument::greedyString, (context, value) -> new GreedyString(value));
        argumentRegistry.register(Word.class, StringArgument::word, (context, value) -> new Word(value));
        argumentRegistry.register((RangedArgumentTypeSupplier<CommandSourceStack, CommandBuildContext, Long>) (min, max) -> new LongArgument(bounds(min, max)).toBrigadier(), Long.class, long.class);
        argumentRegistry.register((RangedArgumentTypeSupplier<CommandSourceStack, CommandBuildContext, Integer>) (min, max) -> new IntegerArgument(bounds(min, max)).toBrigadier(), Integer.class, int.class);
        argumentRegistry.register((RangedArgumentTypeSupplier<CommandSourceStack, CommandBuildContext, Double>) (min, max) -> new DoubleArgument(bounds(min, max)).toBrigadier(), Double.class, double.class);
        argumentRegistry.register((RangedArgumentTypeSupplier<CommandSourceStack, CommandBuildContext, Float>) (min, max) -> new FloatArgument(bounds(min, max)).toBrigadier(), Float.class, float.class);
        argumentRegistry.register(BooleanArgument::bool, Boolean.class, boolean.class);

        // net.minecraft.commands.arguments.blocks
        argumentRegistry.register(BlockPredicateArgument.Result.class, BlockPredicateArgument::blockPredicate);
        argumentRegistry.register(BlockInput.class, BlockStateArgument::block);

        // net.minecraft.commands.arguments.coordinates
        argumentRegistry.<CommandSourceStack, CommandBuildContext, Coordinates, BlockPos>register(BlockPos.class, BlockPosArgument::blockPos, (context, value) -> value.getBlockPos(context.getSource()));
        argumentRegistry.<CommandSourceStack, CommandBuildContext, Coordinates, LoadedBlockPos>register(LoadedBlockPos.class, BlockPosArgument::blockPos, (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : new LoadedBlockPos(BlockPosArgument.getLoadedBlockPos(context, name)));
        argumentRegistry.<CommandSourceStack, CommandBuildContext, Coordinates, SpawnableBlockPos>register(SpawnableBlockPos.class, BlockPosArgument::blockPos, (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : new SpawnableBlockPos(BlockPosArgument.getSpawnablePos(context, name)));
        argumentRegistry.<CommandSourceStack, CommandBuildContext, Coordinates, ColumnPos>register(ColumnPos.class, ColumnPosArgument::columnPos, (context, value) -> {
            BlockPos blockPos = value.getBlockPos(context.getSource());
            return new ColumnPos(blockPos.getX(), blockPos.getZ());
        });
        argumentRegistry.<CommandSourceStack, CommandBuildContext, Coordinates, de.maxhenkel.admiral.arguments.Rotation>register(de.maxhenkel.admiral.arguments.Rotation.class, RotationArgument::rotation, (context, value) -> new de.maxhenkel.admiral.arguments.Rotation(value.getRotation(context.getSource())));
        argumentRegistry.<CommandSourceStack, CommandBuildContext, EnumSet<Direction.Axis>, Swizzle>register(Swizzle.class, SwizzleArgument::swizzle, (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : new Swizzle(SwizzleArgument.getSwizzle(context, name)));
        argumentRegistry.<CommandSourceStack, CommandBuildContext, Coordinates, Vec2>register(Vec2.class, Vec2Argument::vec2, (context, value) -> {
            Vec3 position = value.getPosition(context.getSource());
            return new Vec2((float) position.x, (float) position.z);
        });
        argumentRegistry.<CommandSourceStack, CommandBuildContext, Coordinates, UncenteredVec2>register(UncenteredVec2.class, () -> Vec2Argument.vec2(false), (context, value) -> {
            Vec3 position = value.getPosition(context.getSource());
            return new UncenteredVec2(new Vec2((float) position.x, (float) position.z));
        });
        argumentRegistry.<CommandSourceStack, CommandBuildContext, Coordinates, Vec3>register(Vec3.class, Vec3Argument::vec3, (context, value) -> value.getPosition(context.getSource()));
        argumentRegistry.<CommandSourceStack, CommandBuildContext, Coordinates, UncenteredVec3>register(UncenteredVec3.class, () -> Vec3Argument.vec3(false), (context, value) -> new UncenteredVec3(value.getPosition(context.getSource())));

        // net.minecraft.commands.arguments.item
        argumentRegistry.register(FunctionArgument.Result.class, new ArgumentTypeSupplier<CommandSourceStack, CommandBuildContext, FunctionArgument.Result>() {
            @Override
            public ArgumentType<FunctionArgument.Result> get() {
                return FunctionArgument.functions();
            }

            @Override
            public SuggestionProvider<CommandSourceStack> getSuggestionProvider() {
                return FunctionCommand.SUGGEST_FUNCTION;
            }
        });
        argumentRegistry.register(ItemInput.class, ItemArgument::item);
        argumentRegistry.register(ItemPredicateArgument.Result.class, ItemPredicateArgument::itemPredicate);

        // net.minecraft.commands.arguments
        argumentRegistry.register(AngleArgument.SingleAngle.class, AngleArgument::angle);
        argumentRegistry.register(TeamColor.class, TeamColorArgument::teamColor);
        argumentRegistry.register(Component.class, ComponentArgument::textComponent);
        argumentRegistry.register(CompoundTag.class, CompoundTagArgument::compoundTag);
        argumentRegistry.<CommandSourceStack, CommandBuildContext, ResourceKey<Level>, ServerLevel>register(
                ServerLevel.class,
                DimensionArgument::dimension,
                (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : DimensionArgument.getDimension(context, name)
        );
        argumentRegistry.register(EntityAnchorArgument.Anchor.class, EntityAnchorArgument::anchor);
        argumentRegistry.<CommandSourceStack, CommandBuildContext, EntitySelector, Entity>register(Entity.class, EntityArgument::entity, (context, value) -> value.findSingleEntity(context.getSource()));
        argumentRegistry.<CommandSourceStack, CommandBuildContext, EntitySelector, ServerPlayer>register(ServerPlayer.class, EntityArgument::player, (context, value) -> value.findSinglePlayer(context.getSource()));
        argumentRegistry.<CommandSourceStack, CommandBuildContext, EntitySelector, Entities>register(Entities.class, EntityArgument::entities, (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : new Entities<>(EntityArgument.getEntities(context, name)));
        argumentRegistry.<CommandSourceStack, CommandBuildContext, EntitySelector, Players>register(Players.class, EntityArgument::players, (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : new Players(EntityArgument.getPlayers(context, name)));
        argumentRegistry.<CommandSourceStack, CommandBuildContext, EntitySelector, OptionalEntities>register(OptionalEntities.class, EntityArgument::entities, (context, value) -> new OptionalEntities(value.findEntities(context.getSource())));
        argumentRegistry.<CommandSourceStack, CommandBuildContext, EntitySelector, OptionalPlayers>register(OptionalPlayers.class, EntityArgument::players, (context, value) -> new OptionalPlayers(value.findPlayers(context.getSource())));
        argumentRegistry.<CommandSourceStack, CommandBuildContext, EntitySelector, WaypointTransmitter>register(WaypointTransmitter.class, EntityArgument::entity, (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : WaypointArgument.getWaypoint(context, name));
        argumentRegistry.register(GameType.class, GameModeArgument::gameMode);
        argumentRegistry.register(GameProfileArgument.Result.class, GameProfileArgument::gameProfile);
        argumentRegistry.register(Heightmap.Types.class, HeightmapTypeArgument::heightmap);
        argumentRegistry.<CommandSourceStack, CommandBuildContext, Integer, HexColor>register(HexColor.class, HexColorArgument::hexColor, (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : new HexColor(HexColorArgument.getHexColor(context, name)));
        argumentRegistry.register(Identifier.class, IdentifierArgument::id);
        argumentRegistry.register(MessageArgument.Message.class, MessageArgument::message);
        argumentRegistry.register(NbtPathArgument.NbtPath.class, NbtPathArgument::nbtPath);
        argumentRegistry.register(Tag.class, NbtTagArgument::nbtTag);
        argumentRegistry.<CommandSourceStack, CommandBuildContext, String, Objective>register(
                Objective.class,
                ObjectiveArgument::objective,
                (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : ObjectiveArgument.getObjective(context, name)
        );
        argumentRegistry.register(ObjectiveCriteria.class, ObjectiveCriteriaArgument::criteria);
        argumentRegistry.register(OperationArgument.Operation.class, OperationArgument::operation);
        argumentRegistry.register(ParticleOptions.class, ParticleArgument::particle);
        argumentRegistry.<CommandSourceStack, CommandBuildContext, MinMaxBounds.Ints, MinMaxBounds.Ints>register(MinMaxBounds.Ints.class, RangeArgument::intRange, (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : RangeArgument.Ints.getRange(context, name));
        argumentRegistry.<CommandSourceStack, CommandBuildContext, MinMaxBounds.Doubles, MinMaxBounds.Doubles>register(MinMaxBounds.Doubles.class, RangeArgument::floatRange, (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : RangeArgument.Floats.getRange(context, name));
        registerResourceReference(argumentRegistry, AttributeReference.class, () -> Registries.ATTRIBUTE, (ctx, name) -> new AttributeReference(ResourceArgument.getAttribute(ctx, name)));
        registerResourceReference(argumentRegistry, EntityReference.class, () -> Registries.ENTITY_TYPE, (ctx, name) -> new EntityReference(ResourceArgument.getResource(ctx, name, Registries.ENTITY_TYPE)));
        registerResourceReference(argumentRegistry, SummonableEntityReference.class, () -> Registries.ENTITY_TYPE, (ctx, name) -> new SummonableEntityReference(ResourceArgument.getSummonableEntityType(ctx, name)));
        registerResourceReference(argumentRegistry, MobEffectReference.class, () -> Registries.MOB_EFFECT, (ctx, name) -> new MobEffectReference(ResourceArgument.getResource(ctx, name, Registries.MOB_EFFECT)));
        registerResourceReference(argumentRegistry, EnchantmentReference.class, () -> Registries.ENCHANTMENT, (ctx, name) -> new EnchantmentReference(ResourceArgument.getEnchantment(ctx, name)));
        registerResourceReference(argumentRegistry, StructureReference.class, () -> Registries.STRUCTURE, (ctx, name) -> new StructureReference(ResourceArgument.getStructure(ctx, name)));
        registerResourceReference(argumentRegistry, StructureTemplatePoolReference.class, () -> Registries.TEMPLATE_POOL, (ctx, name) -> new StructureTemplatePoolReference(ResourceArgument.getStructureTemplatePool(ctx, name)));
        argumentRegistry.register(
                AdvancementHolder.class,
                (ArgumentTypeSupplier<CommandSourceStack, CommandBuildContext, Holder.Reference<?>>) () -> ResourceArgument.resource(Registries.ADVANCEMENT),
                (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : AdvancementHolder.wrap(ResourceArgument.getAdvancement(context, name))
        );
        argumentRegistry.register(
                RecipeHolder.class,
                (ArgumentTypeSupplier<CommandSourceStack, CommandBuildContext, Holder.Reference<?>>) () -> ResourceArgument.resource(Registries.RECIPE),
                (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : ResourceArgument.getLearnableRecipe(context, name)
        );
        argumentRegistry.register(
                LootTable.class,
                (ArgumentTypeSupplier<CommandSourceStack, CommandBuildContext, ValidationWrapper<LootTable>>) () -> LootTableArgument.lootTable(LootContextParamSets.ALL_PARAMS),
                (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : LootTableArgument.getLootTable(context, name).validateAndGet(LootContextParamSets.ALL_PARAMS).value()
        );
        argumentRegistry.register(
                LootItemFunction.class,
                (ArgumentTypeSupplier<CommandSourceStack, CommandBuildContext, ValidationWrapper<LootItemFunction>>) () -> LootModifierArgument.lootModifier(LootContextParamSets.ALL_PARAMS),
                (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : LootModifierArgument.getLootModifier(context, name).validateAndGet(LootContextParamSets.ALL_PARAMS).value()
        );
        argumentRegistry.register(
                LootItemCondition.class,
                (ArgumentTypeSupplier<CommandSourceStack, CommandBuildContext, ValidationWrapper<LootItemCondition>>) () -> LootPredicateArgument.lootPredicate(LootContextParamSets.ALL_PARAMS),
                (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : LootPredicateArgument.getLootPredicate(context, name).validateAndGet(LootContextParamSets.ALL_PARAMS).value()
        );
        argumentRegistry.register(
                Dialog.class,
                (ArgumentTypeSupplier<CommandSourceStack, CommandBuildContext, Holder<Dialog>>) DialogArgument::dialog,
                (context, value) -> value.value()
        );
        argumentRegistry.register(
                Feature.class,
                (ArgumentTypeSupplier<CommandSourceStack, CommandBuildContext, Holder<Feature>>) FeatureArgument::feature,
                (context, value) -> value.value()
        );
        registerResourceOrTag(argumentRegistry, BiomeResourceOrTag.class, () -> Registries.BIOME, (ctx, name) -> new BiomeResourceOrTag(ResourceOrTagArgument.getResourceOrTag(ctx, name, Registries.BIOME)));
        registerResourceOrTag(argumentRegistry, PoiTypeResourceOrTag.class, () -> Registries.POINT_OF_INTEREST_TYPE, (ctx, name) -> new PoiTypeResourceOrTag(ResourceOrTagArgument.getResourceOrTag(ctx, name, Registries.POINT_OF_INTEREST_TYPE)));
        registerResourceOrTag(argumentRegistry, StructureResourceOrTag.class, () -> Registries.STRUCTURE, (ctx, name) -> new StructureResourceOrTag(ResourceOrTagArgument.getResourceOrTag(ctx, name, Registries.STRUCTURE)));
        argumentRegistry.register(
                GameTestInstances.class,
                (ArgumentTypeSupplier<CommandSourceStack, CommandBuildContext, ResourceSelectorArgument.Result<?>>) () -> ResourceSelectorArgument.resourceSelector(Registries.TEST_INSTANCE),
                (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : new GameTestInstances(ResourceSelectorArgument.getAndLookupSelectedResources(context, name))
        );
        argumentRegistry.register(DisplaySlot.class, ScoreboardSlotArgument::displaySlot);
        argumentRegistry.<CommandSourceStack, CommandBuildContext, ScoreHolderArgument.Result, ScoreHolder>register(ScoreHolder.class, ScoreHolderArgument::scoreHolder, (context, value) -> new ScoreHolder(value));
        argumentRegistry.<CommandSourceStack, CommandBuildContext, ScoreHolderArgument.Result, ScoreHolders>register(ScoreHolders.class, ScoreHolderArgument::scoreHolders, (context, value) -> new ScoreHolders(value));
        argumentRegistry.<CommandSourceStack, CommandBuildContext, Integer, Slot>register(Slot.class, SlotArgument::slot, (context, value) -> new Slot(value));
        argumentRegistry.register(SlotRange.class, SlotsArgument::slots);
        argumentRegistry.register(Style.class, StyleArgument::style);
        argumentRegistry.<CommandSourceStack, CommandBuildContext, String, Team>register(Team.class, TeamArgument::team, (context, value) -> new Team(value));
        argumentRegistry.register(Mirror.class, TemplateMirrorArgument::templateMirror);
        argumentRegistry.register(Rotation.class, TemplateRotationArgument::templateRotation);
        argumentRegistry.register(Time.class, (RangedArgumentTypeSupplier<CommandSourceStack, CommandBuildContext, Integer>) (min, max) -> new TimeArgument(bounds(min == null ? 0 : min, max)).toBrigadier(), (context, value) -> new Time(value));
        argumentRegistry.register(UUID.class, UuidArgument::uuid);
    }

    private static <T extends Comparable<T>> MinMaxBounds.Bounds<T> bounds(@Nullable T min, @Nullable T max) {
        return new MinMaxBounds.Bounds<>(Optional.ofNullable(min), Optional.ofNullable(max));
    }

    private static <T extends ResourceOrTagBase<R>, R> void registerResourceOrTag(ArgumentTypeRegistryImpl argumentRegistry, Class<T> clazz, Supplier<ResourceKey<Registry<R>>> registrySupplier, CommandBiFunction<CommandContext<CommandSourceStack>, String, T> referenceSupplier) {
        argumentRegistry.register(
                clazz,
                (ArgumentTypeSupplier<CommandSourceStack, CommandBuildContext, R>) () -> (ArgumentType) ResourceOrTagArgument.resourceOrTag(registrySupplier.get()),
                (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : referenceSupplier.apply(context, name)
        );
    }

    private static <T extends ReferenceBase<R>, R> void registerResourceReference(ArgumentTypeRegistryImpl argumentRegistry, Class<T> clazz, Supplier<ResourceKey<Registry<R>>> registrySupplier, CommandBiFunction<CommandContext<CommandSourceStack>, String, T> referenceSupplier) {
        argumentRegistry.register(
                clazz,
                (ArgumentTypeSupplier<CommandSourceStack, CommandBuildContext, R>) () -> (ArgumentType) ResourceArgument.resource(registrySupplier.get()),
                (RawArgumentTypeConverter) (context, name, value) -> value == null ? null : referenceSupplier.apply(context, name)
        );
    }

}
