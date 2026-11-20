package com.padcraft.input;

import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Properties;

public final class GamepadConfig {
	public static final GamepadConfig INSTANCE = new GamepadConfig();
	public static final float MIN_SENSITIVITY = 1.0f;
	public static final float MAX_SENSITIVITY = 100.0f;
	private final EnumMap<GamepadAction, GamepadButton> bindings = new EnumMap<>(GamepadAction.class);
	private final EnumMap<GamepadInventoryAction, GamepadButton> inventoryBindings = new EnumMap<>(GamepadInventoryAction.class);
	private Path configFile;
	private boolean loaded;
	private float sensitivity = 10.0f;
	private float leftDeadzone = 0.18f;
	private float rightDeadzone = 0.12f;
	private int extraKey1 = InputConstants.KEY_M;
	private int extraKey2 = InputConstants.KEY_U;
	private boolean invertLeftX;
	private boolean invertLeftY;
	private boolean invertX;
	private boolean invertY;

	private GamepadConfig() {
		resetBindings();
		resetInventoryBindings();
	}

	public void load(Minecraft client) {
		if (loaded) return;
		loaded = true;
		configFile = client.gameDirectory.toPath().resolve("config").resolve("padcraft.properties");
		if (!Files.isRegularFile(configFile)) return;

		Properties properties = new Properties();
		try (InputStream input = Files.newInputStream(configFile)) {
			properties.load(input);
			int version = parseInt(properties.getProperty("configVersion"), 1);
			sensitivity = clamp(parseFloat(properties.getProperty("sensitivity"), sensitivity), MIN_SENSITIVITY, MAX_SENSITIVITY);
			leftDeadzone = clamp(parseFloat(properties.getProperty("leftDeadzone"), leftDeadzone), 0.0f, 0.50f);
			rightDeadzone = clamp(parseFloat(properties.getProperty("rightDeadzone"), rightDeadzone), 0.0f, 0.50f);
			extraKey1 = validKey(parseInt(properties.getProperty("extraKey.EXTRA_1"), extraKey1));
			extraKey2 = validKey(parseInt(properties.getProperty("extraKey.EXTRA_2"), extraKey2));
			invertLeftX = Boolean.parseBoolean(properties.getProperty("invertLeftX", "false"));
			invertLeftY = Boolean.parseBoolean(properties.getProperty("invertLeftY", "false"));
			invertX = Boolean.parseBoolean(properties.getProperty("invertRightX", properties.getProperty("invertX", "false")));
			invertY = Boolean.parseBoolean(properties.getProperty("invertRightY", properties.getProperty("invertY", "false")));
			for (GamepadAction action : GamepadAction.values()) {
				String value = properties.getProperty("binding." + action.name());
				if (value == null) continue;
				try {
					bindings.put(action, GamepadButton.valueOf(value));
				} catch (IllegalArgumentException ignored) {
					// Keep the default if an old or hand-edited config has an unknown binding.
				}
			}
			for (GamepadInventoryAction action : GamepadInventoryAction.values()) {
				String value = properties.getProperty("inventory." + action.name());
				if (value == null) continue;
				try {
					inventoryBindings.put(action, GamepadButton.valueOf(value));
				} catch (IllegalArgumentException ignored) {
					// Keep the default if an old or hand-edited config has an unknown binding.
				}
			}
			if (!properties.containsKey("binding.OPEN_OPTIONS")
					&& GamepadButton.START == bindings.get(GamepadAction.ESCAPE)) {
				bindings.put(GamepadAction.ESCAPE, GamepadButton.BACK);
			}
			if (version < 3 && GamepadButton.MISC1 == bindings.get(GamepadAction.SCREENSHOT)) {
				bindings.put(GamepadAction.SCREENSHOT, GamepadButton.RIGHT_STICK_CLICK);
			}
			if (version < 4) {
				if (!properties.containsKey("binding.PREVIOUS_SLOT")) {
					if (bindings.get(GamepadAction.SPRINT) == GamepadButton.LEFT_BUMPER) {
						bindings.put(GamepadAction.SPRINT, GamepadButton.LEFT_STICK_CLICK);
					}
					bindings.put(GamepadAction.PREVIOUS_SLOT, GamepadButton.LEFT_BUMPER);
				}
				if (bindings.get(GamepadAction.EXTRA_2) == GamepadButton.LEFT_STICK_CLICK) {
					bindings.put(GamepadAction.EXTRA_2, GamepadButton.MISC1);
				}
			}
		} catch (IOException exception) {
			System.err.println("Padcraft: no se pudo leer config/padcraft.properties: " + exception.getMessage());
		}
	}

