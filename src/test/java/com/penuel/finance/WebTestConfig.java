package com.penuel.finance;

import static org.mockito.Mockito.mock;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import com.penuel.finance.auth.LoginSessionRepository;
import com.penuel.finance.auth.SecurityConfig;

/** The real security rules for controller tests, with a fake session table because they have no database. */
@TestConfiguration(proxyBeanMethods = false)
@Import(SecurityConfig.class)
public class WebTestConfig {

    @Bean
    LoginSessionRepository loginSessionRepository() {
        return mock(LoginSessionRepository.class);
    }
}
