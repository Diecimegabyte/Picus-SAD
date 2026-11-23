package picus.communications.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
class CommunicationConfiguration {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}