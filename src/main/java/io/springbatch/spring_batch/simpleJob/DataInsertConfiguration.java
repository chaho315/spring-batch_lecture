package io.springbatch.spring_batch.simpleJob;

import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.FlowBuilder;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.job.flow.Flow;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Configuration
@RequiredArgsConstructor
public class DataInsertConfiguration {

    private final DataSource dataSource;

    @Bean
    public Job dataInsertJob(JobRepository jobRepository, Flow splitInsertFlow) {
        return new JobBuilder("dataInsertJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(splitInsertFlow)
                .end() // Flow를 Job의 끝으로 설정
                .build();
    }

    @Bean
    public Flow splitInsertFlow(Flow flowInserAtable, Flow flowInsertBtable, Flow flowInsertCtable) {
        return new FlowBuilder<Flow>("splitInsertFlow")
                .split(new SimpleAsyncTaskExecutor()) // 병렬 실행을 위한 Executor
                .add(flowInserAtable, flowInsertBtable, flowInsertCtable) // 3개의 Flow를 병렬로 실행
                .build();
    }

    @Bean
    public Flow flowInserAtable(Step stepAinsert) {
        return new FlowBuilder<Flow>("flowInserAtable")
                .start(stepAinsert)
                .build();
    }

    @Bean
    public Flow flowInsertBtable(Step stepBinsert) {
        return new FlowBuilder<Flow>("flowInsertBtable")
                .start(stepBinsert)
                .build();
    }

    @Bean
    public Flow flowInsertCtable(Step stepCinsert) {
        return new FlowBuilder<Flow>("flowInsertCtable")
                .start(stepCinsert)
                .build();
    }

    @Bean
    public Step stepAinsert(JobRepository jobRepository, PlatformTransactionManager transactionManager) {
        return new StepBuilder("stepAinsert", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
                    for (int i = 0; i < 10000; i++) {
                        int randomNumber = ThreadLocalRandom.current().nextInt(1000000);

                        // 숫자를 문자열로 변환 후 6자리로 포맷 (앞에 0 채우기)
                        String formattedNumber = String.format("%12d", randomNumber);
                        String uuidString = UUID.randomUUID().toString().replaceAll("-", "");
                        if(i/150 == 0){
                            jdbcTemplate.update("INSERT INTO TARGET_TABLE_A (ID, DATA_FIELD1, DATA_FIELD2, DATA_FIELD3, DATA_FIELD4, DATA_FIELD5) " +
                                    "VALUES (?, ?, ?, ?, ?, ?)", 1000+i, uuidString+1, uuidString+2, uuidString+3, "", "");
                        }else{
                        jdbcTemplate.update("INSERT INTO TARGET_TABLE_A (ID, DATA_FIELD1, DATA_FIELD2, DATA_FIELD3, DATA_FIELD4, DATA_FIELD5) " +
                                "VALUES (?, ?, ?, ?, ?, ?)", 1000+i, uuidString+1, uuidString+2, uuidString+3, uuidString+4, uuidString+5);
                        }
                    }
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }

    @Bean
    public Step stepBinsert(JobRepository jobRepository, PlatformTransactionManager transactionManager) {
        return new StepBuilder("stepBinsert", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
                    for (int i = 0; i < 10000; i++) {
                        int randomNumber = ThreadLocalRandom.current().nextInt(1000000);

                        // 숫자를 문자열로 변환 후 6자리로 포맷 (앞에 0 채우기)
                        String formattedNumber = String.format("%12d", randomNumber);
                        String uuidString = UUID.randomUUID().toString().replaceAll("-", "");
                        if(i/150 == 0){
                            jdbcTemplate.update("INSERT INTO TARGET_TABLE_B (ID, DATA_FIELD1, DATA_FIELD2, DATA_FIELD3, DATA_FIELD4, DATA_FIELD5) " +
                                    "VALUES (?, ?, ?, ?, ?, ?)", 2000+i, uuidString+1, uuidString+2, uuidString+3, "", "");
                        }else{
                            jdbcTemplate.update("INSERT INTO TARGET_TABLE_B (ID, DATA_FIELD1, DATA_FIELD2, DATA_FIELD3, DATA_FIELD4, DATA_FIELD5) " +
                                    "VALUES (?, ?, ?, ?, ?, ?)", 2000+i, uuidString+1, uuidString+2, uuidString+3, uuidString+4, uuidString+5);
                        }
                    }
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }

    @Bean
    public Step stepCinsert(JobRepository jobRepository, PlatformTransactionManager transactionManager) {
        return new StepBuilder("stepCinsert", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
                    for (int i = 0; i < 10000; i++) {
                        int randomNumber = ThreadLocalRandom.current().nextInt(1000000);

                        // 숫자를 문자열로 변환 후 6자리로 포맷 (앞에 0 채우기)
                        String formattedNumber = String.format("%12d", randomNumber);
                        String uuidString = UUID.randomUUID().toString().replaceAll("-", "");
                        if(i/150 == 0){
                            jdbcTemplate.update("INSERT INTO TARGET_TABLE_C (ID, DATA_FIELD1, DATA_FIELD2, DATA_FIELD3, DATA_FIELD4, DATA_FIELD5) " +
                                    "VALUES (?, ?, ?, ?, ?, ?)", 3000+i, uuidString+1, uuidString+2, uuidString+3, "", "");
                        }else{
                            jdbcTemplate.update("INSERT INTO TARGET_TABLE_C (ID, DATA_FIELD1, DATA_FIELD2, DATA_FIELD3, DATA_FIELD4, DATA_FIELD5) " +
                                    "VALUES (?, ?, ?, ?, ?, ?)", 3000+i, uuidString+1, uuidString+2, uuidString+3, uuidString+4, uuidString+5);
                        }
                    }
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }
}
