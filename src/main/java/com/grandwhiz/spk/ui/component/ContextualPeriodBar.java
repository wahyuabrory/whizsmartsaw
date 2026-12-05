package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.SessionContext;
import java.awt.Dimension;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.miginfocom.swing.MigLayout;

/**
 * Pemilih periode evaluasi kontekstual yang disematkan langsung pada panel terkait (EV-04),
 * menyinkronkan periode aktif di {@link SessionContext} tanpa selector di topbar shell.
 */
public class ContextualPeriodBar extends JPanel {

    private final JComboBox<EvaluationPeriod> periodCombo = new JComboBox<>();
    private final Runnable onPeriodSelected;
    private boolean updating;

    public ContextualPeriodBar(String labelText, Runnable onPeriodSelected) {
        this.onPeriodSelected = onPeriodSelected;
        setLayout(new MigLayout("fillx, novisualpadding, insets 0", "[pref!]8[180:280:360, grow]", "[center]"));
        setOpaque(false);

        JLabel lb = new JLabel(labelText);
        lb.setForeground(ThemePalette.TEXT_SECONDARY);
        lb.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        FormInputUtil.bindFieldLabel(lb, periodCombo);

        periodCombo.setMinimumSize(new Dimension(0, 34));
        periodCombo.setPreferredSize(new Dimension(280, 34));
        periodCombo.putClientProperty(FlatClientProperties.STYLE, "arc:10;font:12");
        periodCombo.addActionListener(e -> {
            if (updating) {
                return;
            }
            if (periodCombo.getSelectedItem() instanceof EvaluationPeriod period) {
                SessionContext.setActivePeriod(period);
                AppEventBus.publish(EventType.PERIOD_CHANGED);
                if (this.onPeriodSelected != null) {
                    this.onPeriodSelected.run();
                }
            }
        });

        add(lb);
        add(periodCombo, "wmin 0, growx");
    }

    public EvaluationPeriod reloadAndSyncSelection() {
        updating = true;
        try {
            List<EvaluationPeriod> periods = ServiceRegistry.getInstance().getEvaluationService().listAllPeriods();
            EvaluationPeriod current = SessionContext.getActivePeriod();
            periodCombo.removeAllItems();
            EvaluationPeriod match = null;
            for (EvaluationPeriod p : periods) {
                periodCombo.addItem(p);
                if (current != null && p.id() == current.id()) {
                    match = p;
                }
            }
            if (match == null && !periods.isEmpty()) {
                match = periods.getFirst();
            }
            if (match != null) {
                periodCombo.setSelectedItem(match);
                SessionContext.setActivePeriod(match);
            } else {
                SessionContext.setActivePeriod(null);
            }
            return match;
        } finally {
            updating = false;
        }
    }

    public EvaluationPeriod getSelectedPeriod() {
        return periodCombo.getSelectedItem() instanceof EvaluationPeriod p ? p : null;
    }

    public JComboBox<EvaluationPeriod> getComboBox() {
        return periodCombo;
    }
}
