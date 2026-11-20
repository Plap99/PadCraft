package com.padcraft.input;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.EnumMap;
import java.util.Locale;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** Compact controller configuration split into action and stick pages. */
public final class GamepadConfigScreen extends Screen {
	private static final Identifier LOGO = Identifier.fromNamespaceAndPath("padcraft", "padcraft.png");
	private final Screen parent;
	private final EnumMap<GamepadAction, Button> bindingButtons = new EnumMap<>(GamepadAction.class);
	private final EnumMap<GamepadAction, Button> extraKeyButtons = new EnumMap<>(GamepadAction.class);
	private final EnumMap<GamepadInventoryAction, Button> inventoryBindingButtons = new EnumMap<>(GamepadInventoryAction.class);
	private GamepadAction listeningAction;
	private GamepadInventoryAction listeningInventoryAction;
	private GamepadState previousState;
	private GamepadState currentState;
	private int selectedTab;
	private int actionPage;
	private GamepadAction selectingExtraKey;
	private int keyboardPage;
	private int captureArmingTicks;
	private SensitivitySlider sensitivitySlider;
	private DeadzoneSlider leftDeadzoneSlider;
	private DeadzoneSlider rightDeadzoneSlider;

	public GamepadConfigScreen(Screen parent, GamepadState currentState) {
		super(Component.literal("Configuración del mando"));
		this.parent = parent;
		this.previousState = currentState;
		this.currentState = currentState;
	}

