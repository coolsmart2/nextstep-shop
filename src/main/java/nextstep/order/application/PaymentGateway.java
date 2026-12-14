package nextstep.order.application;

/** 결제 요청 경계. 구현체는 외부 결제 시스템을 호출한다. */
public interface PaymentGateway {

    void pay(String cardNo, int amount);
}
