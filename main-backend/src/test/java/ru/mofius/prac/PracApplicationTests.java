package ru.mofius.prac;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "farm.sensors-enabled=false")
class PracApplicationTests {

	@Test
	void contextLoads() {
	}

}
