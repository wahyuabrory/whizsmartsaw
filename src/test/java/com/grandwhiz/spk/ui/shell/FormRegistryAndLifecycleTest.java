package com.grandwhiz.spk.ui.shell;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class FormRegistryAndLifecycleTest {

    public static class TrackingForm extends BaseForm {
        private static final AtomicInteger RECEIVED_COUNT = new AtomicInteger(0);

        public TrackingForm() {
            subscribeEvent(EventType.PERIOD_CHANGED, e -> RECEIVED_COUNT.incrementAndGet());
            subscribeEvent(EventType.CALCULATION_UPDATED, e -> RECEIVED_COUNT.incrementAndGet());
        }
    }

    @AfterEach
    void tearDown() {
        FormRegistry.clear();
        AppEventBus.clearAll();
        TrackingForm.RECEIVED_COUNT.set(0);
    }

    @Test
    void formRegistryClearDisposesEventBusListenersAcrossSessions() throws Exception {
        TrackingForm.RECEIVED_COUNT.set(0);
        AppEventBus.clearAll();
        FormRegistry.clear();

        SwingUtilities.invokeAndWait(() -> FormRegistry.getForm(TrackingForm.class));

        AppEventBus.publish(EventType.PERIOD_CHANGED);
        SwingUtilities.invokeAndWait(() -> { });
        assertEquals(1, TrackingForm.RECEIVED_COUNT.get());

        // Simulasi reset FormRegistry saat login / logout agar panel lama tidak menumpuk listener
        SwingUtilities.invokeAndWait(FormRegistry::clear);

        AppEventBus.publish(EventType.PERIOD_CHANGED);
        AppEventBus.publish(EventType.CALCULATION_UPDATED);
        SwingUtilities.invokeAndWait(() -> { });
        assertEquals(1, TrackingForm.RECEIVED_COUNT.get(),
                "Listener panel lama tidak boleh tetap menerima event setelah FormRegistry.clear()");
    }
}
