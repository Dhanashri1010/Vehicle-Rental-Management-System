package com.rental.vehicle_service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.security.SecureRandom;
import java.util.Base64;

@SpringBootTest
@ActiveProfiles("test")
class VehicleServiceApplicationTests {

	@DynamicPropertySource
	static void registerTestProperties(DynamicPropertyRegistry registry) {
		byte[] randomBytes = new byte[32];
		new SecureRandom().nextBytes(randomBytes);
		registry.add("app.jwt.secret", () -> Base64.getEncoder().encodeToString(randomBytes));
	}

	@Test
	void contextLoads() {
	}

}
