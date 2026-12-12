package com.ajustor.hearthborn.data;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.family.FamilyTree;
import com.ajustor.hearthborn.family.Person;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.List;
import java.util.Locale;

/** L'arbre généalogique du monde, gardé avec l'Overworld : un joueur absent garde sa place, ses descendants aussi. */
public class FamilyData extends SavedData {
	public static final Codec<Person.Stage> STAGE = Codec.STRING.xmap(
			s -> Person.Stage.valueOf(s.toUpperCase(Locale.ROOT)), Person.Stage::id);
	public static final Codec<Person> PERSON = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.CODEC.fieldOf("id").forGetter(Person::id),
			Codec.STRING.optionalFieldOf("name", "").forGetter(Person::name),
			UUIDUtil.CODEC.listOf().optionalFieldOf("parents", List.of()).forGetter(Person::parents),
			Codec.BOOL.optionalFieldOf("adopted", false).forGetter(Person::adopted),
			UUIDUtil.CODEC.optionalFieldOf("partner").forGetter(Person::partner),
			STAGE.optionalFieldOf("stage", Person.Stage.NONE).forGetter(Person::stage)
	).apply(i, Person::new));
	public static final Codec<FamilyData> CODEC = RecordCodecBuilder.create(i -> i.group(
			PERSON.listOf().optionalFieldOf("people", List.of()).forGetter(d -> List.copyOf(d.tree.people())),
			Codec.unboundedMap(net.minecraft.core.UUIDUtil.STRING_CODEC, net.minecraft.core.GlobalPos.CODEC)
					.optionalFieldOf("chests", java.util.Map.of()).forGetter(d -> java.util.Map.copyOf(d.chests))
	).apply(i, FamilyData::new));
	private static final SavedDataType<FamilyData> TYPE = new SavedDataType<>(Hearthborn.id("family"), FamilyData::new,
			CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

	private final FamilyTree tree;
	/** Le coffre du foyer de chaque joueur qui en a désigné un : ses enfants y déposent leurs récoltes. */
	private final java.util.Map<java.util.UUID, net.minecraft.core.GlobalPos> chests = new java.util.HashMap<>();

	public FamilyData() {
		this(List.of(), java.util.Map.of());
	}

	private FamilyData(List<Person> people, java.util.Map<java.util.UUID, net.minecraft.core.GlobalPos> chests) {
		this.tree = new FamilyTree(people);
		this.chests.putAll(chests);
	}

	public java.util.Optional<net.minecraft.core.GlobalPos> chest(java.util.UUID owner) {
		return java.util.Optional.ofNullable(chests.get(owner));
	}

	public void setChest(java.util.UUID owner, net.minecraft.core.GlobalPos pos) {
		chests.put(owner, pos);
		setDirty();
	}

	/**
	 * Le coffre du foyer d'un humain : le sien, sinon celui du plus proche de ses ascendants qui en a un (un enfant
	 * dépose chez ses parents, un petit-enfant de PNJ chez ses grands-parents).
	 */
	public java.util.Optional<net.minecraft.core.GlobalPos> householdChest(java.util.UUID id) {
		java.util.Optional<net.minecraft.core.GlobalPos> own = chest(id);
		if (own.isPresent()) {
			return own;
		}
		for (java.util.UUID ancestor : tree.ancestors(id, com.ajustor.hearthborn.social.Relations.FAMILY_GENERATIONS)) {
			java.util.Optional<net.minecraft.core.GlobalPos> chest = chest(ancestor);
			if (chest.isPresent()) {
				return chest;
			}
		}
		return java.util.Optional.empty();
	}

	public static FamilyData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	/** L'arbre, à modifier puis {@link #setDirty()}. */
	public FamilyTree tree() {
		return tree;
	}
}
