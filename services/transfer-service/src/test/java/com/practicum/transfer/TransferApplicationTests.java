package com.practicum.transfer;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {"spring.config.import="})
@ImportAutoConfiguration(exclude = LiquibaseAutoConfiguration.class)
class TransferApplicationTests {

	@Test
	void contextLoads() {
	}

}
