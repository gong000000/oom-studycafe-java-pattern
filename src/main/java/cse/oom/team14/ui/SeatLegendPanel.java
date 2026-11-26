package cse.oom.team14.ui;

import cse.oom.team14.seat.state.SeatState;
import cse.oom.team14.seat.state.SeatStates;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** 좌석 상태 범례를 표시한다. */
final class SeatLegendPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    SeatLegendPanel() {
        super(new GridLayout(0, 1, 2, 2));
        setBorder(BorderFactory.createTitledBorder("좌석 범례"));
        for (SeatState state : SeatStates.all()) {
            add(new JLabel(state.status().label(), new ColorIcon(SeatPalette.of(state.status())), SwingConstants.LEFT));
        }
    }

    private static final class ColorIcon implements Icon {
        private static final int SIZE = 14;
        private final Color color;

        ColorIcon(Color color) {
            this.color = color;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            g.setColor(color);
            g.fillRect(x, y, SIZE, SIZE);
            g.setColor(Color.DARK_GRAY);
            g.drawRect(x, y, SIZE - 1, SIZE - 1);
        }
        @Override public int getIconWidth() { return SIZE; }
        @Override public int getIconHeight() { return SIZE; }
    }
}
