package nextstep.fake;

import nextstep.order.application.NotificationGateway;

import java.util.ArrayList;
import java.util.List;

/** 알림 요청을 기록만 하는 대역. 실제 발송은 하지 않는다. */
public class SpyNotificationGateway implements NotificationGateway {

    private final List<Notification> notifications = new ArrayList<>();

    @Override
    public void send(String to, String content) {
        notifications.add(new Notification(to, content));
    }

    public List<Notification> notifications() {
        return List.copyOf(notifications);
    }

    public record Notification(String to, String content) {
    }
}
