package com.padcraft.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class PadcraftKeyMappings {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
			Identifier.fromNamespaceAndPath("padcraft", "main"));
	public static final KeyMapping OPEN_CONFIG = new KeyMapping(
			"key.padcraft.open_config", InputConstants.Type.KEYBOARD, InputConstants.KEY_F6, CATEGORY);

	private PadcraftKeyMappings() {}
}
