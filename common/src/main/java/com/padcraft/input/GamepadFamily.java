package com.padcraft.input;

/** Face-button naming style exposed by SDL for the connected controller. */
public enum GamepadFamily {
	XBOX,
	PLAYSTATION,
	NINTENDO,
	GENERIC;

	public String label() {
		return switch (this) {
			case XBOX -> "Xbox";
			case PLAYSTATION -> "PlayStation";
			case NINTENDO -> "Nintendo";
			case GENERIC -> "Genérico";
		};
	}
}
