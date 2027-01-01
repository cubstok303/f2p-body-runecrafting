package com.f2pbodyrunecrafting;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;
import net.runelite.client.ui.overlay.components.ComponentConstants;
import net.runelite.client.ui.overlay.components.TitleComponent;
import java.awt.FontMetrics;
import java.awt.Rectangle;

import javax.inject.Inject;
import java.awt.*;
import java.util.List;

public class F2pBodyRunecraftingOverlay extends OverlayPanel
{
    private static final String TITLE = "f2p Solo Body Tiaras";

    // Keeps the panel wide enough that centered text has room to sit in the middle.
    private static final int PANEL_WIDTH = 160;

    private final Client client;

    // Written by the plugin on the client thread, read by render on the render thread.
    private volatile List<String> lines = List.of();
    private final TitleComponent header;

    @Inject
    public F2pBodyRunecraftingOverlay(Client client)
    {
        this.client = client;

        this.header = TitleComponent.builder()
                .text(TITLE)
                .color(Color.WHITE)
                .build();
        setPosition(OverlayPosition.DYNAMIC);
        setPreferredPosition(OverlayPosition.BOTTOM_RIGHT);
        setPriority(OverlayPriority.HIGH);
        setLayer(OverlayLayer.ABOVE_WIDGETS);
        setMovable(true);
        panelComponent.setBackgroundColor(ComponentConstants.STANDARD_BACKGROUND_COLOR);
        panelComponent.setPreferredSize(new Dimension(PANEL_WIDTH, 0));
    }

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
        panelComponent.getChildren().add(header);
        for (String line : current)
        {
            panelComponent.getChildren().add(centeredText(line));
        }

        Dimension size = super.render(graphics);
        if (size != null)
        {
            drawHeaderUnderline(graphics);
        }
        return size;
    }

    // Draws a 1 pixel line under the header text, centered on the text's width.
    private void drawHeaderUnderline(Graphics2D graphics)
    {
        Rectangle bounds = header.getBounds();
        FontMetrics metrics = graphics.getFontMetrics();
        int textWidth = metrics.stringWidth(TITLE);
        int x = bounds.x + (bounds.width - textWidth) / 2;
        int y = bounds.y + metrics.getHeight() - 1;
        graphics.setColor(Color.WHITE);
        graphics.drawLine(x, y, x + textWidth, y);
    }

    private static TitleComponent centeredText(String text)
    {
        return TitleComponent.builder()
                .text(text)
                .color(Color.WHITE)
                .build();
    }
}