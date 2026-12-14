package com.ajustor.hearthborn.client.screen;

import com.ajustor.hearthborn.appearance.HairCut;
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
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;

/**
 * L'éditeur de personnage, centré : le joueur tel qu'il sera (immobile ; on le tourne en le faisant glisser, ou par les
 * flèches), puis le corps (sexe, taille, corpulence, épaules, hanches, poitrine, peau, visage, marques, accessoire), et
 * les teintes et les couches (cheveux, teinture, yeux, coupe, pilosité, tenue et sa couleur). Rien n'est envoyé avant
 * « Valider » : l'aperçu montre un brouillon.
 */
public class EditorScreen extends Screen {
	private static final int TOP = 32;
	/** Une rangée : 22 pixels si l'écran est assez haut, moins sinon (au plus serré, 16). */
	private int row = 22;
	/** L'angle de l'aperçu (0 : de face) ; le glisser ou les flèches le changent. */
	private float yaw;
	private boolean turning;
	/** Le bloc centré : aperçu à gauche, puis les deux colonnes. */
	private int left;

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
	private String accessory;
	private String marks;
	private int hairDye;
	private int outfitColor;
	private boolean mojangSkin;
	/** Chez le barbier (les ciseaux) : la coupe, ses réglages, la teinture et la pilosité seulement. */
	private final boolean barber;

	public EditorScreen() {
		this(false);
	}

	public EditorScreen(boolean barber) {
		super(Component.translatable(barber ? "screen.hearthborn.barber" : "screen.hearthborn.editor"));
		this.barber = barber;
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
		accessory = a.accessory();
		marks = a.marks();
		hairDye = a.hairDye();
		outfitColor = a.outfitColor();
		mojangSkin = a.mojangSkin();
		updateDraft();
	}

	private Appearance appearance() {
		return new Appearance(sex, shoulders, hips, chest, hair, facialHair, outfit, mojangSkin, true, accessory, marks,
				hairDye, outfitColor);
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
		if (barber) {
			return Math.max(120, Math.min(200, width - previewWidth() - 30));
		}
		return Math.max(100, Math.min(160, (width - previewWidth() - 30) / 2));
	}

	/** La hauteur d'un bouton : 20, moins si les rangées sont serrées. */
	private int buttonHeight() {
		return Math.min(20, row - 2);
	}

	private boolean inPreview(double x, double y) {
		return x >= left && x < left + previewWidth() + 4 && y >= TOP - 4 && y < height - 34;
	}

