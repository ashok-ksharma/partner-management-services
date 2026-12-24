package io.mosip.pms.common.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;

import java.time.LocalDateTime;
import java.util.Map;

import org.junit.Test;
import org.springframework.http.MediaType;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.http.MockHttpOutputMessage;
import org.springframework.web.client.RestTemplate;

@SuppressWarnings({ "removal", "unchecked" })
public class PmsRestTemplateFactoryTest {

	@Test
	public void create_usesJackson2Only() {
		RestTemplate restTemplate = PmsRestTemplateFactory.create();

		assertFalse(restTemplate.getMessageConverters().stream()
				.anyMatch(c -> c instanceof JacksonJsonHttpMessageConverter));
		assertEquals(1, restTemplate.getMessageConverters().stream()
				.filter(c -> c instanceof MappingJackson2HttpMessageConverter).count());
		assertEquals(new RestTemplate().getMessageConverters().size(), restTemplate.getMessageConverters().size());
	}

	@Test
	public void create_withRequestFactory_keepsIt() {
		HttpComponentsClientHttpRequestFactory requestFactory = new HttpComponentsClientHttpRequestFactory();

		RestTemplate restTemplate = PmsRestTemplateFactory.create(requestFactory);

		assertSame(requestFactory, restTemplate.getRequestFactory());
		assertFalse(restTemplate.getMessageConverters().stream()
				.anyMatch(c -> c instanceof JacksonJsonHttpMessageConverter));
	}

	@Test
	public void create_writesLocalDateTimeAsArray() throws Exception {
		HttpMessageConverter<Object> json = (HttpMessageConverter<Object>) PmsRestTemplateFactory.create()
				.getMessageConverters().stream().filter(c -> c instanceof MappingJackson2HttpMessageConverter)
				.findFirst().get();

		MockHttpOutputMessage out = new MockHttpOutputMessage();
		json.write(Map.of("timeStamp", LocalDateTime.of(2026, 12, 24, 20, 2, 22, 905586000)),
				MediaType.APPLICATION_JSON, out);

		assertEquals("{\"timeStamp\":[2026,12,24,20,2,22,905586000]}", out.getBodyAsString());
	}
}
