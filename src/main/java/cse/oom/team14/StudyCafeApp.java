package cse.oom.team14;

import cse.oom.team14.common.singleton.DataManager;
import cse.oom.team14.pricing.HourlyStrategy;
import cse.oom.team14.pricing.NightDiscountStrategy;
import cse.oom.team14.pricing.NightPricingPolicy;
import cse.oom.team14.pricing.PeriodPassStrategy;
import cse.oom.team14.pricing.PricingService;
import cse.oom.team14.ui.StudyCafeFrame;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import javax.swing.SwingUtilities;

public class StudyCafeApp {
    public static void main(String[] args) {
        PricingService pricing = new PricingService(List.of(
                new NightDiscountStrategy(new NightPricingPolicy(ZoneId.of("Asia/Seoul"),
                        LocalTime.of(22, 0), LocalTime.of(6, 0), 20)),
                new HourlyStrategy(),
                new PeriodPassStrategy()));

        SwingUtilities.invokeLater(() -> {
            StudyCafeFrame frame = new StudyCafeFrame(DataManager.getInstance(), pricing);
            frame.setSize(1080, 620);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
