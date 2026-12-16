package nextstep.product.domain;

import org.junit.jupiter.api.Test;

import static nextstep.fixture.ProductBuilder.aProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductTest {

    @Test
    void 재고가_수량보다_적으면_재고_부족_예외가_난다() {
        Product product = aProduct().stock(1).build();

        assertThatThrownBy(() -> product.checkStock(2))
                .isExactlyInstanceOf(RuntimeException.class)
                .hasMessage("재고 부족");
    }

    @Test
    void 재고와_수량이_같으면_예외가_나지_않는다() {
        Product product = aProduct().stock(2).build();

        assertThatCode(() -> product.checkStock(2)).doesNotThrowAnyException();
    }

    @Test
    void 금액은_단가에_수량을_곱한_값이다() {
        Product product = aProduct().price(10_000).build();

        assertThat(product.calculatePrice(3)).isEqualTo(30_000);
    }

    @Test
    void 재고를_차감하면_남은_재고가_줄어든다() {
        Product product = aProduct().stock(5).build();

        product.decreaseStock(3);

        assertThat(product.getStock()).isEqualTo(2);
    }

    @Test
    void 재고_차감은_음수가_되어도_막지_않는다() {
        Product product = aProduct().stock(5).build();

        product.decreaseStock(3);
        product.decreaseStock(4);

        assertThat(product.getStock()).isEqualTo(-2);
    }
}
