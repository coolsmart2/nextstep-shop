package nextstep.acceptance.support;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * 인수 테스트에서는 현재 날짜를 평일(월요일)로 고정한다.
 * 일요일 할인이 시나리오 금액을 실행 요일에 따라 바꾸지 않도록 하기 위해서다.
 */
@Configuration
public class AcceptanceClockConfig {

    @Bean
    @Primary
    public Clock acceptanceClock() {
        ZoneId zone = ZoneId.systemDefault();
        return Clock.fixed(LocalDate.of(2026, 12, 14).atStartOfDay(zone).toInstant(), zone);
    }
}
