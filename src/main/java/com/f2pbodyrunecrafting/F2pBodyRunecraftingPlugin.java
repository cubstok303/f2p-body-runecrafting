package com.f2pbodyrunecrafting;

import com.google.inject.Provides;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import java.awt.Color;
import java.util.HashSet;
import java.util.Set;

@Slf4j
@PluginDescriptor(
		name = "F2P Body Runecrafting",
		description = "Tracks skull sceptre charges and energy potion doses for body tiara crafting, and highlights items to withdraw from the bank.",
		tags = {"runecrafting", "skull sceptre", "energy potion", "f2p"},
		internalName = "f2p-body-runecrafting"
)
public class F2pBodyRunecraftingPlugin extends Plugin
{
	private static final String CONFIG_GROUP = "f2p-body-runecrafting";

	// Free-to-play sceptre maximum, used until a recharge message reports the real max.
	private static final int DEFAULT_MAX_CHARGES = 10;
	private static final int UNKNOWN = -1;

	// Stamina rules from the spec.
	private static final int FULL_ENERGY = 100;
	private static final int DOSE_AMOUNT = 15;
	private static final int MAX_DOSES = 4;
	private static final int DRINK_CUTOFF = 85;

	// Not in the gameval ItemID class in this RuneLite version. Values confirmed in-game with developer mode.
	private static final int BONE_FRAGMENTS = 25139;
	private static final int ENERGY_POTION_4_DOSE = 3008;
	private static final int ENERGY_POTION_3_DOSE = 3010;
	private static final int ENERGY_POTION_2_DOSE = 3012;
	private static final int ENERGY_POTION_1_DOSE = 3014;

	// Energy potion item IDs mapped to their dose count.
	private static final Map<Integer, Integer> POTION_DOSES = Map.of(
			ENERGY_POTION_4_DOSE, 4,
			ENERGY_POTION_3_DOSE, 3,
			ENERGY_POTION_2_DOSE, 2,
			ENERGY_POTION_1_DOSE, 1);

	// Chat patterns, taken from the reference plugin. Regular and imbued sceptres share the same text.
	private static final Pattern EMPTY = Pattern.compile(
			"Your (imbued )?Skull Sceptre has run out of charges\\. You must use some more sceptre pieces or fragments on it to recharge it\\.",
			Pattern.CASE_INSENSITIVE);
	private static final Pattern TELEPORT = Pattern.compile(
			"Your (imbued )?Skull Sceptre has (?<charges>.+) charges? left\\.",
			Pattern.CASE_INSENSITIVE);
	private static final Pattern CHECK = Pattern.compile(
			"Concentrating deeply, you divine that the sceptre has (?<charges>.+) charges? left\\.",
			Pattern.CASE_INSENSITIVE);
	private static final Pattern MAX_RECHARGE = Pattern.compile(
			"You charge the (imbued )?Skull Sceptre with .*\\. It now contains the maximum number of charges, (?<charges>\\d+)\\.",
			Pattern.CASE_INSENSITIVE);
	private static final Pattern PARTIAL_RECHARGE = Pattern.compile(
			"You charge the (imbued )?Skull Sceptre with .*\\. It now contains (?<charges>.+) charges?\\.",
			Pattern.CASE_INSENSITIVE);

	private static final Map<String, Integer> WORD_NUMBERS = Map.ofEntries(
			Map.entry("one", 1), Map.entry("two", 2), Map.entry("three", 3), Map.entry("four", 4),
			Map.entry("five", 5), Map.entry("six", 6), Map.entry("seven", 7), Map.entry("eight", 8),
			Map.entry("nine", 9), Map.entry("ten", 10));

	@Inject
	private Client client;

	@Inject
	private F2pBodyRunecraftingConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private F2pBodyRunecraftingOverlay overlay;

	@Inject
	private F2pBodyRunecraftingTintOverlay tintOverlay;

