package com.f2pbodyrunecrafting;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.List;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.ComponentConstants;

public class F2pBodyRunecraftingOverlay extends OverlayPanel
{
    private final Client client;

    // Written by the plugin on the client thread, read by render on the render thread.
    private volatile List<String> lines = List.of();

    @Inject
    public F2pBodyRunecraftingOverlay(Client client)
    {
        this.client = client;
        setPosition(OverlayPosition.DYNAMIC);
        setPreferredPosition(OverlayPosition.BOTTOM_RIGHT);
        setPriority(OverlayPriority.HIGH);
        setLayer(OverlayLayer.ABOVE_WIDGETS);
        setMovable(true);
        panelComponent.setBackgroundColor(ComponentConstants.STANDARD_BACKGROUND_COLOR);    }

    // Called only when the state changes. Stores the lines; the panel is built during render.
    public void setLines(List<String> newLines)
    {
        lines = List.copyOf(newLines);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (client.getGameState() != GameState.LOGGED_IN)
        {
            return null;
        }

        List<String> current = lines;
        if (current.isEmpty())
        {
            return null;
        }

        // Only the render thread touches the panel's children, so the list is never changed mid-draw.
        panelComponent.getChildren().clear();
        for (String line : current)
        {
            panelComponent.getChildren().add(LineComponent.builder()
                    .left(line)
                    .leftColor(Color.WHITE)
                    .build());
        }

        Dimension size = super.render(graphics);
        if (size != null)
        {
            // Thin 1 pixel black border around the panel
            graphics.setColor(Color.BLACK);
            graphics.drawRect(0, 0, size.width - 1, size.height - 1);
        }
        return size;
    }
}