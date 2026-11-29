package io.github.dovahkiinyuzuko.wbms.client.command

import com.mojang.brigadier.Command
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.suggestion.SuggestionProvider
import com.mojang.brigadier.suggestion.Suggestions
import com.mojang.brigadier.suggestion.SuggestionsBuilder
import io.github.dovahkiinyuzuko.wbms.client.WbmsClientState
import io.github.dovahkiinyuzuko.wbms.core.model.CardinalDirection
import io.github.dovahkiinyuzuko.wbms.core.model.HudPosition
import io.github.dovahkiinyuzuko.wbms.core.model.MiningOrigin
import io.github.dovahkiinyuzuko.wbms.core.model.RotationDirection
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource
import net.minecraft.core.Direction
import net.minecraft.network.chat.Component
import java.util.concurrent.CompletableFuture

object WbmsCommands {

    private val SUGGEST_ORIGIN_IDS = SuggestionProvider<FabricClientCommandSource> { _, builder ->
        suggestMatching(WbmsClientState.repository.listAll().map { it.id }, builder)
    }

    private val SUGGEST_SPACINGS = SuggestionProvider<FabricClientCommandSource> { _, builder ->
        suggestMatching(listOf("2", "3", "4"), builder)
    }

    private val SUGGEST_DIRECTIONS = SuggestionProvider<FabricClientCommandSource> { _, builder ->
        suggestMatching(CardinalDirection.entries.map { it.cliName }, builder)
    }

    private val SUGGEST_ROTATIONS = SuggestionProvider<FabricClientCommandSource> { _, builder ->
        suggestMatching(RotationDirection.entries.map { it.cliName }, builder)
    }

    private val SUGGEST_HUD_POSITIONS = SuggestionProvider<FabricClientCommandSource> { _, builder ->
        suggestMatching(HudPosition.entries.map { it.cliName }, builder)
    }

    private val SUGGEST_PLAYER_X = SuggestionProvider<FabricClientCommandSource> { ctx, builder ->
        suggestMatching(listOf(ctx.source.player.blockPosition().x.toString()), builder)
    }

    private val SUGGEST_PLAYER_Y = SuggestionProvider<FabricClientCommandSource> { ctx, builder ->
        suggestMatching(listOf(ctx.source.player.blockPosition().y.toString()), builder)
    }

    private val SUGGEST_PLAYER_Z = SuggestionProvider<FabricClientCommandSource> { ctx, builder ->
        suggestMatching(listOf(ctx.source.player.blockPosition().z.toString()), builder)
    }

