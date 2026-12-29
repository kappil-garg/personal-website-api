package com.kapil.personalwebsite.ai.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.task.TaskExecutionAutoConfiguration;
import org.springframework.boot.autoconfigure.task.TaskSchedulingAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PortfolioJevConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    TaskExecutionAutoConfiguration.class, TaskSchedulingAutoConfiguration.class))
            .withUserConfiguration(AsyncTestConfig.class, PortfolioJevConfig.class)
            .withBean(RestTemplateBuilder.class, RestTemplateBuilder::new)
            .withPropertyValues(
                    "app.features.jev.enabled=true",
                    "app.features.jev.api-url=https://api.typesafe.ai/v1/systemone",
                    "app.features.jev.api-key=test-key",
                    "app.features.jev.model=jev-latest",
                    "app.features.jev.relevance-threshold=0.6");

    @Test
    void jevTaskExecutor_WhenJevEnabled_ShouldLeaveUnqualifiedAsyncOnDefaultExecutor() {
        contextRunner.run(context -> {
            assertTrue(context.containsBean("applicationTaskExecutor"));
            assertTrue(context.containsBean("jevTaskExecutor"));
            assertTrue(context.containsBean("portfolioChunkRelevanceService"));
            String threadName = context.getBean(AsyncWorker.class).threadName().get(5, TimeUnit.SECONDS);
            assertTrue(threadName.startsWith("task-"), "Unexpected @Async thread: " + threadName);
        });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAsync
    @EnableScheduling
    static class AsyncTestConfig {

        @Bean
        AsyncWorker asyncWorker() {
            return new AsyncWorker();
        }

    }

    static class AsyncWorker {

        @Async
        public CompletableFuture<String> threadName() {
            return CompletableFuture.completedFuture(Thread.currentThread().getName());
        }

    }

}