	@Override
	protected void init() {
		GamepadConfig config = GamepadConfig.INSTANCE;
		config.load(minecraft);
		bindingButtons.clear();
		extraKeyButtons.clear();
		inventoryBindingButtons.clear();
		if (selectingExtraKey != null) {
			initKeyboardSelector(config);
			return;
		}
		int buttonHeight = layoutHeight(18);
		int margin = 10;
		int tabGap = 4;
		int tabWidth = Math.min(150, (width - margin * 2 - tabGap * 2) / 3);
		int tabsWidth = tabWidth * 3 + tabGap * 2;
		int tabsX = (width - tabsWidth) / 2;
		addRenderableWidget(Button.builder(Component.literal("Acciones"), button -> { selectedTab = 0; rebuildWidgets(); })
				.bounds(tabsX, y(31), tabWidth, buttonHeight).build());
		addRenderableWidget(Button.builder(Component.literal("Palancas"), button -> { selectedTab = 1; rebuildWidgets(); })
				.bounds(tabsX + tabWidth + tabGap, y(31), tabWidth, buttonHeight).build());
		addRenderableWidget(Button.builder(Component.literal("Inventario"), button -> { selectedTab = 2; rebuildWidgets(); })
				.bounds(tabsX + (tabWidth + tabGap) * 2, y(31), tabWidth, buttonHeight).build());

		if (selectedTab == 1) {
			int sliderWidth = Math.min(300, width - 30);
			int sliderX = width / 2 - sliderWidth / 2;
			sensitivitySlider = new SensitivitySlider(sliderX, y(64), sliderWidth, buttonHeight, config);
			leftDeadzoneSlider = new DeadzoneSlider(sliderX, y(100), sliderWidth, buttonHeight, config, true);
			rightDeadzoneSlider = new DeadzoneSlider(sliderX, y(136), sliderWidth, buttonHeight, config, false);
			addRenderableWidget(sensitivitySlider);
			addRenderableWidget(leftDeadzoneSlider);
			addRenderableWidget(rightDeadzoneSlider);
			int toggleWidth = Math.min(144, (width - 34) / 2);
			int leftToggleX = width / 2 - toggleWidth - 4;
			int rightToggleX = width / 2 + 4;
			addInvertToggle(config, "Movimiento X", leftToggleX, y(166), toggleWidth, buttonHeight);
			addInvertToggle(config, "Movimiento Y", rightToggleX, y(166), toggleWidth, buttonHeight);
			addInvertToggle(config, "Cámara X", leftToggleX, y(198), toggleWidth, buttonHeight);
			addInvertToggle(config, "Cámara Y", rightToggleX, y(198), toggleWidth, buttonHeight);
		} else if (selectedTab == 2) {
			int gap = 8;
			int columnWidth = (width - margin * 2 - gap) / 2;
			int labelWidth = Math.min(190, columnWidth / 2);
			int clearWidth = 21;
			GamepadInventoryAction[] actions = GamepadInventoryAction.values();
			for (int i = 0; i < actions.length; i++) {
				GamepadInventoryAction action = actions[i];
				int column = i / 3;
				int row = i % 3;
				int columnX = margin + column * (columnWidth + gap);
				int y = y(76 + row * 34);
				int bindingX = columnX + labelWidth + 3;
				int clearX = columnX + columnWidth - clearWidth;
				Button binding = Button.builder(inventoryBindingLabel(action), button -> {
					listeningInventoryAction = action;
					captureArmingTicks = 1;
					refreshBindingLabels();
				}).bounds(bindingX, y, clearX - bindingX - clearWidth - 3, buttonHeight).build();
				Button clear = Button.builder(Component.literal("×"), button -> {
					config.setInventoryBinding(action, GamepadButton.UNBOUND);
					listeningInventoryAction = null;
					refreshBindingLabels();
				}).bounds(clearX, y, clearWidth, buttonHeight).build();
				inventoryBindingButtons.put(action, binding);
				addRenderableWidget(binding);
				addRenderableWidget(clear);
			}
		} else {
			GamepadAction[] actions = GamepadAction.values();
			int pageStart = actionPage * 7;
			int pageEnd = Math.min(actions.length, pageStart + 7);
			int gap = 8;
			int columnWidth = (width - margin * 2 - gap) / 2;
			int labelWidth = Math.min(72, columnWidth / 3);
			int clearWidth = 21;
			for (int i = pageStart; i < pageEnd; i++) {
				GamepadAction action = actions[i];
				int localIndex = i - pageStart;
				int column = localIndex / 4;
				int row = localIndex % 4;
				int columnX = margin + column * (columnWidth + gap);
				int y = y(76 + row * 26);
				boolean extra = action == GamepadAction.EXTRA_1 || action == GamepadAction.EXTRA_2;
				int extraWidth = extra ? 42 : 0;
				int bindingX = columnX + labelWidth + 3;
				int clearX = columnX + columnWidth - clearWidth;
				int bindingWidth = clearX - bindingX - extraWidth - (extra ? 5 : 3);
				Button binding = Button.builder(bindingLabel(action), button -> {
					listeningAction = action;
					captureArmingTicks = 1;
					refreshBindingLabels();
				}).bounds(bindingX, y, bindingWidth, buttonHeight).build();
				Button clear = Button.builder(Component.literal("×"), button -> {
					config.setBinding(action, GamepadButton.UNBOUND);
					listeningAction = null;
					refreshBindingLabels();
				}).bounds(clearX, y, clearWidth, buttonHeight).build();
				bindingButtons.put(action, binding);
				addRenderableWidget(binding);
				addRenderableWidget(clear);
				if (extra) {
					Button key = Button.builder(Component.literal(extraKeyLabel(action)), button -> {
						selectingExtraKey = action;
						keyboardPage = 0;
						rebuildWidgets();
					}).bounds(clearX - extraWidth - 3, y, extraWidth, buttonHeight).build();
					extraKeyButtons.put(action, key);
					addRenderableWidget(key);
				}
			}
			addRenderableWidget(Button.builder(Component.literal("◀"), button -> { actionPage = Math.max(0, actionPage - 1); rebuildWidgets(); })
					.bounds(width / 2 - 64, y(198), 30, buttonHeight).build());
			addRenderableWidget(Button.builder(Component.literal("▶"), button -> { actionPage = Math.min(1, actionPage + 1); rebuildWidgets(); })
					.bounds(width / 2 + 34, y(198), 30, buttonHeight).build());
		}

		int buttonWidth = Math.min(170, (width - margin * 3) / 2);
		int buttonGap = 8;
		int leftX = width / 2 - buttonWidth - buttonGap / 2;
		int bottomY = y(225);
		addRenderableWidget(Button.builder(Component.literal("Restablecer"), button -> {
			config.reset(minecraft);
			listeningAction = null;
			listeningInventoryAction = null;
			rebuildWidgets();
		}).bounds(leftX, bottomY, buttonWidth, buttonHeight).build());
		addRenderableWidget(Button.builder(Component.literal("Listo"), button -> onClose())
				.bounds(width / 2 + buttonGap / 2, bottomY, buttonWidth, buttonHeight).build());
	}