    fun register() {
        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->
            dispatcher.register(
                ClientCommandManager.literal("wbms")
                    .executes { ctx -> sendHelp(ctx.source) }
                    .then(ClientCommandManager.literal("help").executes { ctx -> sendHelp(ctx.source) })
                    .then(ClientCommandManager.literal("list").executes { ctx -> handleList(ctx.source) })
                    .then(
                        ClientCommandManager.literal("add")
                            .then(
                                ClientCommandManager.argument("id", StringArgumentType.word())
                                    .executes { ctx ->
                                        val pos = ctx.source.player.blockPosition()
                                        handleAdd(ctx.source, StringArgumentType.getString(ctx, "id"), pos.x, pos.y, pos.z, 3, null, null)
                                    }
                                    .then(
                                        ClientCommandManager.argument("spacing", IntegerArgumentType.integer(1, 32))
                                            .suggests(SUGGEST_SPACINGS)
                                            .executes { ctx ->
                                                val pos = ctx.source.player.blockPosition()
                                                handleAdd(
                                                    ctx.source,
                                                    StringArgumentType.getString(ctx, "id"),
                                                    pos.x, pos.y, pos.z,
                                                    IntegerArgumentType.getInteger(ctx, "spacing"),
                                                    null, null
                                                )
                                            }
                                            .then(
                                                ClientCommandManager.argument("direction", StringArgumentType.word())
                                                    .suggests(SUGGEST_DIRECTIONS)
                                                    .executes { ctx ->
                                                        val pos = ctx.source.player.blockPosition()
                                                        handleAdd(
                                                            ctx.source,
                                                            StringArgumentType.getString(ctx, "id"),
                                                            pos.x, pos.y, pos.z,
                                                            IntegerArgumentType.getInteger(ctx, "spacing"),
                                                            StringArgumentType.getString(ctx, "direction"),
                                                            null
                                                        )
                                                    }
                                                    .then(
                                                        ClientCommandManager.argument("rotation", StringArgumentType.word())
                                                            .suggests(SUGGEST_ROTATIONS)
                                                            .executes { ctx ->
                                                                val pos = ctx.source.player.blockPosition()
                                                                handleAdd(
                                                                    ctx.source,
                                                                    StringArgumentType.getString(ctx, "id"),
                                                                    pos.x, pos.y, pos.z,
                                                                    IntegerArgumentType.getInteger(ctx, "spacing"),
                                                                    StringArgumentType.getString(ctx, "direction"),
                                                                    StringArgumentType.getString(ctx, "rotation")
                                                                )
                                                            }
                                                    )
                                            )
                                    )
                            )
                    )
                    .then(
                        ClientCommandManager.literal("addat")
                            .then(
                                ClientCommandManager.argument("id", StringArgumentType.word())
                                    .then(
                                        ClientCommandManager.argument("x", IntegerArgumentType.integer())
                                            .suggests(SUGGEST_PLAYER_X)
                                            .then(
                                                ClientCommandManager.argument("y", IntegerArgumentType.integer())
                                                    .suggests(SUGGEST_PLAYER_Y)
                                                    .then(
                                                        ClientCommandManager.argument("z", IntegerArgumentType.integer())
                                                            .suggests(SUGGEST_PLAYER_Z)
                                                            .executes { ctx ->
                                                                handleAdd(
                                                                    ctx.source,
                                                                    StringArgumentType.getString(ctx, "id"),
                                                                    IntegerArgumentType.getInteger(ctx, "x"),
                                                                    IntegerArgumentType.getInteger(ctx, "y"),
                                                                    IntegerArgumentType.getInteger(ctx, "z"),
                                                                    3, null, null
                                                                )
                                                            }
                                                            .then(
                                                                ClientCommandManager.argument("spacing", IntegerArgumentType.integer(1, 32))
                                                                    .suggests(SUGGEST_SPACINGS)
                                                                    .executes { ctx ->
                                                                        handleAdd(
                                                                            ctx.source,
                                                                            StringArgumentType.getString(ctx, "id"),
                                                                            IntegerArgumentType.getInteger(ctx, "x"),
                                                                            IntegerArgumentType.getInteger(ctx, "y"),
                                                                            IntegerArgumentType.getInteger(ctx, "z"),
                                                                            IntegerArgumentType.getInteger(ctx, "spacing"),
                                                                            null, null
                                                                        )
                                                                    }
                                                                    .then(
                                                                        ClientCommandManager.argument("direction", StringArgumentType.word())
                                                                            .suggests(SUGGEST_DIRECTIONS)
                                                                            .executes { ctx ->
                                                                                handleAdd(
                                                                                    ctx.source,
                                                                                    StringArgumentType.getString(ctx, "id"),
                                                                                    IntegerArgumentType.getInteger(ctx, "x"),
                                                                                    IntegerArgumentType.getInteger(ctx, "y"),
                                                                                    IntegerArgumentType.getInteger(ctx, "z"),
                                                                                    IntegerArgumentType.getInteger(ctx, "spacing"),
                                                                                    StringArgumentType.getString(ctx, "direction"),
                                                                                    null
                                                                                )
                                                                            }
                                                                            .then(
                                                                                ClientCommandManager.argument("rotation", StringArgumentType.word())
                                                                                    .suggests(SUGGEST_ROTATIONS)
                                                                                    .executes { ctx ->
                                                                                        handleAdd(
                                                                                            ctx.source,
                                                                                            StringArgumentType.getString(ctx, "id"),
                                                                                            IntegerArgumentType.getInteger(ctx, "x"),
                                                                                            IntegerArgumentType.getInteger(ctx, "y"),
                                                                                            IntegerArgumentType.getInteger(ctx, "z"),
                                                                                            IntegerArgumentType.getInteger(ctx, "spacing"),
                                                                                            StringArgumentType.getString(ctx, "direction"),
                                                                                            StringArgumentType.getString(ctx, "rotation")
                                                                                        )
                                                                                    }
                                                                            )
                                                                    )
                                                            )
                                                    )
                                            )
                                    )
                            )
                    )
                    .then(
                        ClientCommandManager.literal("hud")
                            .then(
                                ClientCommandManager.argument("position", StringArgumentType.word())
                                    .suggests(SUGGEST_HUD_POSITIONS)
                                    .executes { ctx ->
                                        handleHud(ctx.source, StringArgumentType.getString(ctx, "position"))
                                    }
                            )
                    )
                    .then(
                        ClientCommandManager.literal("toggle")
                            .then(
                                ClientCommandManager.argument("id", StringArgumentType.word())
                                    .suggests(SUGGEST_ORIGIN_IDS)
                                    .executes { ctx ->
                                        handleToggle(ctx.source, StringArgumentType.getString(ctx, "id"))
                                    }
                            )
                    )
                    .then(
                        ClientCommandManager.literal("remove")
                            .then(
                                ClientCommandManager.argument("id", StringArgumentType.word())
                                    .suggests(SUGGEST_ORIGIN_IDS)
                                    .executes { ctx ->
                                        handleRemove(ctx.source, StringArgumentType.getString(ctx, "id"))
                                    }
                            )
                    )
            )
        }
    }

    private fun handleAdd(
        source: FabricClientCommandSource,
        id: String,
        x: Int,
        y: Int,
        z: Int,
        spacing: Int,
        dirArg: String?,
        rotArg: String?
    ): Int {
        val player = source.player
        val direction = if (dirArg != null) {
            CardinalDirection.fromCliName(dirArg) ?: run {
                source.sendError(Component.translatable("command.wbms.error.invalid_direction"))
                return 0
            }
        } else {
            fromMinecraftDirection(player.direction)
        }

        val rotation = if (rotArg != null) {
            RotationDirection.fromCliName(rotArg) ?: run {
                source.sendError(Component.translatable("command.wbms.error.invalid_rotation"))
                return 0
            }
        } else {
            RotationDirection.CLOCKWISE
        }

        val dimension = player.level().dimension().location().toString()
        val origin = MiningOrigin(
            id = id,
            x = x,
            y = y,
            z = z,
            dimension = dimension,
            spacing = spacing,
            initialDirection = direction,
            rotation = rotation,
            visible = true
        )

        if (!WbmsClientState.repository.addIfAbsent(origin)) {
            source.sendError(Component.translatable("command.wbms.error.already_exists", origin.id))
            return 0
        }
        source.sendFeedback(
            Component.translatable(
                "command.wbms.add.success",
                origin.id,
                origin.x,
                origin.y,
                origin.z,
                origin.spacing,
                origin.initialDirection.cliName,
                origin.rotation.cliName
            )
        )
        return Command.SINGLE_SUCCESS
    }

    private fun handleHud(source: FabricClientCommandSource, posArg: String): Int {
        val position = HudPosition.fromCliName(posArg) ?: run {
            source.sendError(Component.translatable("command.wbms.error.invalid_hud"))
            return 0
        }
        WbmsClientState.settings.updateHudPosition(position)
        source.sendFeedback(Component.translatable("command.wbms.hud.success", position.cliName))
        return Command.SINGLE_SUCCESS
    }

    private fun handleToggle(source: FabricClientCommandSource, id: String): Int {
        val updated = WbmsClientState.repository.toggle(id)
        if (updated == null) {
            source.sendError(Component.translatable("command.wbms.error.not_found", id))
            return 0
        }
        val stateComp = Component.translatable(
            if (updated.visible) "command.wbms.state.on" else "command.wbms.state.off"
        )
        source.sendFeedback(Component.translatable("command.wbms.toggle.success", updated.id, stateComp))
        return Command.SINGLE_SUCCESS
    }

    private fun handleRemove(source: FabricClientCommandSource, id: String): Int {
        if (!WbmsClientState.repository.remove(id)) {
            source.sendError(Component.translatable("command.wbms.error.not_found", id))
            return 0
        }
        source.sendFeedback(Component.translatable("command.wbms.remove.success", id))
        return Command.SINGLE_SUCCESS
    }

    private fun handleList(source: FabricClientCommandSource): Int {
        val origins = WbmsClientState.repository.listAll()
        if (origins.isEmpty()) {
            source.sendFeedback(Component.translatable("command.wbms.list.empty"))
            return Command.SINGLE_SUCCESS
        }
        val currentDim = source.player.level().dimension().location().toString()
        source.sendFeedback(Component.translatable("command.wbms.list.header", origins.size))
        for (o in origins) {
            val stateComp = Component.translatable(
                if (o.visible) "command.wbms.state.on" else "command.wbms.state.off"
            )
            val dimMark = if (o.dimension == currentDim) "*" else " "
            source.sendFeedback(
                Component.translatable(
                    "command.wbms.list.entry",
                    dimMark,
                    o.id,
                    stateComp,
                    o.x,
                    o.y,
                    o.z,
                    o.spacing,
                    o.initialDirection.cliName,
                    o.rotation.cliName,
                    o.dimension
                )
            )
        }
        return Command.SINGLE_SUCCESS
    }

    private fun sendHelp(source: FabricClientCommandSource): Int {
        source.sendFeedback(Component.translatable("command.wbms.help.header"))
        source.sendFeedback(Component.translatable("command.wbms.help.add"))
        source.sendFeedback(Component.translatable("command.wbms.help.addat"))
        source.sendFeedback(Component.translatable("command.wbms.help.hud"))
        source.sendFeedback(Component.translatable("command.wbms.help.toggle"))
        source.sendFeedback(Component.translatable("command.wbms.help.remove"))
        source.sendFeedback(Component.translatable("command.wbms.help.list"))
        return Command.SINGLE_SUCCESS
    }

    private fun suggestMatching(
        candidates: Iterable<String>,
        builder: SuggestionsBuilder
    ): CompletableFuture<Suggestions> {
        val remaining = builder.remainingLowerCase
        for (candidate in candidates) {
            if (candidate.lowercase().startsWith(remaining)) {
                builder.suggest(candidate)
            }
        }
        return builder.buildFuture()
    }

    private fun fromMinecraftDirection(dir: Direction): CardinalDirection = when (dir) {
        Direction.NORTH -> CardinalDirection.NORTH
        Direction.EAST -> CardinalDirection.EAST
        Direction.SOUTH -> CardinalDirection.SOUTH
        Direction.WEST -> CardinalDirection.WEST
        else -> CardinalDirection.NORTH
    }
}
