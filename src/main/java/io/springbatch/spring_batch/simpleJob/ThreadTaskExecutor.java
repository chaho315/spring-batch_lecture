package io.springbatch.spring_batch.simpleJob;

import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

public class ThreadTaskExecutor extends ThreadPoolTaskExecutor {
    public ThreadTaskExecutor() {
        setCorePoolSize(3);
        setMaxPoolSize(6);
        setQueueCapacity(50);
        setThreadNamePrefix("Batch-Thread-");
        initialize();
    }

}
