package edu.sst.independentmakersmarketplace.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerCatchAllTest {

	@RestController
	static class FailingTestController {

		@GetMapping("/test/boom")
		String boom() {
			throw new IllegalStateException("Sensitive SQL error: password=secret");
		}

	}

	@Test
	void catchAllReturnsSafe500ErrorResponseAndLogsExceptionServerSide() throws Exception {
		MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new FailingTestController())
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();

		Logger logger = (Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class);
		ListAppender<ILoggingEvent> appender = new ListAppender<>();
		appender.start();
		logger.addAppender(appender);

		try {
			mockMvc.perform(get("/test/boom"))
					.andExpect(status().isInternalServerError())
					.andExpect(jsonPath("$.status").value(500))
					.andExpect(jsonPath("$.message").value("Internal server error"))
					.andExpect(jsonPath("$.path").value("/test/boom"))
					.andExpect(jsonPath("$.errors").isMap())
					.andExpect(jsonPath("$.errors").isEmpty());

			assertThat(appender.list).anySatisfy(event -> {
				assertThat(event.getLevel()).isEqualTo(Level.ERROR);
				assertThat(event.getThrowableProxy()).isNotNull();
				assertThat(event.getThrowableProxy().getMessage())
						.contains("Sensitive SQL error");
			});
		} finally {
			logger.detachAppender(appender);
		}
	}

}
