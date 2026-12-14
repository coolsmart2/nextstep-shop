package nextstep.order.infra;

import lombok.extern.slf4j.Slf4j;
import nextstep.order.application.NotificationGateway;
import org.springframework.stereotype.Component;

/** 이메일 발송. 실제 발송 대신 로그만 남긴다. */
@Slf4j
@Component
public class EmailSender implements NotificationGateway {

    @Override
    public void send(String to, String content) {
        log.info("[이메일] 받는사람={}, 내용={}", to, content);
    }
}
