package picus.identity.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration(proxyBeanMethods = false)
class NotificationMailConfiguration {

    @Bean(defaultCandidate = false)
    ThreadPoolTaskExecutor notificationMailExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(128);
        executor.setThreadNamePrefix("picus-notification-mail-");
        return executor;
    }

    // Coda riservata ai reset: avvisi in massa non possono scartare un link già salvato (#229).
    @Bean(defaultCandidate = false)
    ThreadPoolTaskExecutor resetMailExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(64);
        executor.setThreadNamePrefix("picus-reset-mail-");
        return executor;
    }
}
