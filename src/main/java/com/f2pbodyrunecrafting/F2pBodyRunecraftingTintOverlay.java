package com.f2pbodyrunecrafting;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;

public class F2pBodyRunecraftingTintOverlay extends Overlay
{
    private final Client client;

    // Written by the plugin on the client thread, read by render on the render thread.
    private volatile Color tint = null;

    @Inject
    public F2pBodyRunecraftingTintOverlay(Client client)
    {
        this.client = client;
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ABOVE_WIDGETS);
        setPriority(OverlayPriority.LOW);
    }

    public void setTint(Color newTint)
    {
        tint = newTint;
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        Color current = tint;
        if (client.getGameState() != GameState.LOGGED_IN || current == null)
        {
            return null;
        }

        // Covers the whole game canvas
        graphics.setColor(current);
        graphics.fillRect(0, 0, client.getCanvasWidth(), client.getCanvasHeight());
        return null;
    }
}