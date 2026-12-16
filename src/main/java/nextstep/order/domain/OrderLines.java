package nextstep.order.domain;

import java.util.List;

/** 주문 항목 일급 컬렉션. 입력 순서를 유지하며 재고 확인·총액 계산·재고 차감을 분리한다. */
public final class OrderLines {

    private final List<OrderLine> lines;

    public OrderLines(List<OrderLine> lines) {
        this.lines = List.copyOf(lines);
    }

    public void checkStocks() {
        for (OrderLine line : lines) {
            line.checkStock();
        }
    }

    public int originalTotal() {
        return lines.stream()
                .mapToInt(OrderLine::price)
                .sum();
    }

    public void decreaseStocks() {
        for (OrderLine line : lines) {
            line.decreaseStock();
        }
    }
}
