package com.padcraft.input;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.InputType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Gamepad cursor, menu focus, and mouse-style inventory interactions. */
public final class GamepadMenuNavigation {
	private static final float CURSOR_DEADZONE = 0.16f;
	private static final float CURSOR_SPEED_PER_TICK = 12.0f;
	private static final float CURSOR_RESPONSE = 14.0f;
	private static final float MENU_STICK_DEADZONE = 0.55f;
	private static final int SLIDER_STEPS_PER_REPEAT = 4;
	private static final int MOD_SHIFT = 1;
	private static final int MOD_CONTROL = 2;
	private static final int MOUSE_LEFT = 1;
	private static final int MOUSE_RIGHT = 3;
	private static final int INITIAL_REPEAT_DELAY = 8;
	private static final int REPEAT_DELAY = 4;
	private int lastDirection;
	private int repeatIn;
	private Screen lastScreen;
	private double cursorX;
	private double cursorY;
	private float smoothX;
	private float smoothY;
	private boolean leftHeld;
	private boolean rightHeld;
	private boolean cancelWasDown;
	private boolean confirmWasDown;
	private boolean cursorMovedByStick;
	private boolean quickMoveWasDown;
	private boolean dropOneWasDown;
	private boolean dropStackWasDown;

	public void tick(Minecraft client, Screen screen, GamepadState state, GamepadConfig config) {
		boolean confirmDown = state.connected() && config.binding(GamepadAction.JUMP).isPressed(state);
		boolean secondaryDown = state.connected() && config.binding(GamepadAction.SNEAK).isPressed(state);
		boolean quickMoveDown = state.connected() && config.inventoryBinding(GamepadInventoryAction.QUICK_MOVE).isPressed(state);
		boolean dropOneDown = state.connected() && config.inventoryBinding(GamepadInventoryAction.DROP_ONE).isPressed(state);
		boolean dropStackDown = state.connected() && config.inventoryBinding(GamepadInventoryAction.DROP_STACK).isPressed(state);
		boolean screenChanged = screen != lastScreen;
		if (screenChanged) {
			releaseHeldButtons(lastScreen);
			lastScreen = screen;
			cursorX = screen.width / 2.0;
			cursorY = screen.height / 2.0;
			smoothX = smoothY = 0;
			cancelWasDown = false;
			confirmWasDown = confirmDown;
			cursorMovedByStick = false;
			resetDirection();
			GLFW.glfwSetInputMode(client.getWindow().handle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
		}

		boolean inContainer = screen instanceof AbstractContainerScreen<?>;
		boolean cursorOnSlider = !inContainer && isSliderAtCursor(screen);
		if (inContainer) {
			boolean pickupDown = state.connected() && config.inventoryBinding(GamepadInventoryAction.PICKUP).isPressed(state);
			boolean pickupOneDown = state.connected() && config.inventoryBinding(GamepadInventoryAction.PICKUP_ONE).isPressed(state);
			updateMouseButton(screen, 0, screenChanged ? false : pickupDown);
			updateMouseButton(screen, 1, screenChanged ? false : pickupOneDown);
			if (!screenChanged && quickMoveDown && !quickMoveWasDown) shiftClickAtCursor(screen);
			if (!screenChanged && dropOneDown && !dropOneWasDown) sendDropKey(client, screen, 0);
			if (!screenChanged && dropStackDown && !dropStackWasDown) sendDropKey(client, screen, MOD_CONTROL);
		} else if (cursorOnSlider) {
			// Holding A while moving the right stick drags the slider continuously.
			updateMouseButton(screen, 0, screenChanged ? false : confirmDown);
		} else if (screenChanged) {
			updateMouseButton(screen, 0, false);
		} else if (confirmDown && !confirmWasDown) {
			GuiEventListener focused = screen.getFocused();
			if (!cursorMovedByStick && focused != null && !(focused instanceof AbstractSliderButton)) {
				ScreenRectangle rect = focused.getRectangle();
				moveCursorTo(client, screen, rect.left() + rect.width() / 2.0, rect.top() + rect.height() / 2.0);
			}
			if (!cursorMovedByStick && focused instanceof AbstractButton button && button.visible && button.active) {
				button.onPress(new KeyEvent(InputConstants.KEY_RETURN, 0, 0));
				screen.afterKeyboardAction();
			} else if (!cursorOnSlider && (!(focused instanceof AbstractSliderButton) || cursorMovedByStick)) {
				clickAt(screen, cursorX, cursorY);
			}
		}
		confirmWasDown = confirmDown;
		quickMoveWasDown = quickMoveDown;
		dropOneWasDown = dropOneDown;
		dropStackWasDown = dropStackDown;
		if (!inContainer) updateMouseButton(screen, 1, secondaryDown);

		if (!inContainer && secondaryDown && !cancelWasDown
				&& screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 0, 0))) {
			screen.afterKeyboardAction();
		}
		cancelWasDown = secondaryDown;

