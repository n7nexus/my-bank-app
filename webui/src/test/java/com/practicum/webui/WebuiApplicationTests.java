package com.practicum.webui;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestOAuth2Config.class)
class WebuiApplicationTests {

	@Test
	void contextLoads() {
	}

}
