package com.f2pbodyrunecrafting;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;

public class F2pBodyRunecraftingHighlightOverlay extends Overlay
{
    private static final Stroke OUTLINE = new BasicStroke(2);

    private final Client client;

    // Written by the plugin on the client thread, read by render on the render thread.
    private volatile Set<Integer> inventoryIds = Set.of();
    private volatile Set<Integer> bankIds = Set.of();
    private volatile Color inventoryColor = Color.RED;
    private volatile Color bankColor = Color.RED;

    @Inject
    public F2pBodyRunecraftingHighlightOverlay(Client client)
    {
        this.client = client;
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ABOVE_WIDGETS);
        setPriority(OverlayPriority.LOW);
    }

    // Colors are stored fully opaque, as the spec requires.
    public void setHighlights(Set<Integer> inventory, Set<Integer> bank, Color inventoryHighlight, Color bankHighlight)
    {
        inventoryIds = Set.copyOf(inventory);
        bankIds = Set.copyOf(bank);
        inventoryColor = opaque(inventoryHighlight);
        bankColor = opaque(bankHighlight);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (client.getGameState() != GameState.LOGGED_IN)
        {
            return null;
        }

        drawOutlines(graphics, client.getWidget(InterfaceID.Inventory.ITEMS), inventoryIds, inventoryColor);

        // Bank highlights only while the bank is open.
        Widget bank = client.getWidget(InterfaceID.Bankmain.ITEMS);
        if (bank != null && !bank.isHidden())
        {
            drawOutlines(graphics, bank, bankIds, bankColor);
        }
        return null;
    }

    private static void drawOutlines(Graphics2D graphics, Widget container, Set<Integer> ids, Color color)
    {
        if (container == null || container.isHidden() || ids.isEmpty())
        {
            return;
        }

        Widget[] items = container.getDynamicChildren();
        if (items == null)
        {
            return;
        }

        graphics.setColor(color);
        graphics.setStroke(OUTLINE);
        for (Widget item : items)
        {
            // Skip empty slots and placeholders (quantity 0).
            if (item == null || item.getItemQuantity() <= 0 || !ids.contains(item.getItemId()))
            {
                continue;
            }

            Rectangle bounds = item.getBounds();
            if (bounds != null)
            {
                graphics.drawRect(bounds.x, bounds.y, bounds.width - 1, bounds.height - 1);
            }
        }
    }

    private static Color opaque(Color color)
    {
        return new Color(color.getRed(), color.getGreen(), color.getBlue());
    }
}