	private void addInvertToggle(GamepadConfig config, String label, int x, int y, int width, int height) {
		addRenderableWidget(Button.builder(invertLabel(label, enabledState(config, label)), button -> {
			boolean next = !enabledState(config, label);
			if (label.equals("Movimiento X")) config.setInvertLeftX(next);
			else if (label.equals("Movimiento Y")) config.setInvertLeftY(next);
			else if (label.equals("Cámara X")) config.setInvertX(next);
			else config.setInvertY(next);
			button.setMessage(invertLabel(label, next));
		}).bounds(x, y, width, height).build());
	}

	private static boolean enabledState(GamepadConfig config, String label) {
		return switch (label) {
			case "Movimiento X" -> config.invertLeftX();
			case "Movimiento Y" -> config.invertLeftY();
			case "Cámara X" -> config.invertX();
			default -> config.invertY();
		};
	}

	private void initKeyboardSelector(GamepadConfig config) {
		List<Integer> keys = keyboardKeys();
		int columns = 7;
		int rows = 6;
		int perPage = columns * rows;
		int pages = (keys.size() + perPage - 1) / perPage;
		keyboardPage = Math.max(0, Math.min(keyboardPage, pages - 1));
		int margin = 10;
		int gap = 3;
		int buttonWidth = (width - margin * 2 - gap * (columns - 1)) / columns;
		int start = keyboardPage * perPage;
		for (int i = start; i < Math.min(keys.size(), start + perPage); i++) {
			int code = keys.get(i);
			InputConstants.Key key = InputConstants.Type.KEYBOARD.getOrCreate(code);
			String label = GamepadConfig.keyLabel(code);
			boolean occupied = false;
			for (var mapping : minecraft.options.keyMappings) {
				if (mapping.getDefaultKey().equals(key)) { occupied = true; break; }
			}
			boolean usedByOtherExtra = (selectingExtraKey != GamepadAction.EXTRA_1 && config.extraKey(GamepadAction.EXTRA_1) == code)
					|| (selectingExtraKey != GamepadAction.EXTRA_2 && config.extraKey(GamepadAction.EXTRA_2) == code);
			if (occupied) label += " •";
			if (usedByOtherExtra) label += " ◆";
			int local = i - start;
			int x = margin + (local % columns) * (buttonWidth + gap);
			int y = y(50 + (local / columns) * 20);
			addRenderableWidget(Button.builder(Component.literal(label), button -> {
				config.setExtraKey(selectingExtraKey, code);
				selectingExtraKey = null;
				rebuildWidgets();
			}).bounds(x, y, buttonWidth, layoutHeight(18)).build());
		}
		int controlY = y(198);
		addRenderableWidget(Button.builder(Component.literal("◀"), button -> { keyboardPage = Math.max(0, keyboardPage - 1); rebuildWidgets(); })
				.bounds(width / 2 - 68, controlY, 32, layoutHeight(18)).build());
		addRenderableWidget(Button.builder(Component.literal("▶"), button -> { keyboardPage = Math.min(pages - 1, keyboardPage + 1); rebuildWidgets(); })
				.bounds(width / 2 + 36, controlY, 32, layoutHeight(18)).build());
		addRenderableWidget(Button.builder(Component.literal("Volver"), button -> { selectingExtraKey = null; rebuildWidgets(); })
				.bounds(width / 2 - 82, y(222), 164, layoutHeight(18)).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		int logoSize = Math.max(18, Math.round(30 * layoutScale()));
		int logoX = 12;
		var pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(logoX, y(1));
		pose.scale(logoSize / 256.0f, logoSize / 256.0f);
		graphics.blit(RenderPipelines.GUI_TEXTURED, LOGO, 0, 0, 0.0f, 0.0f, 256, 256, 256, 256);
		pose.popMatrix();
		drawCenteredSmall(graphics, title.getString(), width / 2, y(3), 0xFFFFFFFF, 1.0f);
		String status = listeningAction != null || listeningInventoryAction != null ? "Pulsa un botón del mando para asignarlo"
				: currentState != null && currentState.connected() ? "Mando " + currentState.family().label() + ": " + currentState.name()
				: "Mando no detectado";
		drawCenteredSmall(graphics, status, width / 2, y(19), 0xFFA0A0A0, 0.9f);
		if (selectingExtraKey != null) {
			List<Integer> keys = keyboardKeys();
			int pages = (keys.size() + 41) / 42;
			drawCenteredSmall(graphics, "Elige una tecla para " + selectingExtraKey.label(), width / 2, y(35), 0xFFFFFFFF, 0.9f);
			drawCenteredSmall(graphics, "• ocupada en Minecraft/mods · ◆ usada por la otra acción extra", width / 2, y(182), 0xFFB0B0B0, 0.85f);
			drawCenteredSmall(graphics, "Página " + (keyboardPage + 1) + " / " + pages, width / 2, y(203), 0xFFFFFFFF, 1.0f);
			return;
		}
		if (selectedTab == 1) {
			drawCenteredSmall(graphics, "Sensibilidad de cámara", width / 2, y(53), 0xFFFFFFFF, 0.9f);
			drawCenteredSmall(graphics, "Punto muerto · movimiento (stick izquierdo)", width / 2, y(89), 0xFFFFFFFF, 0.9f);
			drawCenteredSmall(graphics, "Punto muerto · cámara (stick derecho)", width / 2, y(125), 0xFFFFFFFF, 0.9f);
			drawCenteredSmall(graphics, "Movimiento (palanca izquierda)", width / 2, y(155), 0xFFFFFFFF, 0.9f);
			drawCenteredSmall(graphics, "Cámara (derecha)", width / 2, y(187), 0xFFFFFFFF, 0.9f);
		} else if (selectedTab == 2) {
			GamepadInventoryAction[] actions = GamepadInventoryAction.values();
			int margin = 10;
			int gap = 8;
			int columnWidth = (width - margin * 2 - gap) / 2;
			for (int i = 0; i < actions.length; i++) {
				GamepadInventoryAction action = actions[i];
				int columnX = margin + (i / 3) * (columnWidth + gap);
				int y = y(82 + (i % 3) * 34);
				drawSmallText(graphics, action.label(), columnX, y, 0xFFFFFFFF, 0.76f);
			}
			drawSmallText(graphics, "Transferir stack = Shift + clic · soltar stack completo = Ctrl + Q.", 10, y(186), 0xFFB0B0B0, 0.85f);
		} else {
			drawSmallText(graphics, "Asignar: pulsa el botón grande y luego el mando.", 10, y(51), 0xFFB0B0B0, 0.9f);
			drawSmallText(graphics, "Sticks: cursor · cruceta: foco · A: clic · B: volver.", 10, y(61), 0xFFB0B0B0, 0.9f);
			GamepadAction[] actions = GamepadAction.values();
			int margin = 10;
			int gap = 8;
			int columnWidth = (width - margin * 2 - gap) / 2;
			int pageStart = actionPage * 7;
			for (int i = pageStart; i < Math.min(actions.length, pageStart + 7); i++) {
				GamepadAction action = actions[i];
				int local = i - pageStart;
				int columnX = margin + (local / 4) * (columnWidth + gap);
				int y = y(82 + (local % 4) * 26);
				drawSmallText(graphics, action.label(), columnX, y, 0xFFFFFFFF, 0.9f);
			}
			drawSmallText(graphics, "Extra: botón grande = mando · pequeño = tecla de teclado.", 10, y(186), 0xFFB0B0B0, 0.85f);
			drawCenteredSmall(graphics, (actionPage + 1) + " / 2", width / 2, y(203), 0xFFFFFFFF, 1.0f);
		}
	}

	private void drawCenteredSmall(GuiGraphicsExtractor graphics, String text, int centerX, int y, int color, float scale) {
		int x = centerX - Math.round(font.width(text) * scale * layoutScale() / 2.0f);
		drawSmallText(graphics, text, x, y, color, scale);
	}

	private void drawSmallText(GuiGraphicsExtractor graphics, String text, int x, int y, int color, float scale) {
		var pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		float adjustedScale = scale * layoutScale();
		pose.scale(adjustedScale, adjustedScale);
		graphics.text(font, text, 0, 0, color);
		pose.popMatrix();
	}

	public void handleControllerState(GamepadState state) {
		currentState = state;
		refreshBindingLabels();
		if (captureArmingTicks > 0) {
			captureArmingTicks--;
			previousState = state;
			return;
		}
		if ((listeningAction != null || listeningInventoryAction != null) && state != null && state.connected()) {
			for (GamepadButton button : GamepadButton.values()) {
				if (button == GamepadButton.UNBOUND) continue;
				if (button.isPressed(state) && (previousState == null || !button.isPressed(previousState))) {
					if (listeningAction != null) {
						GamepadConfig.INSTANCE.setBinding(listeningAction, button);
						listeningAction = null;
					} else {
						GamepadConfig.INSTANCE.setInventoryBinding(listeningInventoryAction, button);
						listeningInventoryAction = null;
					}
					refreshBindingLabels();
					break;
				}
			}
		}
		previousState = state;
	}

	public boolean isCapturingBinding() { return listeningAction != null || listeningInventoryAction != null; }

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == InputConstants.KEY_ESCAPE && selectingExtraKey != null) {
			selectingExtraKey = null;
			rebuildWidgets();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		GamepadConfig.INSTANCE.save();
		minecraft.gui.setScreen(parent);
	}

