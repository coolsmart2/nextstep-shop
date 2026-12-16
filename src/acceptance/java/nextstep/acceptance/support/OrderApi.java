package nextstep.acceptance.support;

import io.restassured.response.ExtractableResponse;
import io.restassured.response.Response;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;

public final class OrderApi {

    private OrderApi() {
    }

    /** 쿠폰 코드가 null이면 쿠폰 없이 주문한다. */
    public static ExtractableResponse<Response> 주문한다(Long 회원_id, List<Long> 상품_ids, List<Integer> 수량들, String 쿠폰_코드) {
        Map<String, Object> body = new HashMap<>();
        body.put("memberId", 회원_id);
        body.put("productIds", 상품_ids);
        body.put("quantities", 수량들);
        body.put("couponCode", 쿠폰_코드);
        return given().contentType(JSON).body(body)
                .when().post("/orders")
                .then().extract();
    }
}
