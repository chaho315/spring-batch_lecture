package io.springbatch.spring_batch.simpleJob;

import org.springframework.context.annotation.Configuration;

@Configuration
public class JobRepositoryConfiguration {
    /*@Bean
    public Job repositoryJob(JobRepository jobRepository, Step repositorystep1, Step repositorystep2, JobExecutionListener jobExecutionListener) {
        return new JobBuilder("repositoryJob", jobRepository)
                .start(repositorystep1)
                .next(repositorystep2)
                .listener(jobExecutionListener)
                .build();
    }

    @Bean
    public Step repositorystep1(JobRepository jobRepository, PlatformTransactionManager transactionManager) {
        return new StepBuilder("repositorystep1", jobRepository)
                .tasklet((contribution, chunkContext) -> {

                    System.out.println("repositorystep1 was excuted");
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }

    @Bean
    public Step repositorystep2(JobRepository jobRepository, PlatformTransactionManager transactionManager) {
        return new StepBuilder("repositorystep2", jobRepository)
                .tasklet((contribution, chunkContext) -> {

                    System.out.println("repositorystep2 was excuted");
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }*/

}
