package nextstep.acceptance.steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.ExtractableResponse;
import io.restassured.response.Response;
import nextstep.acceptance.support.OrderApi;
import nextstep.acceptance.support.ProductApi;
import nextstep.acceptance.support.ScenarioContext;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** 스텝 정의 객체는 시나리오마다 새로 만들어지므로 주문 응답을 필드에 둔다. */
public class OrderSteps {

    private final ScenarioContext context;

    private ExtractableResponse<Response> 주문_응답;

    public OrderSteps(ScenarioContext context) {
        this.context = context;
    }

    @When("회원 {string}(이)(가) 상품 {string}(을)(를) {int}개 쿠폰 없이 주문한다")
    public void 쿠폰_없이_주문한다(String 회원_이름, String 상품_이름, int 수량) {
        주문한다(회원_이름, 상품_이름, 수량, null);
    }

    @When("회원 {string}(이)(가) 상품 {string}(을)(를) {int}개 쿠폰 {string}(을)(를) 사용해 주문한다")
    public void 쿠폰을_사용해_주문한다(String 회원_이름, String 상품_이름, int 수량, String 쿠폰_코드) {
        주문한다(회원_이름, 상품_이름, 수량, 쿠폰_코드);
    }

    @Then("주문 금액은 {int}원이다")
    public void 주문_금액(int 금액) {
        assertThat(주문_응답.statusCode()).as("주문 응답").isEqualTo(200);
        assertThat(주문_응답.jsonPath().getInt("total")).as("주문 금액").isEqualTo(금액);
    }

    @Then("주문은 {string} 사유로 거절된다")
    public void 주문_거절(String 사유) {
        assertThat(주문_응답.statusCode()).as("주문 응답").isEqualTo(400);
        assertThat(주문_응답.jsonPath().getString("message")).as("거절 사유").isEqualTo(사유);
    }

    @Then("상품 {string}의 재고는 {int}개이다")
    public void 상품_재고(String 상품_이름, int 재고) {
        Integer 조회한_재고 = ProductApi.이름으로_찾는다(상품_이름, "stock");
        assertThat(조회한_재고).as("상품 \"" + 상품_이름 + "\"의 재고").isEqualTo(재고);
    }

    private void 주문한다(String 회원_이름, String 상품_이름, int 수량, String 쿠폰_코드) {
        Long 회원_id = context.회원(회원_이름);
        Long 상품_id = ProductApi.이름으로_id를_찾는다(상품_이름);
        주문_응답 = OrderApi.주문한다(회원_id, List.of(상품_id), List.of(수량), 쿠폰_코드);
    }
}