	public GamepadButton binding(GamepadAction action) {
		return bindings.get(action);
	}

	public void setBinding(GamepadAction action, GamepadButton button) {
		bindings.put(action, button);
		save();
	}

	public GamepadButton inventoryBinding(GamepadInventoryAction action) {
		return inventoryBindings.get(action);
	}

	public void setInventoryBinding(GamepadInventoryAction action, GamepadButton button) {
		inventoryBindings.put(action, button);
		save();
	}

	public float sensitivity() {
		return sensitivity;
	}

	public float leftDeadzone() { return leftDeadzone; }
	public float rightDeadzone() { return rightDeadzone; }
	public void setLeftDeadzone(float value) { leftDeadzone = clamp(value, 0.0f, 0.50f); save(); }
	public void setRightDeadzone(float value) { rightDeadzone = clamp(value, 0.0f, 0.50f); save(); }
	public int extraKey(GamepadAction action) { return action == GamepadAction.EXTRA_1 ? extraKey1 : extraKey2; }
	public void setExtraKey(GamepadAction action, int key) {
		if (!isKeyboardKey(key)) return;
		if (action == GamepadAction.EXTRA_1) extraKey1 = key; else extraKey2 = key;
		save();
	}
	public String extraKeyLabel(GamepadAction action) { return keyLabel(extraKey(action)); }
	public static String keyLabel(int code) {
		if (code >= 65 && code <= 90 || code >= 48 && code <= 57) return Character.toString((char) code);
		if (code >= 33 && code <= 96) return Character.toString((char) code);
		if (code >= 290 && code <= 314) return "F" + (code - 289);
		if (code >= 320 && code <= 329) return "Num " + (code - 320);
		return switch (code) {
			case 32 -> "Espacio"; case 256 -> "Esc"; case 257 -> "Enter"; case 258 -> "Tab"; case 259 -> "Retroceso";
			case 260 -> "Insert"; case 261 -> "Supr"; case 262 -> "→"; case 263 -> "←";
			case 264 -> "↓"; case 265 -> "↑"; case 266 -> "RePág"; case 267 -> "AvPág";
			case 268 -> "Inicio"; case 269 -> "Fin"; case 280 -> "BloqMayús"; case 281 -> "BloqDespl";
			case 282 -> "BloqNum"; case 283 -> "ImprPant"; case 284 -> "Pausa";
			case 330 -> "Num ."; case 331 -> "Num /"; case 332 -> "Num *"; case 333 -> "Num -";
			case 334 -> "Num +"; case 335 -> "Num Enter"; case 336 -> "Num =";
			case 340 -> "Shift izq."; case 341 -> "Ctrl izq."; case 342 -> "Alt izq."; case 343 -> "Win izq.";
			case 344 -> "Shift der."; case 345 -> "Ctrl der."; case 346 -> "Alt der."; case 347 -> "Win der."; case 348 -> "Menú";
			default -> InputConstants.Type.KEYBOARD.getOrCreate(code).getDisplayName().getString();
		};
	}

	public void setSensitivity(float sensitivity) {
		this.sensitivity = clamp(sensitivity, MIN_SENSITIVITY, MAX_SENSITIVITY);
		save();
	}

	public boolean invertX() {
		return invertX;
	}

	public boolean invertLeftX() { return invertLeftX; }
	public boolean invertLeftY() { return invertLeftY; }
	public void setInvertLeftX(boolean value) { invertLeftX = value; save(); }
	public void setInvertLeftY(boolean value) { invertLeftY = value; save(); }

	public void setInvertX(boolean invertX) {
		this.invertX = invertX;
		save();
	}

	public boolean invertY() {
		return invertY;
	}

	public void setInvertY(boolean invertY) {
		this.invertY = invertY;
		save();
	}

