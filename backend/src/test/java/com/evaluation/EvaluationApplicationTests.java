package com.evaluation;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Loads the whole Spring context. Hikari/MyBatis do not connect to MySQL at
 * startup, so this test does not need a running database.
 */
@SpringBootTest
class EvaluationApplicationTests {

    @Test
    void contextLoads() {
    }
}
