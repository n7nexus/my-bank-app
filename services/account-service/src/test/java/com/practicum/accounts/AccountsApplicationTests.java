package com.practicum.accounts;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration;

@ImportAutoConfiguration(exclude = LiquibaseAutoConfiguration.class)
class AccountsApplicationTests {

	@Test
	void contextLoads() {
	}

}
