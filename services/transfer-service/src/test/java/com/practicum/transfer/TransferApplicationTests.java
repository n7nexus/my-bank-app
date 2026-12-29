package com.practicum.transfer;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration;

@ImportAutoConfiguration(exclude = LiquibaseAutoConfiguration.class)
class TransferApplicationTests {

	@Test
	void contextLoads() {
	}

}
