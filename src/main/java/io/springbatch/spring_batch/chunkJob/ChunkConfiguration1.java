package io.springbatch.spring_batch.chunkJob;

import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.support.ListItemReader;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.Arrays;

@RequiredArgsConstructor
@Configuration
public class ChunkConfiguration1 {
    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    @Bean
    public Job chunkJob() {
        return new JobBuilder("chunkJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(chunkStep1())
                .next(chunkStep2())
                .build();
    }

    @Bean
    public Step chunkStep1() {
        return new StepBuilder("chunkStep1", jobRepository)
                .<String, String>chunk(5, transactionManager) // chunk()에 transactionManager 추가
                .reader(new ListItemReader<>(Arrays.asList("item1", "item2", "item3", "item4", "item5", "item6", "item7", "item8", "item9", "item10")))
                .processor(item -> {
                    Thread.sleep(300);
                    System.out.println("Processing item: " + item);

                    return "my_" + item;
                })
                .writer(chunk -> {
                    Thread.sleep(300);
                    System.out.println("Writing chunk: " + chunk.getItems());
                })
                .build();
    }

    @Bean
    public Step chunkStep2() {
        return new StepBuilder("chunkStep2", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    System.out.println("chunkStep2 has executed");
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }
}
