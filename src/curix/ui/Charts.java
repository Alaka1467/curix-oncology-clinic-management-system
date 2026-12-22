package curix.ui;

import java.awt.*;
import javax.swing.*;

/** Tiny bar chart (no external libraries). */
final class Charts {
    private Charts() {}

    static JComponent bars(String[] labels, int[] values, Color color) {
        return new JComponent() {
            { setPreferredSize(new Dimension(320, 150)); }
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight(), n = values.length;
                int max = 1; for (int v : values) max = Math.max(max, v);
                int slot = w / n, bw = Math.max(10, slot - 14);
                g.setFont(Ui.BASE.deriveFont(11f));
                for (int i = 0; i < n; i++) {
                    int bh = (int) ((h - 38) * (values[i] / (double) max));
                    int x = i * slot + (slot - bw) / 2, y = h - 22 - bh;
                    g.setColor(color); g.fillRoundRect(x, y, bw, Math.max(bh, 2), 6, 6);
                    g.setColor(Ui.TEXT);
                    String v = String.valueOf(values[i]);
                    g.drawString(v, x + (bw - g.getFontMetrics().stringWidth(v)) / 2, y - 3);
                    g.setColor(Ui.MUTED);
                    g.drawString(labels[i], x + (bw - g.getFontMetrics().stringWidth(labels[i])) / 2, h - 6);
                }
                g.dispose();
            }
        };
    }
}
