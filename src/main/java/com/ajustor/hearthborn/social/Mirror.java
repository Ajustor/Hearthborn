package com.ajustor.hearthborn.social;

import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.event.HearthbornEvents;
import com.ajustor.hearthborn.api.family.Request;
import com.ajustor.hearthborn.data.FamilyData;
import com.ajustor.hearthborn.data.GenomeCodecs;
import com.ajustor.hearthborn.family.Person;
import com.ajustor.hearthborn.genetics.Genome;
import com.ajustor.hearthborn.registry.HbAttachments;
import com.ajustor.hearthborn.registry.HbGenes;
import com.ajustor.hearthborn.body.BodyAttributes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;

import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * Les couples et les naissances qu'un autre mod décide (MineCities et son maire) : Hearthborn ne fait que les
 * inscrire dans l'arbre et transmettre les gènes.
 */
public final class Mirror {
	/** Le génome d'un enfant conçu sous un autre mod, gardé par sa mère jusqu'à la naissance. */
	public record Conceived(Genome genome, UUID father) {
		public static final Codec<Conceived> CODEC = RecordCodecBuilder.create(i -> i.group(
				GenomeCodecs.GENOME.fieldOf("genome").forGetter(Conceived::genome),
				UUIDUtil.CODEC.fieldOf("father").forGetter(Conceived::father)
		).apply(i, Conceived::new));
	}

	private Mirror() {
	}

	public static boolean record(MinecraftServer server, HearthbornHuman a, HearthbornHuman b, Request request) {
		Person.Stage target = Relations.stageOf(request).orElseThrow(() -> new IllegalArgumentException(request.id()));
		for (Request step : List.of(Request.COURT, Request.ENGAGE, Request.MARRY)) {
			Person.Stage stage = Relations.stageOf(step).orElseThrow();
			if (togetherAt(server, a, b, stage)) {
				if (stage == target) {
					return true;
				}
				continue;
			}
			if (!Relations.advanceTogether(server, a, b, step)) {
				return false;
			}
			if (stage == target) {
				return true;
			}
		}
		return false;
	}

	/** Le couple en est-il déjà à cette étape (ou au-delà) ? */
	private static boolean togetherAt(MinecraftServer server, HearthbornHuman a, HearthbornHuman b, Person.Stage stage) {
		var tree = Relations.tree(server);
		UUID ida = a.asEntity().getUUID();
		return tree.partner(ida).equals(Optional.of(b.asEntity().getUUID())) && tree.stage(ida).ordinal() >= stage.ordinal();
	}

	public static void separate(MinecraftServer server, HearthbornHuman human) {
		FamilyData data = FamilyData.get(server);
		if (data.tree().separate(human.asEntity().getUUID()).isPresent()) {
			data.setDirty();
		}
	}

	public static void conceive(MinecraftServer server, HearthbornHuman mother, HearthbornHuman father) {
		Relations.enroll(server, mother);
		Relations.enroll(server, father);
		double inbreeding = Relations.tree(server).kinship(mother.asEntity().getUUID(), father.asEntity().getUUID());
		Genome genome = Pregnancies.childGenome(HbGenes.ensureGenome(mother), HbGenes.ensureGenome(father),
				new SplittableRandom(mother.asEntity().getRandom().nextLong()), inbreeding);
		mother.asEntity().setAttached(HbAttachments.CONCEIVED, new Conceived(genome, father.asEntity().getUUID()));
	}

	public static Genome born(MinecraftServer server, HearthbornHuman child, HearthbornHuman mother) {
		Relations.enroll(server, mother);
		Conceived conceived = mother.asEntity().removeAttached(HbAttachments.CONCEIVED);
		SplittableRandom random = new SplittableRandom(mother.asEntity().getRandom().nextLong());
		Genome genome = conceived != null ? conceived.genome()
				: Pregnancies.childGenome(HbGenes.ensureGenome(mother), HbGenes.REGISTRY.randomGenome(random), random);
		List<UUID> parents = conceived != null ? List.of(mother.asEntity().getUUID(), conceived.father())
				: List.of(mother.asEntity().getUUID());
		child.setGenome(genome);
		BodyAttributes.apply(child);
		FamilyData data = FamilyData.get(server);
		data.tree().addChild(child.asEntity().getUUID(), child.familyName(), parents, false);
		data.setDirty();
		List<HearthbornHuman> present = new java.util.ArrayList<>(List.of(mother));
		if (conceived != null) {
			Relations.find(server, conceived.father()).ifPresent(present::add);
		}
		HearthbornEvents.CHILD_BORN.invoker().onChildBorn(child, present, false);
		return genome;
	}
}
