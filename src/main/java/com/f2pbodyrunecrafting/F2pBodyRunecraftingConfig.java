package com.f2pbodyrunecrafting;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;
import net.runelite.client.config.Alpha;

import java.awt.*;

@ConfigGroup("f2p-body-runecrafting")
public interface F2pBodyRunecraftingConfig extends Config
{
	@Range(min = 0, max = 100)
	@ConfigItem(
			keyName = "staminaThreshold",
			name = "Stamina Threshold",
			description = "Stamina at or below this shows the drink and withdraw stamina lines, sets the bank potion highlight, and starts the low screen tint.",
			position = 1
	)
	default int staminaThreshold()
	{
		return 40;
	}

	@Range(min = 0, max = 100)
	@ConfigItem(
			keyName = "redStaminaLevel",
			name = "Stamina Critical Level",
			description = "Stamina below this turns the screen the critical color.",
			position = 2
	)
	default int redStaminaLevel()
	{
		return 22;
	}

	@ConfigItem(
			keyName = "sceptreThreshold",
			name = "Sceptre Threshold",
			description = "Sceptre charges at or below this show the withdraw bones line, turn the screen red, and set the bank bone highlight.",
			position = 3
	)
	default SceptreThreshold sceptreThreshold()
	{
		return SceptreThreshold.ONE;
	}

	@ConfigItem(
			keyName = "showPartialPotions",
			name = "Show Partial Potions",
			description = "Highlight any bank energy potion with enough doses for the current stamina need, not only 4-dose potions.",
			position = 4
	)
	default boolean showPartialPotions()
	{
		return false;
	}

	@Alpha
	@ConfigItem(
			keyName = "criticalTintColor",
			name = "Critical color",
			description = "Color and opacity of the whole-screen tint when stamina or the sceptre is critical.",
			position = 10
	)
	default Color criticalTintColor()
	{
		return new Color(255, 0, 0, 50);
	}

	@Alpha
	@ConfigItem(
			keyName = "lowTintColor",
			name = "Low color",
			description = "Color and opacity of the whole-screen tint when stamina is low but not critical.",
			position = 11
	)
	default Color lowTintColor()
	{
		return new Color(255, 255, 0, 50);
	}

	@ConfigItem(
			keyName = "inventoryHighlightColor",
			name = "Inventory Highlight",
			description = "Outline color for energy potions and bone fragments in the inventory.",
			position = 20
	)
	default Color inventoryHighlightColor()
	{
		return Color.RED;
	}

	@ConfigItem(
			keyName = "bankHighlightColor",
			name = "Bank Highlight",
			description = "Outline color for items in the bank that match a withdraw line.",
			position = 21
	)
	default Color bankHighlightColor()
	{
		return Color.RED;
	}

	@ConfigItem(
			keyName = "sceptreCharges",
			name = "Sceptre charges",
			description = "Saved sceptre charge count. -1 means unknown.",
			hidden = true,
			position = 99
	)
	default int sceptreCharges()
	{
		return -1;
	}

	@ConfigItem(
			keyName = "sceptreMaxCharges",
			name = "Sceptre max charges",
			description = "Saved sceptre maximum charges.",
			hidden = true,
			position = 100
	)
	default int sceptreMaxCharges()
	{
		return 10;
	}

	enum SceptreThreshold
	{
		ZERO(0),
		ONE(1);

		private final int charges;

		SceptreThreshold(int charges)
		{
			this.charges = charges;
		}

		public int getCharges()
		{
			return charges;
		}

		@Override
		public String toString()
		{
			return String.valueOf(charges);
		}
	}
}