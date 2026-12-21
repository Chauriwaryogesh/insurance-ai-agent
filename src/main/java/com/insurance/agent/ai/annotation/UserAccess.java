package com.insurance.agent.ai.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ ElementType.METHOD, ElementType.TYPE, ElementType.PARAMETER, ElementType.PACKAGE })
@Retention(RetentionPolicy.SOURCE)
@Documented
public @interface UserAccess {
	
	String value();
}