	@Override
	protected void init() {
		if (barber) {
			initBarber();
			return;
		}
		int col = columnWidth();
		int pw = previewWidth();
		left = Math.max(6, (width - (pw + 10 + col + 6 + col)) / 2);
		int x1 = left + pw + 10;
		int x2 = x1 + col + 6;
		// Assez de place pour la plus longue colonne (11 rangées avec la race), au-dessus des boutons du bas.
		row = Math.clamp((height - TOP - 34) / 11, 16, 22);
		int bh = buttonHeight();
		int y = TOP;

		addRenderableWidget(CycleButton.builder((Sex s) -> Component.translatable("hearthborn.sex." + s.id()), sex)
				.withValues(List.of(Sex.values()))
				.create(x1, y, col, bh, Component.translatable("hearthborn.editor.sex"), (b, v) -> {
					sex = v;
					updateDraft();
				}));
		y += row;
		y = gene(x1, y, col, BaseGenes.HEIGHT, "height",
				v -> Component.literal(Math.round((Phenotype.MIN_SCALE + (Phenotype.MAX_SCALE - Phenotype.MIN_SCALE) * v) * 100) + " %"));
		y = gene(x1, y, col, BaseGenes.BUILD, "build", EditorScreen::percent);
		y = slider(x1, y, col, "shoulders", shoulders, v -> shoulders = v, EditorScreen::percent);
		y = slider(x1, y, col, "hips", hips, v -> hips = v, EditorScreen::percent);
		y = slider(x1, y, col, "chest", chest, v -> chest = v, EditorScreen::percent);
		y = gene(x1, y, col, BaseGenes.MELANIN, "skin", EditorScreen::percent);
		y = gene(x1, y, col, BaseGenes.FACE, "face",
				v -> Component.literal(String.valueOf(1 + Math.min(Phenotype.FACES - 1, (int) (v * Phenotype.FACES)))));
		y = layer(x1, y, col, LayerLibrary.MARKS, "marks", marks, v -> marks = v, true);
		layer(x1, y, col, LayerLibrary.ACCESSORY, "accessory", accessory, v -> accessory = v, true);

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
					.create(x2, y, col, bh, Component.translatable("hearthborn.editor.race"), (b, v) -> {
						race = v;
						resetGenes();
						updateDraft();
						rebuildWidgets();
					}));
			y += row;
		}
		y = gene(x2, y, col, BaseGenes.HAIR_DARK, "hair_dark", EditorScreen::percent);
		y = gene(x2, y, col, BaseGenes.HAIR_RED, "hair_red", EditorScreen::percent);
		y = gene(x2, y, col, BaseGenes.EYE_HUE, "eye_hue", EditorScreen::percent);
		y = gene(x2, y, col, BaseGenes.EYE_SHADE, "eye_shade", EditorScreen::percent);
		y = layer(x2, y, col, LayerLibrary.HAIR, "hair", hair, v -> hair = v, true);
		y = color(x2, y, col, "hair_dye", "natural", hairDye, v -> hairDye = v);
		y = layer(x2, y, col, LayerLibrary.FACIAL_HAIR, "facial_hair", facialHair, v -> facialHair = v, true);
		y = layer(x2, y, col, LayerLibrary.OUTFIT, "outfit", outfit, v -> outfit = v, false);
		color(x2, y, col, "outfit_color", "original", outfitColor, v -> outfitColor = v);

		addRenderableWidget(Button.builder(Component.translatable("hearthborn.editor.options"),
				b -> minecraft.gui.setScreen(new OptionsScreen(this))).bounds(width - 66, 6, 60, 20).build());

		int bottom = height - 28;
		turnButtons(bottom);
		addRenderableWidget(CycleButton.onOffBuilder(mojangSkin)
				.create(x1, bottom, col, 20, Component.translatable("hearthborn.editor.mojang_skin"), (b, v) -> {
					mojangSkin = v;
					updateDraft();
				}));
		saveButtons(x2, bottom, col);
	}

	/**
	 * Chez le barbier : l'aperçu, et une colonne — la coupe (les préréglages, ou celle qu'on fait), ses cinq réglages, la
	 * teinture, la pilosité. Changer un réglage fait de la coupe une coupe à soi ({@link HairCut#id()}).
	 */
	private void initBarber() {
		int col = columnWidth();
		int pw = previewWidth();
		left = Math.max(6, (width - (pw + 10 + col)) / 2);
		int x = left + pw + 10;
		row = Math.clamp((height - TOP - 34) / 9, 16, 22);
		int bh = buttonHeight();
		int y = TOP;
		y = layer(x, y, col, LayerLibrary.HAIR, "hair", hair, v -> {
			hair = v;
			rebuildWidgets();
		}, true);
		HairCut cut = HairCut.of(hair).orElse(HairCut.DEFAULT);
		y = setting(x, y, col, bh, "length", cut.length(), 5, v -> new HairCut(v, cut.fringe(), cut.volume(), cut.back(), cut.crest()));
		y = setting(x, y, col, bh, "fringe", cut.fringe(), 3, v -> new HairCut(cut.length(), v, cut.volume(), cut.back(), cut.crest()));
		y = setting(x, y, col, bh, "volume", cut.volume(), 3, v -> new HairCut(cut.length(), cut.fringe(), v, cut.back(), cut.crest()));
		y = setting(x, y, col, bh, "back", cut.back(), 4, v -> new HairCut(cut.length(), cut.fringe(), cut.volume(), v, cut.crest()));
		addRenderableWidget(CycleButton.onOffBuilder(cut.crest())
				.create(x, y, col, bh, Component.translatable("hearthborn.barber.crest"), (b, v) -> {
					hair = new HairCut(cut.length(), cut.fringe(), cut.volume(), cut.back(), v).id();
					updateDraft();
					rebuildWidgets();
				}));
		y += row;
		y = color(x, y, col, "hair_dye", "natural", hairDye, v -> hairDye = v);
		layer(x, y, col, LayerLibrary.FACIAL_HAIR, "facial_hair", facialHair, v -> facialHair = v, true);
		int bottom = height - 28;
		turnButtons(bottom);
		saveButtons(x, bottom, col);
	}

	/** Un réglage de coupe : ses {@code count} valeurs ({@code hearthborn.barber.<key>.<n>}) ; en changer fait la coupe. */
	private int setting(int x, int y, int w, int h, String key, int current, int count,
			java.util.function.IntFunction<HairCut> with) {
		List<Integer> values = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			values.add(i);
		}
		addRenderableWidget(CycleButton.builder((Integer v) -> Component.translatable("hearthborn.barber." + key + "." + v), current)
				.withValues(values)
				.create(x, y, w, h, Component.translatable("hearthborn.barber." + key), (b, v) -> {
					hair = with.apply(v).id();
					updateDraft();
					rebuildWidgets();
				}));
		return y + row;
	}

	/** Sous l'aperçu : tourner à gauche, de face, tourner à droite. */
	private void turnButtons(int bottom) {
		int pw = previewWidth();
		int third = (pw + 4 - 4) / 3;
		addRenderableWidget(Button.builder(Component.literal("◀"), b -> yaw -= 45)
				.tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("hearthborn.editor.turn_left")))
				.bounds(left, bottom, third, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("hearthborn.editor.front"), b -> yaw = 0)
				.bounds(left + third + 2, bottom, third, 20).build());
		addRenderableWidget(Button.builder(Component.literal("▶"), b -> yaw += 45)
				.tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("hearthborn.editor.turn_right")))
				.bounds(left + 2 * (third + 2), bottom, pw + 4 - 2 * (third + 2), 20).build());
	}

	private void saveButtons(int x, int bottom, int col) {
		int half = (col - 4) / 2;
		addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
				.bounds(x, bottom, half, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("hearthborn.editor.save"), b -> {
			ClientPlayNetworking.send(new HbNetwork.SaveCharacter(appearance(), Map.copyOf(genes), race));
			onClose();
		}).bounds(x + half + 4, bottom, col - half - 4, 20).build());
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
		addRenderableWidget(new Slider(x, y, w, buttonHeight(), Component.translatable("hearthborn.editor." + key), value, set,
				format));
		return y + row;
	}

	/** Les couleurs proposées : celle d'origine, puis les seize teintures du jeu. */
	private static List<Integer> colors() {
		List<Integer> colors = new ArrayList<>();
		colors.add(Appearance.NATURAL);
		for (net.minecraft.world.item.DyeColor dye : net.minecraft.world.item.DyeColor.values()) {
			colors.add(dye.getTextureDiffuseColor() & 0xFFFFFF);
		}
		return colors;
	}

	private static Component colorName(int rgb, String natural) {
		if (rgb == Appearance.NATURAL) {
			return Component.translatable("hearthborn.editor.color." + natural);
		}
		for (net.minecraft.world.item.DyeColor dye : net.minecraft.world.item.DyeColor.values()) {
			if ((dye.getTextureDiffuseColor() & 0xFFFFFF) == rgb) {
				return Component.translatable("color.minecraft." + dye.getName()).withColor(rgb);
			}
		}
		return Component.literal(String.format("#%06X", rgb)).withColor(rgb);
	}

	/** Une teinture : celle d'origine ({@code natural}), ou l'une des seize couleurs du jeu. */
	private int color(int x, int y, int w, String key, String natural, int current, java.util.function.IntConsumer set) {
		List<Integer> options = colors();
		if (!options.contains(current)) {
			options.add(current);
		}
		addRenderableWidget(CycleButton.builder((Integer c) -> colorName(c, natural), current)
				.withValues(options)
				.create(x, y, w, buttonHeight(), Component.translatable("hearthborn.editor." + key), (b, v) -> {
					set.accept(v);
					updateDraft();
				}));
		return y + row;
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
				.create(x, y, w, buttonHeight(), Component.translatable("hearthborn.editor." + key), (b, v) -> {
					set.accept(v);
					updateDraft();
				}));
		return y + row;
	}

	/** Le nom d'une couche : traduit si une traduction existe ({@code layer.<namespace>.<nom>}), sinon son nom. */
	private static Component layerName(String id) {
		if (id.isEmpty()) {
			return Component.translatable("hearthborn.layer.none");
		}
		if (HairCut.custom(id)) {
			return Component.translatable("hearthborn.barber.custom");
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
		graphics.fill(left, TOP - 4, left + pw + 4, height - 34, 0x80000000);
		if (minecraft.player != null) {
			double scale = Phenotype.of(genome()).scale();
			int size = (int) (Math.min(pw * 0.5, (height - 34 - TOP) * 0.32) * scale / Phenotype.MAX_SCALE);
			entity(graphics, left + 2, TOP, left + pw + 2, height - 36, size, minecraft.player);
		}
	}

	/** Le joueur, immobile, tourné de {@link #yaw} (il ne suit pas la souris). */
	private void entity(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int size,
			net.minecraft.world.entity.LivingEntity entity) {
		var renderer = minecraft.getEntityRenderDispatcher().getRenderer(entity);
		net.minecraft.client.renderer.entity.state.EntityRenderState state = renderer.createRenderState(entity, 1.0F);
		state.shadowPieces.clear();
		state.outlineColor = 0;
		if (state instanceof net.minecraft.client.renderer.entity.state.LivingEntityRenderState living) {
			living.bodyRot = 180.0F + yaw;
			living.yRot = 0;
			living.xRot = 0;
			living.boundingBoxWidth = living.boundingBoxWidth / living.scale;
			living.boundingBoxHeight = living.boundingBoxHeight / living.scale;
			living.scale = 1.0F;
		}
		var rotation = new org.joml.Quaternionf().rotateZ((float) Math.PI);
		var translation = new org.joml.Vector3f(0.0F, state.boundingBoxHeight / 2.0F + 0.0625F, 0.0F);
		graphics.entity(state, size, translation, rotation, new org.joml.Quaternionf(), x0, y0, x1, y1);
	}

	@Override
	public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		if (event.button() == 0 && inPreview(event.x(), event.y())) {
			turning = true;
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dx, double dy) {
		if (turning) {
			yaw += (float) dx * 2.5F;
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
		turning = false;
		return super.mouseReleased(event);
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

		Slider(int x, int y, int w, int h, Component label, double value, DoubleConsumer set, DoubleFunction<Component> format) {
			super(x, y, w, h, Component.empty(), value);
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
