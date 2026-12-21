package com.insurance.agent.ai.configuration;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator;

@Configuration
@EnableCaching
public class RedisCacheManagerConfirguration {

	@Value("${spring.cache.redis.time-to-live:300m}")
	Duration cacheTtl;

	@Value("${spring.cache.redis.cache-null-values:false}")
	boolean cacheNullValues;

	@Bean
	public RedisCacheConfiguration redisCacheConfiguration() {

		RedisCacheConfiguration entryTtl = RedisCacheConfiguration.defaultCacheConfig().entryTtl(cacheTtl);

		if (cacheNullValues) {
			entryTtl = entryTtl.serializeValuesWith(
					RedisSerializationContext.SerializationPair.fromSerializer(jsonRedisSerializer()));
		} else {
			entryTtl = entryTtl.disableCachingNullValues().serializeValuesWith(
					RedisSerializationContext.SerializationPair.fromSerializer(jsonRedisSerializer()));
		}

		return entryTtl;

	}

	@Bean
	public org.springframework.data.redis.cache.RedisCacheManager cacheManager(RedisConnectionFactory factory,
			RedisCacheConfiguration configuration) {

		return org.springframework.data.redis.cache.RedisCacheManager.builder(factory).cacheDefaults(configuration)
				.build();
	}

	@Bean
	public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory redisConnectionFActory) {

		RedisTemplate<String, Object> redisTemplate = new RedisTemplate<String, Object>();

		GenericJacksonJsonRedisSerializer jsonRedisSerializer = jsonRedisSerializer();

		redisTemplate.setConnectionFactory(redisConnectionFActory);
		redisTemplate.setKeySerializer(new StringRedisSerializer());
		redisTemplate.setValueSerializer(jsonRedisSerializer);
		redisTemplate.setHashKeySerializer(new StringRedisSerializer());
		redisTemplate.setHashValueSerializer(jsonRedisSerializer);
		return redisTemplate;
	}

	private GenericJacksonJsonRedisSerializer jsonRedisSerializer() {
		
//		tools.jackson.databind.jsontype.PolymorphicTypeValidator ptv = BasicPolymorphicTypeValidator.builder()
//	            .allowIfSubType("com.insurance.agent.")
//	            .allowIfSubType("java.util.")
//	            .allowIfSubType("java.time.")
//	            .build();

	    return GenericJacksonJsonRedisSerializer.builder()
	    		.enableUnsafeDefaultTyping()
				/* .enableDefaultTyping(ptv) */
	            .customize(builder -> builder.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES))
	            .build();
	}

}
