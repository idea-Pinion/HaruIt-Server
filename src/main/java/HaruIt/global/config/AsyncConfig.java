package HaruIt.global.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Slf4j
@Configuration
@EnableAsync
public class AsyncConfig {
    public static final String MAIL_EXECUTOR = "mailExecutor";

    @Bean(name = MAIL_EXECUTOR)
    public ThreadPoolTaskExecutor mailExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("mail-");
        // 대기열이 가득 차면 요청 스레드에서 대신 보내지 않고 버린다.
        // (CallerRunsPolicy를 쓰면 다시 요청 스레드가 SMTP를 기다리게 된다.) 사용자는 1분 뒤 재요청할 수 있다.
        executor.setRejectedExecutionHandler((task, pool) ->
                log.warn("메일 발송 대기열이 가득 차 발송을 건너뜁니다."));
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(10);
        return executor;
    }
}
