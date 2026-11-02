package com.pina.mkt_api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Liga as tarefas com @Scheduled (ver CalendarPublishRetryJob).
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
