package com.kapil.personalwebsite.ai.portfolio;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class JevPortfolioChunkRelevanceServiceTest {

    private static final String API_URL = "https://api.typesafe.ai/v1/systemone";

    private final Document first = new Document("first chunk");
    private final Document second = new Document("second chunk");
    private final Document third = new Document("third chunk");

    private RestClient restClient;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        restClient = builder.build();
    }

    @Test
    void filterRelevantDocuments_WhenAllSubmissionsRejected_ShouldPreserveVectorResults() {
        TaskExecutor rejectingExecutor = task -> {
            throw new TaskRejectedException("queue full");
        };
        List<Document> result = createService(rejectingExecutor)
                .filterRelevantDocuments("query", List.of(first, second, third));
        assertEquals(List.of(first, second, third), result);
        server.verify();
    }

    @Test
    void filterRelevantDocuments_WhenSomeSubmissionsRejected_ShouldKeepScoredResultsAndPreserveRejected() {
        expectDecision(0.9);
        expectDecision(0.1);
        AtomicInteger submissions = new AtomicInteger();
        TaskExecutor partiallyRejectingExecutor = task -> {
            if (submissions.getAndIncrement() == 0) {
                throw new TaskRejectedException("queue full");
            }
            task.run();
        };
        List<Document> result = createService(partiallyRejectingExecutor)
                .filterRelevantDocuments("query", List.of(first, second, third));
        // First is rejected and preserved after the scored second; third is scored below the threshold.
        assertEquals(List.of(second, first), result);
        server.verify();
    }

    private JevPortfolioChunkRelevanceService createService(TaskExecutor executor) {
        return new JevPortfolioChunkRelevanceService(restClient, API_URL, "test-key", "jev-latest",
                0.6, false, executor);
    }

    private void expectDecision(double score) {
        String body = "{\"answers\":{\"relevance\":{\"type\":\"noul\",\"noul\":" + score + "}}}";
        server.expect(requestTo(API_URL)).andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
    }

}
