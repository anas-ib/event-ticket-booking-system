package com.ibrahimanas.ticketing.common;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Provides the application clock so time-based rules can be tested deterministically. */
@Configuration
public class ClockConfig {
    /** @return the system clock in UTC; tests replace it with {@code Clock.fixed(...)}. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
