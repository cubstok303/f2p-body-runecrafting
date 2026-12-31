package com.f2pbodyrunecrafting;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class F2pBodyRunecraftingPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(F2pBodyRunecraftingPlugin.class);
		RuneLite.main(args);
	}
}