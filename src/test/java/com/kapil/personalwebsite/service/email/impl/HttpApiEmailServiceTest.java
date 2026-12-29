package com.kapil.personalwebsite.service.email.impl;

import com.kapil.personalwebsite.exception.EmailServiceException;
import com.kapil.personalwebsite.service.email.http.HttpEmailRequestBuilder;
import com.kapil.personalwebsite.service.email.http.HttpEmailRequestBuilderFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@ExtendWith(MockitoExtension.class)
class HttpApiEmailServiceTest {

    private final String apiUrl = "http://api.test/send";

    @Mock
    private HttpEmailRequestBuilder requestBuilder;

    @Mock
    private HttpEmailRequestBuilderFactory requestBuilderFactory;

    private MockRestServiceServer server;
    private HttpApiEmailService emailService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        when(requestBuilderFactory.get("brevo")).thenReturn(requestBuilder);
        emailService = new HttpApiEmailService("api-key", apiUrl, "brevo", builder.build(), requestBuilderFactory);
    }

    @Test
    void sendContactEmail_WhenRequestSucceeds_ShouldCompleteWithoutException() {
        when(requestBuilder.buildRequestBody(any(), any(), any(), any())).thenReturn(Map.of("subject", "Subject"));
        server.expect(requestTo(apiUrl))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", "api-key"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andRespond(withSuccess("{\"status\":\"ok\"}", MediaType.APPLICATION_JSON));

        assertDoesNotThrow(() -> emailService.sendContactEmail("to@example.com", "from@example.com",
                "Subject", "<p>Body</p>"));
        server.verify();
    }

    @Test
    void sendContactEmail_WhenApiKeyMissing_ShouldThrowEmailServiceException() {
        when(requestBuilderFactory.get("brevo")).thenReturn(requestBuilder);
        RestClient.Builder builder = RestClient.builder();
        emailService = new HttpApiEmailService("  ", apiUrl, "brevo", builder.build(), requestBuilderFactory);
        assertThrows(EmailServiceException.class, () -> emailService.sendContactEmail(
                "to@example.com", "from@example.com", "Subject", "<p>Body</p>"));
    }

    @Test
    void sendContactEmail_WhenResponseNot2xx_ShouldThrowEmailServiceException() {
        when(requestBuilder.buildRequestBody(any(), any(), any(), any())).thenReturn(Map.of());
        server.expect(requestTo(apiUrl))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServerError());

        assertThrows(EmailServiceException.class, () -> emailService.sendContactEmail(
                "to@example.com", "from@example.com", "Subject", "<p>Body</p>"));
        server.verify();
    }

    @Test
    void sendContactEmail_WhenRestClientExceptionThrown_ShouldThrowEmailServiceException() {
        when(requestBuilder.buildRequestBody(any(), any(), any(), any())).thenReturn(Map.of());
        server.expect(requestTo(apiUrl))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withException(new IOException("down")));

        assertThrows(EmailServiceException.class, () -> emailService.sendContactEmail(
                "to@example.com", "from@example.com", "Subject", "<p>Body</p>"));
        server.verify();
    }

}
