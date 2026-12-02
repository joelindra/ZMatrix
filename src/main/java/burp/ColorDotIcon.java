package burp;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;

public class ColorDotIcon implements Icon {

    private final Color color;
    private final int size = 12;

    public ColorDotIcon(String name) {
        String value;
        switch (name == null ? "" : name) {
            case "red": value="#ff2a4b"; break;
            case "orange": value="#ff7300"; break;
            case "yellow": value="#ffd700"; break;
            case "green": value="#10b981"; break;
            case "teal": value="#00f2c3"; break;
            case "mint": value="#00ff9d"; break;
            case "cyan": value="#00d9ff"; break;
            case "blue": value="#0099ff"; break;
            case "navy": value="#1b49ff"; break;
            case "indigo": value="#6366f1"; break;
            case "purple": value="#b026ff"; break;
            case "magenta": value="#ff00a0"; break;
            case "coral": case "pink": value="#ff4d6d"; break;
            case "amber": value="#f59e0b"; break;
            default: value="#9ca3af";
        }
        color = Color.decode(value);
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(color);
        // Draw filled circle
        g2.fillOval(x, y + 1, size, size);
        // Draw thin border
        g2.setColor(color.darker());
        g2.drawOval(x, y + 1, size, size);
        g2.dispose();
    }

    @Override
    public int getIconWidth() {
        return size + 4;
    }

    @Override
    public int getIconHeight() {
        return size;
    }
}