	@Inject
	private F2pBodyRunecraftingHighlightOverlay highlightOverlay;

	private int lastEnergyPercent = UNKNOWN;

	// Sceptre state. Loaded from config on startup and saved on every change.
	private int sceptreCharges = UNKNOWN;
	private int sceptreMaxCharges = DEFAULT_MAX_CHARGES;

	// Item counts from the inventory and bank. Each is updated only when its container changes.
	private ContainerCounts inventoryCounts = new ContainerCounts();
	private ContainerCounts bankCounts = new ContainerCounts();

	// False until the bank has been read this session, so the bank lines are not shown as "none in bank" before that.
	private boolean bankSeen = false;

	@Override
	protected void startUp()
	{
		lastEnergyPercent = UNKNOWN;
		sceptreCharges = config.sceptreCharges();
		sceptreMaxCharges = config.sceptreMaxCharges();
		inventoryCounts = new ContainerCounts();
		bankCounts = new ContainerCounts();
		bankSeen = false;
		overlayManager.add(overlay);
		overlayManager.add(tintOverlay);
		overlayManager.add(highlightOverlay);
		recomputeWidget();
		log.debug("F2P Body Runecrafting started. Loaded sceptre charges: {} of {}", sceptreCharges, sceptreMaxCharges);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		overlayManager.remove(tintOverlay);
		overlayManager.remove(highlightOverlay);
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
			recomputeWidget();
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		int containerId = event.getContainerId();

		if (containerId == InventoryID.INVENTORY.getId())
		{
			inventoryCounts = countItems(event.getItemContainer().getItems());
			log.debug("Inventory: {}", inventoryCounts);
			recomputeWidget();
		}
		else if (containerId == InventoryID.BANK.getId())
		{
			bankCounts = countItems(event.getItemContainer().getItems());
			bankSeen = true;
			log.debug("Bank: {}", bankCounts);
			recomputeWidget();
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (CONFIG_GROUP.equals(event.getGroup()))
		{
			recomputeWidget();
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		String message = event.getMessage();

		// Debug only: logs sceptre messages so parsing can be checked. Remove before release.
		if (!message.toLowerCase(Locale.ROOT).contains("sceptre"))
		{
			return;
		}
		log.debug("Sceptre chat [{}]: {}", event.getType(), message);

		if (EMPTY.matcher(message).find())
		{
			setCharges(0, "empty");
			return;
		}

		Matcher matcher = MAX_RECHARGE.matcher(message);
		if (matcher.find())
		{
			int max = parseCharges(matcher.group("charges"));
			if (max > 0)
			{
				setMaxCharges(max);
				setCharges(max, "recharged to max");
			}
			return;
		}

		matcher = PARTIAL_RECHARGE.matcher(message);
		if (matcher.find())
		{
			setChargesFromText(matcher.group("charges"), "recharged");
			return;
		}

		matcher = CHECK.matcher(message);
		if (matcher.find())
		{
			setChargesFromText(matcher.group("charges"), "divined");
			return;
		}

		matcher = TELEPORT.matcher(message);
		if (matcher.find())
		{
			setChargesFromText(matcher.group("charges"), "teleport");
		}
	}

	private void setChargesFromText(String text, String source)
	{
		int charges = parseCharges(text);
		if (charges == UNKNOWN)
		{
			log.debug("Could not read sceptre charges from '{}' ({})", text, source);
			return;
		}
		setCharges(charges, source);
	}

	private void setCharges(int charges, String source)
	{
		sceptreCharges = charges;
		configManager.setConfiguration(CONFIG_GROUP, "sceptreCharges", charges);
		log.debug("Sceptre charges: {} of {} ({})", sceptreCharges, sceptreMaxCharges, source);
		recomputeWidget();
	}

	private void setMaxCharges(int max)
	{
		sceptreMaxCharges = max;
		configManager.setConfiguration(CONFIG_GROUP, "sceptreMaxCharges", max);
		recomputeWidget();
	}

	// Rebuilds the widget lines from the stored state. Runs only when something changes, not every frame.
	private void recomputeWidget()
	{
		overlay.setLines(buildWidgetLines());
		tintOverlay.setTint(buildTint());
		highlightOverlay.setHighlights(
				buildInventoryHighlightIds(),
				buildBankHighlightIds(),
				config.inventoryHighlightColor(),
				config.bankHighlightColor());
	}

	private List<String> buildWidgetLines()
	{
		List<String> lines = new ArrayList<>();

		if (sceptreCharges == UNKNOWN)
		{
			lines.add("Divine sceptre to read charges");
			return lines;
		}

		boolean staminaKnown = lastEnergyPercent >= 0;
		int stamina = lastEnergyPercent;
		boolean potionCarried = totalPotions(inventoryCounts) > 0;

		// Use or drink line, at most one. Use bones takes priority.
		if (inventoryCounts.bones > 0 && sceptreCharges < sceptreMaxCharges)
		{
			lines.add("Use bones");
		}
		else if (staminaKnown && stamina <= DRINK_CUTOFF && potionCarried)
		{
			int doses = Math.min(dosesNeeded(stamina), availableDoses(inventoryCounts));			lines.add("Drink " + doses + (doses == 1 ? " dose" : " doses"));
		}

		// Withdraw line, at most one. Withdraw bones takes priority over withdraw stamina.
		if (sceptreCharges <= config.sceptreThreshold().getCharges() && inventoryCounts.bones == 0)
		{
			if (!bankSeen || bankCounts.bones > 0)
			{
				lines.add("Withdraw bones");
			}
			else
			{
				lines.add("No bones in bank");
			}
		}
		else if (staminaKnown && stamina <= config.staminaThreshold() && !potionCarried)
		{
			lines.add(withdrawStaminaLine(dosesNeeded(stamina)));
		}

		if (lines.isEmpty())
		{
			lines.add("ALL STOCKED");
		}
		return lines;
	}

	// Returns the tint to draw, or null for none. Red takes priority over yellow.
	private Color buildTint()
	{
		if (sceptreCharges == UNKNOWN)
		{
			return null;
		}

		boolean staminaKnown = lastEnergyPercent >= 0;
		int stamina = lastEnergyPercent;

		boolean sceptreCritical = sceptreCharges <= config.sceptreThreshold().getCharges();
		boolean staminaCritical = staminaKnown && stamina < config.redStaminaLevel();
		if (sceptreCritical || staminaCritical)
		{
			return withOpacity(config.redTintColor(), config.redTintOpacity());
		}

		if (staminaKnown && stamina < config.staminaThreshold())
		{
			return withOpacity(config.yellowTintColor(), config.yellowTintOpacity());
		}

		return null;
	}

	// Inventory: energy potions at or below the drink cutoff, bones while the sceptre is below max.
	private Set<Integer> buildInventoryHighlightIds()
	{
		Set<Integer> ids = new HashSet<>();
		if (sceptreCharges == UNKNOWN)
		{
			return ids;
		}

		if (lastEnergyPercent >= 0 && lastEnergyPercent <= DRINK_CUTOFF)
		{
			ids.addAll(POTION_DOSES.keySet());
		}
		if (sceptreCharges < sceptreMaxCharges)
		{
			ids.add(BONE_FRAGMENTS);
		}
		return ids;
	}

	// Bank: only items that match a withdraw line. Nothing while the sceptre count is unknown.
	private Set<Integer> buildBankHighlightIds()
	{
		Set<Integer> ids = new HashSet<>();
		if (sceptreCharges == UNKNOWN)
		{
			return ids;
		}

		boolean withdrawBones = sceptreCharges <= config.sceptreThreshold().getCharges()
				&& inventoryCounts.bones == 0;
		if (withdrawBones)
		{
			ids.add(BONE_FRAGMENTS);
			return ids;
		}

		// Withdraw stamina matches when stamina is at or below the threshold and no potion is carried.
		boolean withdrawStamina = lastEnergyPercent >= 0
				&& lastEnergyPercent <= config.staminaThreshold()
				&& totalPotions(inventoryCounts) == 0;
		if (withdrawStamina)
		{
			int needed = Math.max(1, dosesNeeded(lastEnergyPercent));
			int required = config.showPartialPotions() ? needed : MAX_DOSES;
			for (Map.Entry<Integer, Integer> entry : POTION_DOSES.entrySet())
			{
				if (entry.getValue() >= required)
				{
					ids.add(entry.getKey());
				}
			}
		}
		return ids;
	}

	// Applies a 0 to 100 percentage as the color's alpha.
	private static Color withOpacity(Color color, int percent)
	{
		int alpha = Math.round(percent * 255f / 100f);
		return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
	}

	private String withdrawStaminaLine(int needed)
	{
		if (!bankSeen)
		{
			return "Withdraw stamina";
		}
		if (config.showPartialPotions())
		{
			return bankHasPotionWithAtLeast(needed) ? "Withdraw stamina" : "No potions in bank";
		}
		return bankCounts.potions[MAX_DOSES] > 0 ? "Withdraw stamina" : "No 4 dose potions in bank";
	}

	private boolean bankHasPotionWithAtLeast(int doses)
	{
		for (int d = Math.max(1, doses); d <= MAX_DOSES; d++)
		{
			if (bankCounts.potions[d] > 0)
			{
				return true;
			}
		}
		return false;
	}

	// Doses needed to reach no more than 100, capped at 4.
	private static int dosesNeeded(int stamina)
	{
		int doses = (FULL_ENERGY - stamina) / DOSE_AMOUNT;
		return Math.min(MAX_DOSES, Math.max(0, doses));
	}

	private static int totalPotions(ContainerCounts counts)
	{
		int total = 0;
		for (int d = 1; d <= MAX_DOSES; d++)
		{
			total += counts.potions[d];
		}
		return total;
	}

	// Doses you are carrying across all energy potions in the inventory.
	private static int availableDoses(ContainerCounts counts)
	{
		int total = 0;
		for (int d = 1; d <= MAX_DOSES; d++)
		{
			total += d * counts.potions[d];
		}
		return total;
	}

	// Counts bone fragments and energy potions by dose. Each potion stack adds its quantity to its dose count.
	private static ContainerCounts countItems(Item[] items)
	{
		ContainerCounts counts = new ContainerCounts();
		if (items == null)
		{
			return counts;
		}

		for (Item item : items)
		{
			if (item == null)
			{
				continue;
			}

			int id = item.getId();
			if (id == BONE_FRAGMENTS)
			{
				counts.bones += item.getQuantity();
			}
			else if (POTION_DOSES.containsKey(id))
			{
				counts.potions[POTION_DOSES.get(id)] += item.getQuantity();
			}
		}
		return counts;
	}

	// Accepts digits or the words one to ten. Returns UNKNOWN for anything else.
	private static int parseCharges(String text)
	{
		String trimmed = text.trim().toLowerCase(Locale.ROOT);
		try
		{
			return Integer.parseInt(trimmed);
		}
		catch (NumberFormatException e)
		{
			Integer word = WORD_NUMBERS.get(trimmed);
			return word == null ? UNKNOWN : word;
		}
	}

	@Provides
	F2pBodyRunecraftingConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(F2pBodyRunecraftingConfig.class);
	}

	// Bone fragment count, plus the number of potions at each dose count (index 1 to 4).
	private static class ContainerCounts
	{
		int bones;
		int[] potions = new int[5];

		@Override
		public String toString()
		{
			return "bones=" + bones
					+ ", 4-dose=" + potions[4]
					+ ", 3-dose=" + potions[3]
					+ ", 2-dose=" + potions[2]
					+ ", 1-dose=" + potions[1];
		}
	}
}
