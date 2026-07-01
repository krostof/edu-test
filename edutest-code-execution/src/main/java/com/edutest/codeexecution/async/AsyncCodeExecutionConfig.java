package com.edutest.codeexecution.async;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

@Configuration
@EnableAsync
public class AsyncCodeExecutionConfig {

    @Value("${coding.execution.run-pool.size:12}")
    private int runPoolSize;
    @Value("${coding.execution.run-pool.queue:30}")
    private int runPoolQueue;
    @Value("${coding.execution.grade-pool.size:3}")
    private int gradePoolSize;
    @Value("${coding.execution.grade-pool.queue:100}")
    private int gradePoolQueue;

    // Interactive "Run tests": prioritized, sized to most of the Docker host budget.
    // AbortPolicy (not CallerRuns) so an overloaded pool NEVER runs a container on the
    // Tomcat HTTP thread — the caller catches TaskRejectedException and reports "busy".
    @Bean(name = "codeRunExecutor")
    public Executor codeRunExecutor() {
        ThreadPoolTaskExecutor exec = new ThreadPoolTaskExecutor();
        exec.setCorePoolSize(runPoolSize);
        exec.setMaxPoolSize(runPoolSize);
        exec.setQueueCapacity(runPoolQueue);
        exec.setThreadNamePrefix("code-run-");
        exec.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        exec.setWaitForTasksToCompleteOnShutdown(true);
        exec.setAwaitTerminationSeconds(60);
        exec.initialize();
        return exec;
    }

    // Post-submit grading: small budget so it cannot displace interactive runs on the
    // shared Docker host. Large queue — grading may wait; students tolerate delayed results.
    @Bean(name = "submitGradingExecutor")
    public Executor submitGradingExecutor() {
        ThreadPoolTaskExecutor exec = new ThreadPoolTaskExecutor();
        exec.setCorePoolSize(gradePoolSize);
        exec.setMaxPoolSize(gradePoolSize);
        exec.setQueueCapacity(gradePoolQueue);
        exec.setThreadNamePrefix("submit-grade-");
        exec.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        exec.setWaitForTasksToCompleteOnShutdown(true);
        exec.setAwaitTerminationSeconds(120);
        exec.initialize();
        return exec;
    }
}
