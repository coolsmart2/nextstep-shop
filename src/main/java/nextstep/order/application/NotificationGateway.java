package nextstep.order.application;

/** 주문 알림 경계. 구현체는 메일 등으로 사용자에게 알린다. */
public interface NotificationGateway {

    void send(String to, String content);
}
