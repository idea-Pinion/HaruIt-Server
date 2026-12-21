package HaruIt.global.mail;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sesv2.SesV2Client;

import java.time.Duration;

@Configuration
@ConditionalOnProperty(prefix = "haruit.mail", name = "provider", havingValue = "ses")
public class SesConfig {

    // 자격 증명은 기본 체인에 맡긴다 → EC2에서는 인스턴스 역할(IMDSv2)을 쓰고, 키를 따로 두지 않는다
    @Bean
    public SesV2Client sesV2Client(@Value("${haruit.mail.ses.region:ap-northeast-2}") String region) {
        return SesV2Client.builder()
                .region(Region.of(region))
                // 재시도 포함 전체 10초 안에 끝나지 않으면 실패로 보고 로그만 남긴다
                .overrideConfiguration(c -> c.apiCallTimeout(Duration.ofSeconds(10)))
                .build();
    }
}
