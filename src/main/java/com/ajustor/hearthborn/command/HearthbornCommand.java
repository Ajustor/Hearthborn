package com.ajustor.hearthborn.command;

import com.ajustor.hearthborn.api.Humans;
import com.ajustor.hearthborn.genetics.GeneValue;
import com.ajustor.hearthborn.genetics.Genome;
import com.ajustor.hearthborn.registry.HbGenes;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** /hearthborn genome [cibles] : lire le génome ; /hearthborn genome reroll [cibles] : en tirer un nouveau. */
public final class HearthbornCommand {
	private HearthbornCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("hearthborn")
				// La réponse à une demande (boutons du chat) : pour tous.
				.then(Commands.literal("answer")
						.then(Commands.argument("id", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
								.then(Commands.literal("accept").executes(ctx -> answer(ctx, true)))
								.then(Commands.literal("refuse").executes(ctx -> answer(ctx, false)))))
				.then(Commands.literal("race")
						.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
						.then(Commands.argument("targets", EntityArgument.entities())
								.then(Commands.argument("race", net.minecraft.commands.arguments.IdentifierArgument.id())
										.suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
												com.ajustor.hearthborn.race.RaceStore.SERVER.all().stream()
														.map(com.ajustor.hearthborn.api.race.Race::id), b))
										.executes(HearthbornCommand::race))))
				.then(Commands.literal("genome")
						.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
						.executes(ctx -> show(ctx, List.of(ctx.getSource().getEntityOrException())))
						.then(Commands.argument("targets", EntityArgument.entities())
								.executes(ctx -> show(ctx, EntityArgument.getEntities(ctx, "targets"))))
						.then(Commands.literal("reroll")
								.executes(ctx -> reroll(ctx, List.of(ctx.getSource().getEntityOrException())))
								.then(Commands.argument("targets", EntityArgument.entities())
										.executes(ctx -> reroll(ctx, EntityArgument.getEntities(ctx, "targets")))))));
	}

	private static int answer(CommandContext<CommandSourceStack> ctx, boolean accept)
			throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		var player = ctx.getSource().getPlayerOrException();
		return com.ajustor.hearthborn.social.Relations.answer(ctx.getSource().getServer(), Humans.of(player).orElseThrow(),
				com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "id"), accept) ? 1 : 0;
	}

	private static int race(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		String race = net.minecraft.commands.arguments.IdentifierArgument.getId(ctx, "race").toString();
		if (com.ajustor.hearthborn.race.RaceStore.SERVER.get(race).isEmpty()) {
			ctx.getSource().sendFailure(Component.translatable("commands.hearthborn.race.unknown", race));
			return 0;
		}
		int count = 0;
		for (Entity entity : EntityArgument.getEntities(ctx, "targets")) {
			if (entity instanceof net.minecraft.world.entity.LivingEntity living && Humans.of(entity).isPresent()) {
				com.ajustor.hearthborn.api.HearthbornApi.get().setRace(living, race);
				count++;
			}
		}
		int done = count;
		ctx.getSource().sendSuccess(() -> Component.translatable("commands.hearthborn.race.set", done, race), true);
		return count;
	}

	private static int show(CommandContext<CommandSourceStack> ctx, Collection<? extends Entity> targets) {
		int count = 0;
		for (Entity entity : targets) {
			var human = Humans.of(entity);
			Genome genome = human.map(h -> h.genome()).orElse(null);
			if (genome == null) {
				ctx.getSource().sendFailure(Component.translatable("commands.hearthborn.genome.none", entity.getDisplayName()));
				continue;
			}
			ctx.getSource().sendSuccess(() -> describe(entity, genome), false);
			count++;
		}
		return count;
	}

	private static int reroll(CommandContext<CommandSourceStack> ctx, Collection<? extends Entity> targets) {
		int count = 0;
		for (Entity entity : targets) {
			var human = Humans.of(entity);
			if (human.isPresent()) {
				Genome genome = HbGenes.reroll(human.get());
				ctx.getSource().sendSuccess(() -> describe(entity, genome), true);
				count++;
			}
		}
		return count;
	}

	public static MutableComponent describe(Entity entity, Genome genome) {
		MutableComponent text = Component.translatable("commands.hearthborn.genome.header", entity.getDisplayName())
				.withStyle(ChatFormatting.GOLD);
		for (Map.Entry<String, GeneValue> e : genome.values().entrySet()) {
			String value = switch (e.getValue()) {
				case GeneValue.Continuous c -> String.format(java.util.Locale.ROOT, "%.3f", c.value());
				case GeneValue.Alleles a -> a.notation();
				case GeneValue.Category c -> c.value();
			};
			boolean known = HbGenes.REGISTRY.get(e.getKey()).isPresent();
			text.append(Component.literal("\n " + e.getKey() + " = " + value)
					.withStyle(known ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY));
		}
		return text;
	}
}