	private Component bindingLabel(GamepadAction action) {
		if (action == listeningAction) return Component.literal("Pulsa botón…");
		GamepadFamily family = currentState == null ? GamepadFamily.GENERIC : currentState.family();
		return Component.literal(GamepadConfig.INSTANCE.binding(action).label(family));
	}
	private Component inventoryBindingLabel(GamepadInventoryAction action) {
		if (action == listeningInventoryAction) return Component.literal("Pulsa botón…");
		GamepadFamily family = currentState == null ? GamepadFamily.GENERIC : currentState.family();
		return Component.literal(GamepadConfig.INSTANCE.inventoryBinding(action).label(family));
	}
	private static Component invertLabel(String label, boolean enabled) {
		return Component.literal(label + ": " + (enabled ? "Sí" : "No"));
	}
	private String extraKeyLabel(GamepadAction action) { return GamepadConfig.INSTANCE.extraKeyLabel(action); }
	private void refreshBindingLabels() {
		for (GamepadAction action : GamepadAction.values()) {
			Button button = bindingButtons.get(action);
			if (button != null) button.setMessage(bindingLabel(action));
		}
		for (GamepadInventoryAction action : GamepadInventoryAction.values()) {
			Button button = inventoryBindingButtons.get(action);
			if (button != null) button.setMessage(inventoryBindingLabel(action));
		}
	}
	private float layoutScale() { return Math.min(1.0f, Math.max(0.62f, (height - 8.0f) / 248.0f)); }
	private int top() { return Math.max(2, Math.round((height - 248.0f * layoutScale()) / 2.0f)); }
	private int y(int designOffset) { return top() + Math.round(designOffset * layoutScale()); }
	private int layoutHeight(int designHeight) { return Math.max(12, Math.round(designHeight * layoutScale())); }
	private static List<Integer> keyboardKeys() {
		LinkedHashSet<Integer> keys = new LinkedHashSet<>();
		for (int code = 65; code <= 90; code++) keys.add(code);
		for (int code = 48; code <= 57; code++) keys.add(code);
		keys.add(32);
		for (int code = 256; code <= 269; code++) keys.add(code);
		for (int code = 280; code <= 284; code++) keys.add(code);
		for (int code = 290; code <= 314; code++) keys.add(code);
		for (int code = 320; code <= 336; code++) keys.add(code);
		for (int code = 340; code <= 348; code++) keys.add(code);
		return new ArrayList<>(keys);
	}

