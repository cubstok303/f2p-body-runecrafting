package com.f2pbodyrunecrafting;

import com.google.inject.Provides;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@Slf4j
@PluginDescriptor(
		name = "F2P Body Runecrafting",
		description = "Tracks skull sceptre charges and energy potion doses for body tiara crafting, and highlights items to withdraw from the bank.",
		tags = {"runecrafting", "skull sceptre", "energy potion", "f2p"},
		internalName = "f2p-body-runecrafting"
)
public class F2pBodyRunecraftingPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private F2pBodyRunecraftingConfig config;

	private int lastEnergyPercent = -1;

	@Override
	protected void startUp()
	{
		lastEnergyPercent = -1;
		log.debug("F2P Body Runecrafting started");
	}

	@Override
	protected void shutDown()
	{
		lastEnergyPercent = -1;
		log.debug("F2P Body Runecrafting stopped");
	}

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		// Energy is 0 to 10000 in game units, so divide by 100 for a percentage
		int percent = client.getEnergy() / 100;
		if (percent != lastEnergyPercent)
		{
			lastEnergyPercent = percent;
			log.debug("Run energy: {}%", percent);
		}
	}

	@Provides
	F2pBodyRunecraftingConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(F2pBodyRunecraftingConfig.class);
	}
}