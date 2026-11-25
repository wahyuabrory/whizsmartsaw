package com.grandwhiz.spk.util;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.swing.SwingUtilities;

/**
 * Event bus ringan berbasis Swing EDT untuk sinkronisasi pembaruan data antarpanel.
 */
public final class AppEventBus {

    public enum EventType {
        PERIOD_CHANGED,
        CRITERIA_UPDATED,
        ALTERNATIVES_UPDATED,
        SCORES_UPDATED,
        CALCULATION_UPDATED,
        USERS_UPDATED
    }

    @FunctionalInterface
    public interface EventListener {
        void onEvent(EventType eventType);
    }

    private static final Map<EventType, List<EventListener>> LISTENERS = new EnumMap<>(EventType.class);

    static {
        for (EventType type : EventType.values()) {
            LISTENERS.put(type, new CopyOnWriteArrayList<>());
        }
    }

    private AppEventBus() {
    }

    public static void subscribe(EventType type, EventListener listener) {
        if (type == null || listener == null) {
            return;
        }
        List<EventListener> list = LISTENERS.get(type);
        if (!list.contains(listener)) {
            list.add(listener);
        }
    }

    public static void unsubscribe(EventType type, EventListener listener) {
        if (type == null || listener == null) {
            return;
        }
        LISTENERS.get(type).remove(listener);
    }

    public static void publish(EventType type) {
        if (type == null) {
            return;
        }
        List<EventListener> snapshot = List.copyOf(LISTENERS.get(type));
        Runnable dispatcher = () -> {
            for (EventListener listener : snapshot) {
                listener.onEvent(type);
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            dispatcher.run();
        } else {
            SwingUtilities.invokeLater(dispatcher);
        }
    }

    public static void clearAll() {
        for (List<EventListener> list : LISTENERS.values()) {
            list.clear();
        }
    }
}
