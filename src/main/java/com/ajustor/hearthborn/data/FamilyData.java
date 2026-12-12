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
	public static final Codec<FamilyData> CODEC = PERSON.listOf().optionalFieldOf("people", List.of())
			.xmap(FamilyData::new, d -> List.copyOf(d.tree.people())).codec();
	private static final SavedDataType<FamilyData> TYPE = new SavedDataType<>(Hearthborn.id("family"), FamilyData::new,
			CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

	private final FamilyTree tree;

	public FamilyData() {
		this(List.of());
	}

	private FamilyData(List<Person> people) {
		this.tree = new FamilyTree(people);
	}

	public static FamilyData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	/** L'arbre, à modifier puis {@link #setDirty()}. */
	public FamilyTree tree() {
		return tree;
	}
}
