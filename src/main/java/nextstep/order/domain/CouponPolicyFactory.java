package nextstep.order.domain;

import nextstep.coupon.domain.Coupon;

import java.util.Map;
import java.util.function.Function;

/** 저장된 쿠폰(종류 코드)을 적용 규칙으로 변환하는 레지스트리. */
public final class CouponPolicyFactory {

    private static final Function<Coupon, CouponPolicy> NO_EFFECT = coupon -> new NoEffectCouponPolicy();

    private final Map<Integer, Function<Coupon, CouponPolicy>> creators;

    /** 기본 쿠폰 3종(정액, 정률, 무료 배송)이 등록된 팩토리. */
    public CouponPolicyFactory() {
        this(Map.of(
                1, coupon -> new FixedAmountCouponPolicy(coupon.getAmount()),
                2, coupon -> new FixedRateCouponPolicy(coupon.getRate()),
                3, coupon -> new FreeShippingCouponPolicy()
        ));
    }

    public CouponPolicyFactory(Map<Integer, Function<Coupon, CouponPolicy>> creators) {
        this.creators = Map.copyOf(creators);
    }

    /** 쿠폰이 null이면 NullPointerException이 난다. */
    public CouponPolicy create(Coupon coupon) {
        Function<Coupon, CouponPolicy> creator = creators.getOrDefault(coupon.getType(), NO_EFFECT);
        return creator.apply(coupon);
    }
}
