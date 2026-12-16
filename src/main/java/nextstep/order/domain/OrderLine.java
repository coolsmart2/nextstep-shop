package nextstep.order.domain;

import nextstep.product.domain.Product;

/** 주문 항목 한 줄(상품과 수량). */
public record OrderLine(Product product, int quantity) {

    public void checkStock() {
        product.checkStock(quantity);
    }

    public int price() {
        return product.calculatePrice(quantity);
    }

    public void decreaseStock() {
        product.decreaseStock(quantity);
    }
}
