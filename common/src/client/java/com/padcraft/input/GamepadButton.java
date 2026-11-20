package com.padcraft.input;

public enum GamepadButton {
	SOUTH("A / cruz"),
	EAST("B / círculo"),
	WEST("X / cuadrado"),
	NORTH("Y / triángulo"),
	LEFT_BUMPER("LB / L1"),
	RIGHT_BUMPER("RB / R1"),
	BACK("View / Back"),
	START("Menu"),
	GUIDE("Xbox / Guía"),
	MISC1("Share"),
	LEFT_STICK_CLICK("L3 / palanca izq."),
	RIGHT_STICK_CLICK("R3 / palanca der."),
	DPAD_UP("Cruceta ↑"),
	DPAD_DOWN("Cruceta ↓"),
	DPAD_LEFT("Cruceta ←"),
	DPAD_RIGHT("Cruceta →"),
	LEFT_TRIGGER("LT / L2"),
	RIGHT_TRIGGER("RT / R2"),
	UNBOUND("Sin asignar");

	private final String label;

	GamepadButton(String label) {
		this.label = label;
	}

	public String label() {
		return label;
	}

	public String label(GamepadFamily family) {
		return switch (this) {
			case SOUTH -> family == GamepadFamily.PLAYSTATION ? "×" : family == GamepadFamily.NINTENDO ? "B" : family == GamepadFamily.GENERIC ? "A / ×" : "A";
			case EAST -> family == GamepadFamily.PLAYSTATION ? "○" : family == GamepadFamily.NINTENDO ? "A" : family == GamepadFamily.GENERIC ? "B / ○" : "B";
			case WEST -> family == GamepadFamily.PLAYSTATION ? "□" : family == GamepadFamily.NINTENDO ? "Y" : family == GamepadFamily.GENERIC ? "X / □" : "X";
			case NORTH -> family == GamepadFamily.PLAYSTATION ? "△" : family == GamepadFamily.NINTENDO ? "X" : family == GamepadFamily.GENERIC ? "Y / △" : "Y";
			case LEFT_BUMPER -> family == GamepadFamily.PLAYSTATION ? "L1" : family == GamepadFamily.XBOX ? "LB" : "LB / L1";
			case RIGHT_BUMPER -> family == GamepadFamily.PLAYSTATION ? "R1" : family == GamepadFamily.XBOX ? "RB" : "RB / R1";
			case LEFT_TRIGGER -> family == GamepadFamily.PLAYSTATION ? "L2" : family == GamepadFamily.XBOX ? "LT" : "LT / L2";
			case RIGHT_TRIGGER -> family == GamepadFamily.PLAYSTATION ? "R2" : family == GamepadFamily.XBOX ? "RT" : "RT / R2";
			default -> label;
		};
	}

	public boolean isPressed(GamepadState state) {
		return switch (this) {
			case SOUTH -> state.south();
			case EAST -> state.east();
			case WEST -> state.west();
			case NORTH -> state.north();
			case LEFT_BUMPER -> state.leftBumper();
			case RIGHT_BUMPER -> state.rightBumper();
			case BACK -> state.back();
			case START -> state.start();
			case GUIDE -> state.guide();
			case MISC1 -> state.misc1();
			case LEFT_STICK_CLICK -> state.leftStickClick();
			case RIGHT_STICK_CLICK -> state.rightStickClick();
			case DPAD_UP -> state.dpadUp();
			case DPAD_DOWN -> state.dpadDown();
			case DPAD_LEFT -> state.dpadLeft();
			case DPAD_RIGHT -> state.dpadRight();
			case LEFT_TRIGGER -> state.leftTrigger() > 0.35f;
			case RIGHT_TRIGGER -> state.rightTrigger() > 0.35f;
			case UNBOUND -> false;
		};
	}
}