	public void reset(Minecraft client) {
		if (!loaded) load(client);
		resetBindings();
		resetInventoryBindings();
		sensitivity = 10.0f;
		leftDeadzone = 0.18f;
		rightDeadzone = 0.12f;
		extraKey1 = InputConstants.KEY_M;
		extraKey2 = InputConstants.KEY_U;
		invertX = false;
		invertY = false;
		invertLeftX = false;
		invertLeftY = false;
		save();
	}

	private void resetBindings() {
		bindings.put(GamepadAction.JUMP, GamepadButton.SOUTH);
		bindings.put(GamepadAction.SNEAK, GamepadButton.EAST);
		bindings.put(GamepadAction.SPRINT, GamepadButton.LEFT_STICK_CLICK);
		bindings.put(GamepadAction.USE, GamepadButton.LEFT_TRIGGER);
		bindings.put(GamepadAction.ATTACK, GamepadButton.RIGHT_TRIGGER);
		bindings.put(GamepadAction.ESCAPE, GamepadButton.BACK);
		bindings.put(GamepadAction.OPEN_OPTIONS, GamepadButton.START);
		bindings.put(GamepadAction.SCREENSHOT, GamepadButton.RIGHT_STICK_CLICK);
		bindings.put(GamepadAction.OPEN_CONFIG, GamepadButton.GUIDE);
		bindings.put(GamepadAction.INVENTORY, GamepadButton.NORTH);
		bindings.put(GamepadAction.EXTRA_1, GamepadButton.WEST);
		bindings.put(GamepadAction.EXTRA_2, GamepadButton.MISC1);
		bindings.put(GamepadAction.PREVIOUS_SLOT, GamepadButton.LEFT_BUMPER);
		bindings.put(GamepadAction.NEXT_SLOT, GamepadButton.RIGHT_BUMPER);
	}

	private void resetInventoryBindings() {
		for (GamepadInventoryAction action : GamepadInventoryAction.values()) {
			inventoryBindings.put(action, action.defaultButton());
		}
	}

	public void save() {
		if (configFile == null) return;
		Properties properties = new Properties();
		properties.setProperty("configVersion", "6");
		properties.setProperty("sensitivity", Float.toString(sensitivity));
		properties.setProperty("leftDeadzone", Float.toString(leftDeadzone));
		properties.setProperty("rightDeadzone", Float.toString(rightDeadzone));
		properties.setProperty("extraKey.EXTRA_1", Integer.toString(extraKey1));
		properties.setProperty("extraKey.EXTRA_2", Integer.toString(extraKey2));
		properties.setProperty("invertLeftX", Boolean.toString(invertLeftX));
		properties.setProperty("invertLeftY", Boolean.toString(invertLeftY));
		properties.setProperty("invertRightX", Boolean.toString(invertX));
		properties.setProperty("invertRightY", Boolean.toString(invertY));
		for (GamepadAction action : GamepadAction.values()) {
			properties.setProperty("binding." + action.name(), bindings.get(action).name());
		}
		for (GamepadInventoryAction action : GamepadInventoryAction.values()) {
			properties.setProperty("inventory." + action.name(), inventoryBindings.get(action).name());
		}
		try {
			Files.createDirectories(configFile.getParent());
			try (OutputStream output = Files.newOutputStream(configFile)) {
				properties.store(output, "Padcraft controller settings");
			}
		} catch (IOException exception) {
			System.err.println("Padcraft: no se pudo guardar config/padcraft.properties: " + exception.getMessage());
		}
	}

	private static float parseFloat(String value, float fallback) {
		if (value == null) return fallback;
		try {
			return Float.parseFloat(value);
		} catch (NumberFormatException ignored) {
			return fallback;
		}
	}
	private static int parseInt(String value, int fallback) { try { return value == null ? fallback : Integer.parseInt(value); } catch (NumberFormatException ignored) { return fallback; } }
	private static int validKey(int key) { return isKeyboardKey(key) ? key : InputConstants.KEY_M; }
	private static boolean isKeyboardKey(int key) {
		return key >= 32 && key <= 96 || key >= 256 && key <= 269 || key >= 280 && key <= 284
				|| key >= 290 && key <= 314 || key >= 320 && key <= 336 || key >= 340 && key <= 348;
	}

	private static float clamp(float value, float min, float max) {
		return Math.max(min, Math.min(max, value));
	}
}
