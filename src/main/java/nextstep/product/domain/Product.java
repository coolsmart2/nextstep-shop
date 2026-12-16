package nextstep.product.domain;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private int price;

    private int stock;

    public Product(String name, int price, int stock) {
        this.name = name;
        this.price = price;
        this.stock = stock;
    }

    /** 재고가 수량보다 적으면 예외를 던진다. */
    public void checkStock(int quantity) {
        if (stock < quantity) throw new RuntimeException("재고 부족");
    }

    /** 단가에 수량을 곱한 금액을 돌려준다. */
    public int calculatePrice(int quantity) {
        return price * quantity;
    }

    /** 재고를 차감한다. 차감 결과가 음수여도 막지 않는다. */
    public void decreaseStock(int quantity) {
        this.stock -= quantity;
    }
}