		int direction = direction(state);
		if (direction == 0) {
			lastDirection = 0;
			repeatIn = 0;
		} else if (direction != lastDirection) {
			if (!adjustFocusedSlider(client, screen, direction)) moveFocus(client, screen, direction);
			lastDirection = direction;
			repeatIn = INITIAL_REPEAT_DELAY;
		} else if (--repeatIn <= 0) {
			if (adjustFocusedSlider(client, screen, direction)) {
				repeatIn = 2;
			} else {
				moveFocus(client, screen, direction);
				repeatIn = REPEAT_DELAY;
			}
		}
	}

	/** Called from the render callback so cursor movement is smooth at display frame rate. */
	public void renderCursor(Minecraft client, Screen screen, GamepadState state, DeltaTracker deltaTracker) {
		if (screen == null || screen != lastScreen || state == null || !state.connected()) return;
		float frameTicks = Math.max(0.0f, Math.min(2.0f, deltaTracker.getRealtimeDeltaTicks()));
		if (frameTicks == 0) return;
		float targetX = remap(state.rightX());
		float targetY = remap(state.rightY());
		float alpha = 1.0f - (float) Math.exp(-CURSOR_RESPONSE * frameTicks / 20.0f);
		smoothX += (targetX - smoothX) * alpha;
		smoothY += (targetY - smoothY) * alpha;
		double nextX = Math.max(0, Math.min(screen.width - 1, cursorX + smoothX * CURSOR_SPEED_PER_TICK * frameTicks));
		double nextY = Math.max(0, Math.min(screen.height - 1, cursorY + smoothY * CURSOR_SPEED_PER_TICK * frameTicks));
		if (Math.abs(nextX - cursorX) > 0.01 || Math.abs(nextY - cursorY) > 0.01) {
			cursorMovedByStick = true;
			moveCursorTo(client, screen, nextX, nextY);
		}
	}

	public void reset() {
		releaseHeldButtons(lastScreen);
		lastScreen = null;
		leftHeld = rightHeld = cancelWasDown = confirmWasDown = cursorMovedByStick = false;
		quickMoveWasDown = dropOneWasDown = dropStackWasDown = false;
		smoothX = smoothY = 0;
		resetDirection();
	}

	private void updateMouseButton(Screen screen, int button, boolean down) {
		boolean held = button == 0 ? leftHeld : rightHeld;
		if (down == held) return;
		MouseButtonEvent event = mouseEvent(button, cursorX, cursorY);
		if (down) {
			if (screen.mouseClicked(event, false)) screen.afterMouseAction();
		} else {
			if (screen.mouseReleased(event)) screen.afterMouseAction();
		}
		if (button == 0) leftHeld = down; else rightHeld = down;
	}

	/** Menu buttons activate on press, so send a complete click on A's rising edge. */
	private void clickAt(Screen screen, double x, double y) {
		MouseButtonEvent event = mouseEvent(0, x, y);
		FocusTarget buttonTarget = findTargetAt(screen, x, y, AbstractButton.class);
		if (buttonTarget != null && buttonTarget.widget() instanceof AbstractButton button
				&& button.visible && button.active) {
				button.onPress(new KeyEvent(InputConstants.KEY_RETURN, 0, 0));
				focusTarget(screen, buttonTarget);
				screen.afterKeyboardAction();
				return;
		}
		if (screen.mouseClicked(event, false)) screen.afterMouseAction();
		if (screen.mouseReleased(event)) screen.afterMouseAction();
	}

	private void shiftClickAtCursor(Screen screen) {
		MouseButtonEvent event = mouseEvent(0, cursorX, cursorY, MOD_SHIFT);
		if (screen.mouseClicked(event, false)) screen.afterMouseAction();
		if (screen.mouseReleased(event)) screen.afterMouseAction();
	}

	private boolean isSliderAtCursor(Screen screen) {
		return findTargetAt(screen, cursorX, cursorY, AbstractSliderButton.class) != null;
	}

	private void sendDropKey(Minecraft client, Screen screen, int modifiers) {
		for (int key = 0; key <= 348; key++) {
			KeyEvent event = new KeyEvent(key, key, modifiers);
			if (client.options.keyDrop.matches(event)) {
				screen.keyPressed(event);
				screen.afterKeyboardAction();
				return;
			}
		}
	}

	private void releaseHeldButtons(Screen screen) {
		if (screen == null) return;
		if (leftHeld) screen.mouseReleased(mouseEvent(0, cursorX, cursorY));
		if (rightHeld) screen.mouseReleased(mouseEvent(1, cursorX, cursorY));
		leftHeld = rightHeld = false;
	}

	private void moveCursorTo(Minecraft client, Screen screen, double x, double y) {
		double deltaX = x - cursorX;
		double deltaY = y - cursorY;
		if (Math.abs(deltaX) < 0.01 && Math.abs(deltaY) < 0.01) return;
		cursorX = x;
		cursorY = y;
		screen.mouseMoved(cursorX, cursorY);
		screen.afterMouseMove();
		if (leftHeld) screen.mouseDragged(mouseEvent(0, cursorX, cursorY), deltaX, deltaY);
		if (rightHeld) screen.mouseDragged(mouseEvent(1, cursorX, cursorY), deltaX, deltaY);
		warpCursor(client, cursorX, cursorY);
	}

	private void moveFocus(Minecraft client, Screen screen, int direction) {
		GuiEventListener focused = focusedLeaf(screen);
		ScreenRectangle origin = focused == null
				? new ScreenRectangle(screen.width / 2, screen.height / 2, 1, 1)
				: focused.getRectangle();
		double originX = origin.left() + origin.width() / 2.0;
		double originY = origin.top() + origin.height() / 2.0;
		FocusTarget best = null;
		double bestScore = Double.MAX_VALUE;
		List<FocusTarget> targets = new ArrayList<>();
		collectTargets(screen, new ArrayList<>(), targets);
		for (FocusTarget target : targets) {
			if (!(target.widget() instanceof AbstractWidget widget) || !widget.visible || !widget.active
					|| target.widget() == focused) continue;
			ScreenRectangle rect = target.widget().getRectangle();
			double dx = rect.left() + rect.width() / 2.0 - originX;
			double dy = rect.top() + rect.height() / 2.0 - originY;
			double primary;
			double cross;
			if (direction == InputConstants.KEY_UP || direction == InputConstants.KEY_DOWN) {
				primary = direction == InputConstants.KEY_UP ? -dy : dy;
				cross = Math.abs(dx);
			} else {
				primary = direction == InputConstants.KEY_LEFT ? -dx : dx;
				cross = Math.abs(dy);
			}
			if (primary <= 0) continue;
			double score = primary + cross * 1.75;
			if (score < bestScore) { best = target; bestScore = score; }
		}
		if (best == null) return;
		client.setLastInputType(InputType.KEYBOARD_ARROW);
		focusTarget(screen, best);
		ScreenRectangle rect = best.widget().getRectangle();
		moveCursorTo(client, screen, rect.left() + rect.width() / 2.0, rect.top() + rect.height() / 2.0);
		cursorMovedByStick = false;
		screen.afterKeyboardAction();
	}

	private boolean adjustFocusedSlider(Minecraft client, Screen screen, int direction) {
		GuiEventListener focused = focusedLeaf(screen);
		if (!(focused instanceof AbstractSliderButton slider)
				|| direction != InputConstants.KEY_LEFT && direction != InputConstants.KEY_RIGHT) return false;

		// Controller input is polled directly, so tell the slider that its arrows are game input.
		client.setLastInputType(InputType.KEYBOARD_ARROW);
		slider.setFocused(false);
		slider.setFocused(true);
		for (int i = 0; i < SLIDER_STEPS_PER_REPEAT; i++) {
			slider.keyPressed(new KeyEvent(direction, 0, 0));
		}
		screen.afterKeyboardAction();
		return true;
	}

	private static void collectTargets(GuiEventListener node, List<ContainerEventHandler> parents,
			List<FocusTarget> targets) {
		if (node instanceof ContainerEventHandler container && !container.children().isEmpty()) {
			parents.add(container);
			for (GuiEventListener child : container.children()) collectTargets(child, parents, targets);
			parents.remove(parents.size() - 1);
		} else if (node instanceof AbstractWidget widget && widget.visible && widget.active) {
			targets.add(new FocusTarget(node, List.copyOf(parents)));
		}
	}

	private static GuiEventListener focusedLeaf(GuiEventListener node) {
		while (node instanceof ContainerEventHandler container && container.getFocused() != null) {
			node = container.getFocused();
		}
		return node;
	}

	private static void focusTarget(Screen screen, FocusTarget target) {
		GuiEventListener child = target.widget();
		for (int i = target.parents().size() - 1; i >= 0; i--) {
			ContainerEventHandler parent = target.parents().get(i);
			parent.setFocused(child);
			child = (GuiEventListener) parent;
		}
	}

	private static FocusTarget findTargetAt(Screen screen, double x, double y,
			Class<? extends GuiEventListener> type) {
		List<FocusTarget> targets = new ArrayList<>();
		collectTargets(screen, new ArrayList<>(), targets);
		for (FocusTarget target : targets) {
			if (type.isInstance(target.widget()) && target.widget().isMouseOver(x, y)) return target;
		}
		return null;
	}

	private record FocusTarget(GuiEventListener widget, List<ContainerEventHandler> parents) {}

	private static MouseButtonEvent mouseEvent(int button, double x, double y) {
		return mouseEvent(button, x, y, 0);
	}
	private static MouseButtonEvent mouseEvent(int button, double x, double y, int modifiers) {
		int minecraftButton = button == 0 ? MOUSE_LEFT : MOUSE_RIGHT;
		return new MouseButtonEvent(x, y, new MouseButtonInfo(minecraftButton, modifiers));
	}
	private static void warpCursor(Minecraft client, double x, double y) {
		Window window = client.getWindow();
		float windowX = (float) (x * window.getWidth() / Math.max(1, window.getGuiScaledWidth()));
		float windowY = (float) (y * window.getHeight() / Math.max(1, window.getGuiScaledHeight()));
		GLFW.glfwSetCursorPos(window.handle(), windowX, windowY);
	}
	private static float remap(float value) {
		float magnitude = Math.abs(value);
		if (magnitude <= CURSOR_DEADZONE) return 0;
		return Math.copySign((magnitude - CURSOR_DEADZONE) / (1.0f - CURSOR_DEADZONE), value);
	}
	private void resetDirection() { lastDirection = 0; repeatIn = 0; }
	private static int direction(GamepadState state) {
		if (state.dpadUp()) return InputConstants.KEY_UP;
		if (state.dpadDown()) return InputConstants.KEY_DOWN;
		if (state.dpadLeft()) return InputConstants.KEY_LEFT;
		if (state.dpadRight()) return InputConstants.KEY_RIGHT;
		if (state.leftY() < -MENU_STICK_DEADZONE) return InputConstants.KEY_UP;
		if (state.leftY() > MENU_STICK_DEADZONE) return InputConstants.KEY_DOWN;
		if (state.leftX() < -MENU_STICK_DEADZONE) return InputConstants.KEY_LEFT;
		if (state.leftX() > MENU_STICK_DEADZONE) return InputConstants.KEY_RIGHT;
		return 0;
	}
}
