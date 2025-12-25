package io.springbatch.spring_batch.batch.job.api;

import io.springbatch.spring_batch.batch.listener.JobListener;
import io.springbatch.spring_batch.batch.tasklet.ApiEndTasklet;
import io.springbatch.spring_batch.batch.tasklet.ApiStartTasklet;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@RequiredArgsConstructor
public class ApiJobConfiguration {

    private final ApiStartTasklet apiStartTasklet;
    private final ApiEndTasklet apiEndTasklet;

    @Bean
    public Job apiJob(JobRepository jobRepository, Step apiStep1, Step apiStep2,Step jobStep, JobListener jobListener){
        return new JobBuilder("apiJob", jobRepository)
                .listener(jobListener)
                .incrementer(new RunIdIncrementer())
                .start(apiStep1)
                .next(jobStep) // 주입받은 jobStep 사용
                .next(apiStep2)
                .build();
    }

    @Bean
    public Step apiStep1(JobRepository jobRepository, PlatformTransactionManager transactionManager){
        return new StepBuilder("apiStep1",jobRepository)
                .tasklet(apiStartTasklet,transactionManager)
                .build();
    }

    @Bean
    public Step apiStep2(JobRepository jobRepository, PlatformTransactionManager transactionManager){
        return new StepBuilder("apiStep2",jobRepository)
                .tasklet(apiEndTasklet,transactionManager)
                .build();
    }
}
