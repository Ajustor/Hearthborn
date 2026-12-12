package com.ajustor.hearthborn.client.screen;

import com.ajustor.hearthborn.api.Appearance;
import com.ajustor.hearthborn.appearance.CharacterEdit;
import com.ajustor.hearthborn.appearance.Phenotype;
import com.ajustor.hearthborn.api.Sex;
import com.ajustor.hearthborn.client.look.HumanLook;
import com.ajustor.hearthborn.client.skin.LayerLibrary;
import com.ajustor.hearthborn.genetics.BaseGenes;
import com.ajustor.hearthborn.genetics.Genome;
import com.ajustor.hearthborn.genetics.GeneValue;
import com.ajustor.hearthborn.api.HearthbornApi;
import com.ajustor.hearthborn.api.race.Race;
import com.ajustor.hearthborn.race.RaceRules;
import com.ajustor.hearthborn.race.RaceStore;
import com.ajustor.hearthborn.network.HbNetwork;
import com.ajustor.hearthborn.registry.HbAttachments;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;

/**
 * L'éditeur de personnage : à gauche le joueur tel qu'il sera, à droite le corps (sexe, taille, corpulence,
 * épaules, hanches, poitrine, peau, visage) puis les teintes et les couches (cheveux, yeux, coupe, pilosité, tenue). Rien
 * n'est envoyé avant « Valider » : l'aperçu montre un brouillon.
 */
public class EditorScreen extends Screen {
	private static final int ROW = 22;
	private static final int TOP = 32;

	private final Genome original;
	private String race;
	private final Map<String, Double> genes = new HashMap<>();
	private Sex sex;
	private double shoulders;
	private double hips;
	private double chest;
	private String hair;
	private String facialHair;
	private String outfit;
	private boolean mojangSkin;

	public EditorScreen() {
		super(Component.translatable("screen.hearthborn.editor"));
		var player = net.minecraft.client.Minecraft.getInstance().player;
		Genome genome = player == null ? null : player.getAttached(HbAttachments.GENOME);
		this.original = genome == null ? Genome.EMPTY : genome;
		this.race = RaceRules.raceId(original);
		Appearance a = player == null ? Appearance.DEFAULT
				: player.getAttachedOrElse(HbAttachments.APPEARANCE, Appearance.DEFAULT);
		for (String gene : CharacterEdit.EDITABLE) {
			genes.put(gene, original.continuous(gene, 0.5));
		}
		sex = a.sex();
		shoulders = a.shoulders();
		hips = a.hips();
		chest = a.chest();
		hair = a.hair();
		facialHair = a.facialHair();
		outfit = a.outfit();
		mojangSkin = a.mojangSkin();
		updateDraft();
	}

	private Appearance appearance() {
		return new Appearance(sex, shoulders, hips, chest, hair, facialHair, outfit, mojangSkin, true);
	}

	/** Le génome de départ du brouillon : l'original, passé dans la race choisie s'il en a changé. */
	private Genome base() {
		if (race.equals(RaceRules.raceId(original))) {
			return original;
		}
		return RaceRules.normalize(original.with(HearthbornApi.RACE_GENE, new GeneValue.Category(race)),
				RaceStore.CLIENT, true);
	}

	/** Le génome du brouillon, réglé comme le serveur le réglera : gènes éditables seulement, dans leurs bornes. */
	private Genome genome() {
		Genome base = base();
		Map<String, Double> edits = new HashMap<>(genes);
		edits.keySet().removeIf(gene -> !RaceRules.editable(base, gene, RaceStore.CLIENT));
		Genome edited = CharacterEdit.apply(base, edits, gene -> {
			Race.Range range = RaceRules.bounds(base, gene, RaceStore.CLIENT);
			return new double[] {range.min(), range.max()};
		});
		return RaceRules.normalize(edited, RaceStore.CLIENT, false);
	}

	private void resetGenes() {
		Genome base = base();
		for (String gene : CharacterEdit.EDITABLE) {
			genes.put(gene, base.continuous(gene, 0.5));
		}
	}

	private void updateDraft() {
		HumanLook.setDraft(new HumanLook(genome(), appearance()));
	}

