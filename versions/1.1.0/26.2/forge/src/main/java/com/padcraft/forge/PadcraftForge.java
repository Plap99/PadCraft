package com.padcraft.forge;

import net.minecraftforge.fml.common.Mod;

@Mod("padcraft")
public final class PadcraftForge {
	public PadcraftForge() {
		PadcraftForgeClient.register();
	}
}
