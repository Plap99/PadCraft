package com.padcraft.input;

import org.lwjgl.sdl.SDLGamepad;
import org.lwjgl.sdl.SDLInit;
import org.lwjgl.sdl.SDLStdinc;

import java.nio.IntBuffer;

/** Reads the first available SDL-mapped gamepad without taking ownership of SDL's subsystem. */
public final class SdlGamepadReader implements AutoCloseable {
	private static final float AXIS_MAX = 32767.0f;
	private static final float TRIGGER_MAX = 32767.0f;
	private long gamepad;
	private String name = "";
	private int ticksUntilRescan;
	private boolean subsystemChecked;
	private boolean gamepadSubsystemReady;
	private boolean ownsGamepadSubsystem;

	public GamepadState poll() {
		if (!subsystemChecked) initializeGamepadSubsystem();
		if (!gamepadSubsystemReady) return GamepadState.disconnected();
		SDLGamepad.SDL_UpdateGamepads();
		if (ticksUntilRescan-- <= 0 || gamepad == 0 || !SDLGamepad.SDL_GamepadConnected(gamepad)) {
			selectGamepad();
			ticksUntilRescan = 60;
		}

		if (gamepad == 0) return GamepadState.disconnected();
		return new GamepadState(
				name,
				family(SDLGamepad.SDL_GetGamepadType(gamepad), name),
				axis(SDLGamepad.SDL_GAMEPAD_AXIS_LEFTX),
				axis(SDLGamepad.SDL_GAMEPAD_AXIS_LEFTY),
				axis(SDLGamepad.SDL_GAMEPAD_AXIS_RIGHTX),
				axis(SDLGamepad.SDL_GAMEPAD_AXIS_RIGHTY),
				trigger(SDLGamepad.SDL_GAMEPAD_AXIS_LEFT_TRIGGER),
				trigger(SDLGamepad.SDL_GAMEPAD_AXIS_RIGHT_TRIGGER),
				button(SDLGamepad.SDL_GAMEPAD_BUTTON_SOUTH),
				button(SDLGamepad.SDL_GAMEPAD_BUTTON_EAST),
				button(SDLGamepad.SDL_GAMEPAD_BUTTON_WEST),
				button(SDLGamepad.SDL_GAMEPAD_BUTTON_NORTH),
				button(SDLGamepad.SDL_GAMEPAD_BUTTON_LEFT_SHOULDER),
				button(SDLGamepad.SDL_GAMEPAD_BUTTON_RIGHT_SHOULDER),
				button(SDLGamepad.SDL_GAMEPAD_BUTTON_BACK),
				button(SDLGamepad.SDL_GAMEPAD_BUTTON_START),
				button(SDLGamepad.SDL_GAMEPAD_BUTTON_GUIDE),
				button(SDLGamepad.SDL_GAMEPAD_BUTTON_MISC1),
				button(SDLGamepad.SDL_GAMEPAD_BUTTON_LEFT_STICK),
				button(SDLGamepad.SDL_GAMEPAD_BUTTON_RIGHT_STICK),
				button(SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_UP),
				button(SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_DOWN),
				button(SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_LEFT),
				button(SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_RIGHT)
		);
	}

	private static GamepadFamily family(int type, String name) {
		if (type == SDLGamepad.SDL_GAMEPAD_TYPE_XBOX360 || type == SDLGamepad.SDL_GAMEPAD_TYPE_XBOXONE) return GamepadFamily.XBOX;
		if (type == SDLGamepad.SDL_GAMEPAD_TYPE_PS3 || type == SDLGamepad.SDL_GAMEPAD_TYPE_PS4 || type == SDLGamepad.SDL_GAMEPAD_TYPE_PS5) return GamepadFamily.PLAYSTATION;
		if (type == SDLGamepad.SDL_GAMEPAD_TYPE_NINTENDO_SWITCH_PRO || type == SDLGamepad.SDL_GAMEPAD_TYPE_NINTENDO_SWITCH_JOYCON_PAIR || type == SDLGamepad.SDL_GAMEPAD_TYPE_GAMECUBE) return GamepadFamily.NINTENDO;
		String normalized = name.toLowerCase(java.util.Locale.ROOT);
		if (normalized.contains("xbox")) return GamepadFamily.XBOX;
		if (normalized.contains("playstation") || normalized.contains("dualsense") || normalized.contains("dualshock") || normalized.contains("ps4") || normalized.contains("ps5")) return GamepadFamily.PLAYSTATION;
		if (normalized.contains("switch")) return GamepadFamily.NINTENDO;
		return GamepadFamily.GENERIC;
	}

	private void initializeGamepadSubsystem() {
		subsystemChecked = true;
		boolean alreadyInitialized = (SDLInit.SDL_WasInit(SDLInit.SDL_INIT_GAMEPAD) & SDLInit.SDL_INIT_GAMEPAD) != 0;
		gamepadSubsystemReady = alreadyInitialized || SDLInit.SDL_InitSubSystem(SDLInit.SDL_INIT_GAMEPAD);
		ownsGamepadSubsystem = !alreadyInitialized && gamepadSubsystemReady;
	}

	private float axis(int axis) {
		return SDLGamepad.SDL_GetGamepadAxis(gamepad, axis) / AXIS_MAX;
	}

	private float trigger(int axis) {
		return Math.max(0, SDLGamepad.SDL_GetGamepadAxis(gamepad, axis) / TRIGGER_MAX);
	}

	private boolean button(int button) {
		return SDLGamepad.SDL_GetGamepadButton(gamepad, button);
	}

	private void selectGamepad() {
		if (gamepad != 0 && SDLGamepad.SDL_GamepadConnected(gamepad)) return;
		closeCurrent();

		IntBuffer ids = SDLGamepad.SDL_GetGamepads();
		if (ids == null) return;
		try {
			for (int i = 0; i < ids.remaining(); i++) {
				int id = ids.get(ids.position() + i);
				long opened = SDLGamepad.SDL_OpenGamepad(id);
				if (opened != 0) {
					gamepad = opened;
					name = SDLGamepad.SDL_GetGamepadName(opened);
					if (name == null || name.isBlank()) name = "Gamepad " + id;
					return;
				}
			}
		} finally {
			SDLStdinc.SDL_free(ids);
		}
	}

	private void closeCurrent() {
		if (gamepad != 0) SDLGamepad.SDL_CloseGamepad(gamepad);
		gamepad = 0;
		name = "";
	}

	@Override
	public void close() {
		closeCurrent();
		if (ownsGamepadSubsystem) {
			SDLInit.SDL_QuitSubSystem(SDLInit.SDL_INIT_GAMEPAD);
			ownsGamepadSubsystem = false;
		}
	}
}
