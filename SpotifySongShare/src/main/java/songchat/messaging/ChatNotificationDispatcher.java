package songchat.messaging;

import songchat.catalog.SongTrack;
import songchat.notifications.ActivityObserver;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages ActivityObserver subscribers and broadcasts song-sharing, unsend, and block alerts.
 */
public class ChatNotificationDispatcher {
    private final List<ActivityObserver> observers = new ArrayList<>();

    public void addObserver(ActivityObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removeObserver(ActivityObserver observer) {
        observers.remove(observer);
    }

    public void notifySongShared(String senderName, String recipientName, SongTrack track, String caption) {
        for (ActivityObserver observer : observers) {
            observer.onSongShared(senderName, recipientName, track, caption);
        }
    }

    public void notifySongRetracted(String senderName, String recipientName, SongTrack track) {
        for (ActivityObserver observer : observers) {
            observer.onSongRetracted(senderName, recipientName, track);
        }
    }

    public void notifySystemAlert(String targetUsername, String alertMessage) {
        for (ActivityObserver observer : observers) {
            observer.onSystemAlert(targetUsername, alertMessage);
        }
    }
}