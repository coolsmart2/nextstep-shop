package nextstep.fake;

import nextstep.order.application.PaymentGateway;

import java.util.ArrayList;
import java.util.List;

/** 결제 요청을 기록만 하는 대역. 실제 결제는 하지 않는다. */
public class SpyPaymentGateway implements PaymentGateway {

    private final List<Payment> payments = new ArrayList<>();

    @Override
    public void pay(String cardNo, int amount) {
        payments.add(new Payment(cardNo, amount));
    }

    public List<Payment> payments() {
        return List.copyOf(payments);
    }

    public record Payment(String cardNo, int amount) {
    }
}
