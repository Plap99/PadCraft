package com.padcraft.input;

/** Gamepad bindings used only while an inventory or container is open. */
public enum GamepadInventoryAction {
	PICKUP("Tomar / colocar stack", GamepadButton.SOUTH),
	PICKUP_ONE("Tomar / colocar una pieza", GamepadButton.EAST),
	QUICK_MOVE("Transferir stack (Shift + clic)", GamepadButton.WEST),
	DROP_ONE("Soltar un objeto", GamepadButton.NORTH),
	DROP_STACK("Soltar stack completo", GamepadButton.LEFT_STICK_CLICK);

	private final String label;
	private final GamepadButton defaultButton;

	GamepadInventoryAction(String label, GamepadButton defaultButton) {
		this.label = label;
		this.defaultButton = defaultButton;
	}

	public String label() { return label; }
	public GamepadButton defaultButton() { return defaultButton; }
}
