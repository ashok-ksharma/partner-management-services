package io.mosip.pms.common.util;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.client.RestTemplate;

/**
 * Creates the {@link RestTemplate}s PMS builds itself (outside Spring Boot's auto-configuration).
 * Every such template should come from here, so a change to how they are built is made in one place.
 * <p>
 * JSON is read and written with Jackson 2 and its default settings. A {@code RestTemplate} created
 * directly does not use Spring Boot's converters (or {@code spring.http.converters.preferred-json-mapper});
 * it prefers Jackson 3 when that is on the classpath, and Jackson 3 writes dates in another form
 * (a {@code LocalDateTime} as an ISO string instead of an array), which services such as keymanager
 * reject. With Jackson 2, PMS sends the same request bodies as before.
 */
@SuppressWarnings("removal")
public final class PmsRestTemplateFactory {

	private PmsRestTemplateFactory() {
	}

	/**
	 * @return a {@link RestTemplate} with the default request factory
	 */
	public static RestTemplate create() {
		return useJackson2(new RestTemplate());
	}

	/**
	 * @param requestFactory the HTTP client to use
	 * @return a {@link RestTemplate} that sends its requests through {@code requestFactory}
	 */
	public static RestTemplate create(ClientHttpRequestFactory requestFactory) {
		return useJackson2(new RestTemplate(requestFactory));
	}

	/** Puts a Jackson 2 JSON converter in place of the default Jackson one, in the same position. */
	private static RestTemplate useJackson2(RestTemplate restTemplate) {
		List<HttpMessageConverter<?>> converters = new ArrayList<>();
		boolean added = false;
		for (HttpMessageConverter<?> converter : restTemplate.getMessageConverters()) {
			if (converter instanceof JacksonJsonHttpMessageConverter
					|| converter instanceof MappingJackson2HttpMessageConverter) {
				if (!added) {
					converters.add(new MappingJackson2HttpMessageConverter());
					added = true;
				}
			} else {
				converters.add(converter);
			}
		}
		if (!added) {
			converters.add(new MappingJackson2HttpMessageConverter());
		}
		restTemplate.setMessageConverters(converters);
		return restTemplate;
	}
}
