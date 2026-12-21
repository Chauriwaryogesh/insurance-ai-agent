package com.insurance.agent.ai.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.stereotype.Component;


@Component
public class DateUtil {

	public static String getCurrentDateTime() {

		return LocalDateTime.now().format(DateTimeFormatter.ofPattern("DDMMMyyyy_hhmma", Locale.ENGLISH));
	}

}
