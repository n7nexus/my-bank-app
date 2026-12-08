package com.practicum.cash;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration;

@ImportAutoConfiguration(exclude = LiquibaseAutoConfiguration.class)
class CashApplicationTests {

	@Test
	void contextLoads() {
	}

}
