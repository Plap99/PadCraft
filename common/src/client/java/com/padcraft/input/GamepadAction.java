package com.padcraft.input;

public enum GamepadAction {
	JUMP("Saltar"),
	SNEAK("Agacharse"),
	SPRINT("Correr"),
	USE("Usar objeto"),
	ATTACK("Atacar"),
	ESCAPE("Pausa / Esc"),
	OPEN_OPTIONS("Opciones MC"),
	SCREENSHOT("Captura"),
	OPEN_CONFIG("Config. mod"),
	INVENTORY("Inventario"),
	EXTRA_1("Extra 1"),
	EXTRA_2("Extra 2"),
	PREVIOUS_SLOT("Ranura ant."),
	NEXT_SLOT("Ranura sig.");

	private final String label;

	GamepadAction(String label) {
		this.label = label;
	}

	public String label() {
		return label;
	}
}