	private static final class SensitivitySlider extends AbstractSliderButton {
		private final GamepadConfig config;
		private SensitivitySlider(int x, int y, int width, int height, GamepadConfig config) {
			super(x, y, width, height, Component.empty(), (config.sensitivity() - GamepadConfig.MIN_SENSITIVITY) / (GamepadConfig.MAX_SENSITIVITY - GamepadConfig.MIN_SENSITIVITY));
			this.config = config; updateMessage();
		}
		@Override protected void updateMessage() { setMessage(Component.literal(String.format(Locale.ROOT, "Sensibilidad %.1f / 100", config.sensitivity()))); }
		@Override protected void applyValue() { config.setSensitivity((float) (GamepadConfig.MIN_SENSITIVITY + value * (GamepadConfig.MAX_SENSITIVITY - GamepadConfig.MIN_SENSITIVITY))); }
	}

	private static final class DeadzoneSlider extends AbstractSliderButton {
		private final GamepadConfig config;
		private final boolean left;
		private DeadzoneSlider(int x, int y, int width, int height, GamepadConfig config, boolean left) {
			super(x, y, width, height, Component.empty(), (left ? config.leftDeadzone() : config.rightDeadzone()) / 0.50);
			this.config = config; this.left = left; updateMessage();
		}
		@Override protected void updateMessage() {
			float deadzone = left ? config.leftDeadzone() : config.rightDeadzone();
			setMessage(Component.literal(String.format(Locale.ROOT, "%.0f%%", deadzone * 100)));
		}
		@Override protected void applyValue() { if (left) config.setLeftDeadzone((float) value * 0.50f); else config.setRightDeadzone((float) value * 0.50f); }
	}
}
