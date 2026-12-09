package com.padcraft.input;

/** A snapshot of the standard SDL gamepad controls. */
public record GamepadState(
		String name,
		GamepadFamily family,
		float leftX,
		float leftY,
		float rightX,
		float rightY,
		float leftTrigger,
		float rightTrigger,
		boolean south,
		boolean east,
		boolean west,
		boolean north,
		boolean leftBumper,
		boolean rightBumper,
		boolean back,
		boolean start,
		boolean guide,
		boolean misc1,
		boolean leftStickClick,
		boolean rightStickClick,
		boolean dpadUp,
		boolean dpadDown,
		boolean dpadLeft,
		boolean dpadRight
) {
	public static GamepadState disconnected() {
		return new GamepadState("", GamepadFamily.GENERIC, 0, 0, 0, 0, 0, 0,
				false, false, false, false, false, false, false, false,
				false, false, false, false, false, false, false, false);
	}

	public boolean connected() {
		return !name.isEmpty();
	}
}