	private int previewWidth() {
		return Math.max(80, Math.min(140, width / 4));
	}

	private int columnWidth() {
		return Math.max(100, Math.min(150, (width - previewWidth() - 30) / 2));
	}

	@Override
	protected void init() {
		int col = columnWidth();
		int x1 = previewWidth() + 10;
		int x2 = x1 + col + 6;
		int y = TOP;

		addRenderableWidget(CycleButton.builder((Sex s) -> Component.translatable("hearthborn.sex." + s.id()), sex)
				.withValues(List.of(Sex.values()))
				.create(x1, y, col, 20, Component.translatable("hearthborn.editor.sex"), (b, v) -> {
					sex = v;
					updateDraft();
				}));
		y += ROW;
		y = gene(x1, y, col, BaseGenes.HEIGHT, "height",
				v -> Component.literal(Math.round((Phenotype.MIN_SCALE + (Phenotype.MAX_SCALE - Phenotype.MIN_SCALE) * v) * 100) + " %"));
		y = gene(x1, y, col, BaseGenes.BUILD, "build", EditorScreen::percent);
		y = slider(x1, y, col, "shoulders", shoulders, v -> shoulders = v, EditorScreen::percent);
		y = slider(x1, y, col, "hips", hips, v -> hips = v, EditorScreen::percent);
		y = slider(x1, y, col, "chest", chest, v -> chest = v, EditorScreen::percent);
		y = gene(x1, y, col, BaseGenes.MELANIN, "skin", EditorScreen::percent);
		gene(x1, y, col, BaseGenes.FACE, "face",
				v -> Component.literal(String.valueOf(1 + Math.min(Phenotype.FACES - 1, (int) (v * Phenotype.FACES)))));

		y = TOP;
		List<String> races = RaceStore.CLIENT.all().stream().filter(Race::selectable).map(Race::id)
				.collect(java.util.stream.Collectors.toCollection(ArrayList::new));
		if (!races.contains(race)) {
			races.add(race);
		}
		// Une race qu'on ne choisit pas (donnée par un autre mod, ou héritée) ne se quitte pas ici.
		boolean locked = RaceRules.race(original, RaceStore.CLIENT).map(r -> !r.selectable()).orElse(false);
		if (!locked && races.size() > 1) {
			addRenderableWidget(CycleButton.builder(EditorScreen::raceName, race)
					.withValues(races)
					.create(x2, y, col, 20, Component.translatable("hearthborn.editor.race"), (b, v) -> {
						race = v;
						resetGenes();
						updateDraft();
						rebuildWidgets();
					}));
			y += ROW;
		}
		y = gene(x2, y, col, BaseGenes.HAIR_DARK, "hair_dark", EditorScreen::percent);
		y = gene(x2, y, col, BaseGenes.HAIR_RED, "hair_red", EditorScreen::percent);
		y = gene(x2, y, col, BaseGenes.EYE_HUE, "eye_hue", EditorScreen::percent);
		y = gene(x2, y, col, BaseGenes.EYE_SHADE, "eye_shade", EditorScreen::percent);
		y = layer(x2, y, col, LayerLibrary.HAIR, "hair", hair, v -> hair = v, true);
		y = layer(x2, y, col, LayerLibrary.FACIAL_HAIR, "facial_hair", facialHair, v -> facialHair = v, true);
		layer(x2, y, col, LayerLibrary.OUTFIT, "outfit", outfit, v -> outfit = v, false);

		addRenderableWidget(Button.builder(Component.translatable("hearthborn.editor.options"),
				b -> minecraft.gui.setScreen(new OptionsScreen(this))).bounds(width - 66, 6, 60, 20).build());

		int bottom = height - 28;
		addRenderableWidget(CycleButton.onOffBuilder(mojangSkin)
				.create(x1, bottom, col, 20, Component.translatable("hearthborn.editor.mojang_skin"), (b, v) -> {
					mojangSkin = v;
					updateDraft();
				}));
		int half = (col - 4) / 2;
		addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
				.bounds(x2, bottom, half, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("hearthborn.editor.save"), b -> {
			ClientPlayNetworking.send(new HbNetwork.SaveCharacter(appearance(), Map.copyOf(genes), race));
			onClose();
		}).bounds(x2 + half + 4, bottom, col - half - 4, 20).build());
	}

	/**
	 * Le curseur d'un gène, borné par la race et les contraintes : le curseur parcourt l'intervalle permis. Rien si le
	 * gène est fixé par la race.
	 */
	private int gene(int x, int y, int w, String gene, String key, DoubleFunction<Component> format) {
		Genome base = base();
		if (!RaceRules.editable(base, gene, RaceStore.CLIENT)) {
			return y;
		}
		Race.Range range = RaceRules.bounds(base, gene, RaceStore.CLIENT);
		double span = range.max() - range.min();
		double position = span <= 0 ? 0 : (range.clamp(genes.get(gene)) - range.min()) / span;
		return slider(x, y, w, key, position, p -> genes.put(gene, range.rescale(p)), p -> format.apply(range.rescale(p)));
	}

	/** Le nom d'une race : traduit si possible ({@code race.<namespace>.<nom>}), sinon son nom. */
	private static Component raceName(String id) {
		String key = "race." + id.replace(':', '.');
		String fallback = id.substring(id.indexOf(':') + 1).replace('_', ' ');
		return Component.translatableWithFallback(key, fallback);
	}

	private int slider(int x, int y, int w, String key, double value, DoubleConsumer set, DoubleFunction<Component> format) {
		addRenderableWidget(new Slider(x, y, w, Component.translatable("hearthborn.editor." + key), value, set, format));
		return y + ROW;
	}

	private int layer(int x, int y, int w, String kind, String key, String current, java.util.function.Consumer<String> set,
			boolean allowNone) {
		List<String> options = new ArrayList<>();
		if (allowNone) {
			options.add("");
		}
		options.addAll(LayerLibrary.ids(kind));
		if (!options.contains(current)) {
			options.add(current);
		}
		if (options.isEmpty()) {
			return y;
		}
		addRenderableWidget(CycleButton.builder(EditorScreen::layerName, current)
				.withValues(options)
				.create(x, y, w, 20, Component.translatable("hearthborn.editor." + key), (b, v) -> {
					set.accept(v);
					updateDraft();
				}));
		return y + ROW;
	}

	/** Le nom d'une couche : traduit si une traduction existe ({@code layer.<namespace>.<nom>}), sinon son nom. */
	private static Component layerName(String id) {
		if (id.isEmpty()) {
			return Component.translatable("hearthborn.layer.none");
		}
		String key = "layer." + id.replace(':', '.');
		String fallback = id.substring(id.indexOf(':') + 1).replace('_', ' ');
		return Component.translatableWithFallback(key, fallback);
	}

	private static Component percent(double v) {
		return Component.literal(Math.round(v * 100) + " %");
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		graphics.centeredText(font, title, width / 2, 12, 0xFFFFE0A0);
		int pw = previewWidth();
		graphics.fill(6, TOP - 4, pw + 4, height - 34, 0x80000000);
		if (minecraft.player != null) {
			double scale = Phenotype.of(genome()).scale();
			int size = (int) (Math.min(pw * 0.5, (height - 34 - TOP) * 0.32) * scale / Phenotype.MAX_SCALE);
			InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, 8, TOP, pw + 2, height - 36, size, 0.0625f,
					mouseX, mouseY, minecraft.player);
		}
	}

	@Override
	public void removed() {
		HumanLook.setDraft(null);
		super.removed();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private final class Slider extends AbstractSliderButton {
		private final Component label;
		private final DoubleConsumer set;
		private final DoubleFunction<Component> format;

		Slider(int x, int y, int w, Component label, double value, DoubleConsumer set, DoubleFunction<Component> format) {
			super(x, y, w, 20, Component.empty(), value);
			this.label = label;
			this.set = set;
			this.format = format;
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			setMessage(label.copy().append(": ").append(format.apply(value)));
		}

		@Override
		protected void applyValue() {
			set.accept(value);
			updateDraft();
		}
	}
}
