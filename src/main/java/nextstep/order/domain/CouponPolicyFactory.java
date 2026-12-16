package nextstep.order.domain;

import nextstep.coupon.domain.Coupon;

/** 저장된 쿠폰(종류 코드)을 적용 규칙으로 변환한다. */
public final class CouponPolicyFactory {

    private CouponPolicyFactory() {
    }

    /** 쿠폰이 null이면 NullPointerException이 난다. */
    public static CouponPolicy from(Coupon coupon) {
        return switch (coupon.getType()) {
            case 1 -> new FixedAmountCouponPolicy(coupon.getAmount());
            case 2 -> new FixedRateCouponPolicy(coupon.getRate());
            case 3 -> new FreeShippingCouponPolicy();
            default -> new NoEffectCouponPolicy();
        };
    }
}
