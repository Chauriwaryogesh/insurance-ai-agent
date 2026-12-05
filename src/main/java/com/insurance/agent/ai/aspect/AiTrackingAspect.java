package com.insurance.agent.ai.aspect;

import java.util.concurrent.atomic.AtomicLong;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Aspect
@Component
@Slf4j
public class AiTrackingAspect {

	@Around("@annotation(com.insurance.agent.ai.annotation.TrackAIResponseTime)")
	public Object trackResponseTime(ProceedingJoinPoint pjp) throws Throwable {
		String method = pjp.getSignature().toShortString();
		long syncStart = System.currentTimeMillis();
		Object result = pjp.proceed();

		if (result instanceof Flux<?> flux) {
			AtomicLong streamStart = new AtomicLong();
			return flux.doOnSubscribe(sub -> streamStart.set(System.currentTimeMillis()))
					.doFinally(signal -> log.info("[AI-TIME] method={} | signal={} | streamDuration={}ms", method,
							signal, (System.currentTimeMillis() - streamStart.get())));
		}

		if (result instanceof Mono<?> mono) {
			AtomicLong monoStart = new AtomicLong();
			return mono.doOnSubscribe(sub -> monoStart.set(System.currentTimeMillis()))
					.doFinally(signal -> log.info("[AI-TIME] method={} | signal={} | monoDuration={}ms", method, signal,
							(System.currentTimeMillis() - monoStart.get())));
		}

		log.info("[AI-TIME] method={} | duration={}ms", method, (System.currentTimeMillis() - syncStart));
		return result;
	}

	@Around("@annotation(com.insurance.agent.ai.annotation.TrackTokenUsage)")
	public Object trackTokenUsage(ProceedingJoinPoint pjp) throws Throwable {
		String method = pjp.getSignature().toShortString();
		Object result = pjp.proceed();

		if (result instanceof ChatResponse chatResponse && chatResponse.getMetadata() != null
				&& chatResponse.getMetadata().getUsage() != null) {
			Usage u = chatResponse.getMetadata().getUsage();
			log.info("[AI-TOKENS] method={} | promptTokens={} | completionTokens={} | totalTokens={}", method,
					u.getPromptTokens(), u.getCompletionTokens(), u.getTotalTokens());
		} else {
			log.debug(
					"[AI-TOKENS] method={} | Return type {} does not expose ChatResponse.Usage directly (use AiTokenAndValidationAdvisor for streaming).",
					method, result != null ? result.getClass().getSimpleName() : "null");
		}
		return result;
	}

}
