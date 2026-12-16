package nextstep.order.domain;

import nextstep.product.domain.Product;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderLinesTest {

    @Test
    void 여러_상품의_할인_전_총액을_합산한다() {
        OrderLines lines = new OrderLines(List.of(
                new OrderLine(new Product("키보드", 30_000, 10), 2),
                new OrderLine(new Product("마우스", 15_000, 5), 1)
        ));

        assertThat(lines.originalTotal()).isEqualTo(75_000);
    }

    @Test
    void 모든_상품의_재고가_충분하면_재고_확인을_통과한다() {
        OrderLines lines = new OrderLines(List.of(
                new OrderLine(new Product("키보드", 30_000, 2), 2),
                new OrderLine(new Product("마우스", 15_000, 1), 1)
        ));

        assertThatCode(lines::checkStocks).doesNotThrowAnyException();
    }

    @Test
    void 재고가_부족한_상품이_하나만_있어도_예외가_발생한다() {
        OrderLines lines = new OrderLines(List.of(
                new OrderLine(new Product("키보드", 30_000, 10), 1),
                new OrderLine(new Product("마우스", 15_000, 1), 2)
        ));

        assertThatThrownBy(lines::checkStocks)
                .isInstanceOf(RuntimeException.class)
                .hasMessage("재고 부족");
    }

    @Test
    void 모든_상품의_재고를_주문_수량만큼_차감한다() {
        Product keyboard = new Product("키보드", 30_000, 10);
        Product mouse = new Product("마우스", 15_000, 5);
        OrderLines lines = new OrderLines(List.of(
                new OrderLine(keyboard, 2),
                new OrderLine(mouse, 3)
        ));

        lines.decreaseStocks();

        assertThat(keyboard.getStock()).isEqualTo(8);
        assertThat(mouse.getStock()).isEqualTo(2);
    }

    @Test
    void 동일_상품이_중복_입력되면_라인별로_재고를_확인하고_순차_차감한다() {
        Product keyboard = new Product("키보드", 10_000, 3);
        OrderLines lines = new OrderLines(List.of(
                new OrderLine(keyboard, 2),
                new OrderLine(keyboard, 2)
        ));

        lines.checkStocks();
        assertThat(lines.originalTotal()).isEqualTo(40_000);

        lines.decreaseStocks();
        assertThat(keyboard.getStock()).isEqualTo(-1);
    }
}
