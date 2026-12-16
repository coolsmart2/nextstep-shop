package nextstep.member.domain;

/** 회원 등급. */
public enum Grade {
    NORMAL,
    GOLD,
    VIP;

    /** 등급 할인을 적용한 금액을 돌려준다. 소수점 이하는 버린다. */
    public int applyDiscount(int amount) {
        return switch (this) {
            case NORMAL -> amount;
            case GOLD -> (int) (amount * 0.95);
            case VIP -> (int) (amount * 0.9);
        };
    }

    public boolean isVip() {
        return this == VIP;
    }
}
