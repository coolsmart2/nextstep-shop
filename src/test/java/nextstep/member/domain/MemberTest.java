package nextstep.member.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MemberTest {

    @Test
    void 가입한_회원의_이름은_입력한_이름이다() {
        Member member = Member.join("철수");

        assertThat(member.getName()).isEqualTo("철수");
    }

    @Test
    void 가입한_회원의_등급은_일반이다() {
        Member member = Member.join("철수");

        assertThat(member.getGrade()).isEqualTo(Grade.NORMAL);
    }

    @Test
    void 등급을_바꾸면_바꾼_등급이_된다() {
        Member member = Member.join("철수");

        member.changeGrade(Grade.VIP);

        assertThat(member.getGrade()).isEqualTo(Grade.VIP);
    }

    @Test
    void 골드_회원의_등급_할인은_5퍼센트다() {
        Member member = Member.join("철수");
        member.changeGrade(Grade.GOLD);

        assertThat(member.applyGradeDiscount(60_000)).isEqualTo(57_000);
    }

    @Test
    void VIP_회원의_등급_할인은_10퍼센트다() {
        Member member = Member.join("철수");
        member.changeGrade(Grade.VIP);

        assertThat(member.applyGradeDiscount(60_000)).isEqualTo(54_000);
    }

    @Test
    void 일반_회원은_등급_할인을_받지_않는다() {
        Member member = Member.join("철수");

        assertThat(member.applyGradeDiscount(60_000)).isEqualTo(60_000);
    }

    @Test
    void VIP_회원만_VIP다() {
        Member vip = Member.join("철수");
        vip.changeGrade(Grade.VIP);
        Member gold = Member.join("영희");
        gold.changeGrade(Grade.GOLD);
        Member normal = Member.join("민수");

        assertThat(vip.isVip()).isTrue();
        assertThat(gold.isVip()).isFalse();
        assertThat(normal.isVip()).isFalse();
    }
}
