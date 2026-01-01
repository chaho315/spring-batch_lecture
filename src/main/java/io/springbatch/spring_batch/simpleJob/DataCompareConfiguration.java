package io.springbatch.spring_batch.simpleJob;

import io.springbatch.spring_batch.batch.domain.CompositeKey;
import io.springbatch.spring_batch.batch.domain.ResourceTableDto;
import io.springbatch.spring_batch.batch.domain.TargetTableDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.*;
import org.springframework.batch.core.annotation.BeforeStep;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.partition.support.Partitioner;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ExecutionContext;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.database.JdbcCursorItemReader;
import org.springframework.batch.item.database.JdbcBatchItemWriter;
import org.springframework.batch.item.database.JdbcPagingItemReader;
import org.springframework.batch.item.database.Order;
import org.springframework.batch.item.database.builder.JdbcBatchItemWriterBuilder;
import org.springframework.batch.item.database.builder.JdbcCursorItemReaderBuilder;
import org.springframework.batch.item.database.builder.JdbcPagingItemReaderBuilder;
import org.springframework.batch.item.support.SynchronizedItemStreamReader;
import org.springframework.batch.item.support.builder.SynchronizedItemStreamReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ArrayList;
import java.util.stream.Collectors;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class DataCompareConfiguration {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final DataSource dataSource;
    private final int chunkSize = 100;

    @Bean
    public Job dataCompareJob(Step dataCompareMasterStep, Step dataCompareMasterTableB) {
        return new JobBuilder("dataCompareJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(dataCompareMasterStep)
                .next(dataCompareMasterTableB)
                .build();
    }

    @Bean
    public Step dataCompareMasterStep(Step dataCompareSlaveStep, Partitioner dataPartitioner, TaskExecutor dataComparetaskExecutor) {
        return new StepBuilder("dataCompareMasterStep", jobRepository)
                .partitioner(dataCompareSlaveStep.getName(), dataPartitioner)
                .step(dataCompareSlaveStep)
                .gridSize(4) // 파티션 개수
                .taskExecutor(dataComparetaskExecutor)
                .listener(new StepExecutionListener() {
                    @Override
                    public void beforeStep(StepExecution stepExecution) {
                        log.info("Master Step Started. Thread: {}", Thread.currentThread().getName());
                    }

                    @Override
                    public ExitStatus afterStep(StepExecution stepExecution) {
                        log.info("Master Step Finished. Thread: {}", Thread.currentThread().getName());
                        return null;
                    }
                })
                .build();
    }

    @Bean
    public TaskExecutor dataComparetaskExecutor(){
        ThreadPoolTaskExecutor taskExecutor = new ThreadPoolTaskExecutor();
        taskExecutor.setCorePoolSize(3);
        taskExecutor.setMaxPoolSize(6);
        taskExecutor.setThreadNamePrefix("data-compare-");
        return taskExecutor;
    }

    @Bean
    public Step dataCompareSlaveStep(DataCompareProcessor dataCompareProcessor, ItemWriteListener<TargetTableDto> itemWriteListener) throws Exception {
        return new StepBuilder("dataCompareSlaveStep", jobRepository)
                .<ResourceTableDto, TargetTableDto>chunk(chunkSize, transactionManager)
                .reader(resourceReader(0, 0))
                .processor(dataCompareProcessor)
                .writer(targetWriter())
                .faultTolerant() // 예외 발생 시 리스너 호출을 보장하기 위해 추가
                .listener((ItemProcessListener<? super ResourceTableDto, ? super TargetTableDto>) dataCompareProcessor) // 구체적인 타입으로 받아 캐스팅 없이 등록
                .listener(itemWriteListener) // Writer 실행 확인용 리스너 추가
                .build();
    }

    // Modulo Partitioner: 나머지 값을 기준으로 데이터를 나눔
    @Bean
    public Partitioner dataPartitioner() {
        return gridSize -> {
            Map<String, ExecutionContext> result = new HashMap<>();
            for (int i = 0; i < gridSize; i++) {
                ExecutionContext value = new ExecutionContext();
                value.putInt("modulus", gridSize);
                value.putInt("remainder", i);
                result.put("partition" + i, value);
            }
            return result;
        };
    }

    @Bean
    public Step dataCompareMasterTableB(Partitioner dataPartitioner2, TaskExecutor dataCompareBtaskExecutor, Step dataCompareSlaveTableB){
        return new StepBuilder("dataCompareMasterTableB", jobRepository)
                .partitioner(dataCompareSlaveTableB.getName(), dataPartitioner2)
                .step(dataCompareSlaveTableB)
                .gridSize(4)
                .taskExecutor(dataCompareBtaskExecutor)
                .build();

    }

    @Bean
    public Step dataCompareSlaveTableB(DataCompareProcessor dataCompareProcessor, ItemWriteListener<TargetTableDto> itemWriteListener) throws Exception {
        return new StepBuilder("dataCompareSlaveTableB", jobRepository)
                .<ResourceTableDto, TargetTableDto>chunk(chunkSize, transactionManager)
                .reader(resourceTableBReader(null, null))
                .processor(tableBProcessor())
                .writer(targetTableBWriter())
                .faultTolerant() // 예외 발생 시 리스너 호출을 보장하기 위해 추가
                .listener(itemWriteListener) // Writer 실행 확인용 리스너 추가
                .build();
    }

    @Bean
    public TaskExecutor dataCompareBtaskExecutor(){
        ThreadPoolTaskExecutor taskExecutor = new ThreadPoolTaskExecutor();
        taskExecutor.setCorePoolSize(3);
        taskExecutor.setMaxPoolSize(6);
        taskExecutor.setThreadNamePrefix("Btable-compare-");
        return taskExecutor;
    }

    @Bean
    public Partitioner dataPartitioner2() {
        return gridSize -> {
            Map<String, ExecutionContext> result = new HashMap<>();
            JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
            Integer totalCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM RESOURCE_TABLE_B", Integer.class);

            if (totalCount == null || totalCount == 0) {
                return new HashMap<>();
            }

            int targetSize = totalCount / gridSize;
            int remainder = totalCount % gridSize;

            List<Integer> splitRows = new ArrayList<>();
            int currentRow = 0;
            for (int i = 0; i < gridSize - 1; i++) {
                int partitionSize = targetSize + (i < remainder ? 1 : 0);
                currentRow += partitionSize;
                splitRows.add(currentRow);
            }

            Map<Integer, Long> rowToId = new HashMap<>();
            if (!splitRows.isEmpty()) {
                String inClause = splitRows.stream().map(String::valueOf).collect(Collectors.joining(","));
                String sql = "SELECT rn, ID FROM (SELECT ID, ROW_NUMBER() OVER (ORDER BY ID) as rn FROM RESOURCE_TABLE_B) AS temp WHERE rn IN (" + inClause + ")";
                jdbcTemplate.query(sql, rs -> {
                    rowToId.put(rs.getInt("rn"), rs.getLong("ID"));
                });
            }

            Long minId = jdbcTemplate.queryForObject("SELECT MIN(ID) FROM RESOURCE_TABLE_B", Long.class);
            Long maxId = jdbcTemplate.queryForObject("SELECT MAX(ID) FROM RESOURCE_TABLE_B", Long.class);

            long startId = minId != null ? minId : 0L;
            long endTableId = maxId != null ? maxId : 0L;
            
            currentRow = 0;
            for (int i = 0; i < gridSize; i++) {
                ExecutionContext value = new ExecutionContext();
                int partitionSize = targetSize + (i < remainder ? 1 : 0);
                currentRow += partitionSize;

                long endId;
                if (i == gridSize - 1) {
                    endId = endTableId;
                } else {
                    endId = rowToId.getOrDefault(currentRow, endTableId);
                }

                value.putLong("minId", startId);
                value.putLong("maxId", endId);
                result.put("partition" + i, value);

                startId = endId + 1;
            }
            return result;
        };
    }

    @Bean
    @StepScope
    public SynchronizedItemStreamReader<ResourceTableDto> resourceTableBReader(
            @Value("#{stepExecutionContext['minId']}") Long minId,
            @Value("#{stepExecutionContext['maxId']}") Long maxId
    ) throws Exception {
        JdbcCursorItemReader<ResourceTableDto> itemReader = new JdbcCursorItemReaderBuilder<ResourceTableDto>()
                .name("resourceTableBReader")
                .dataSource(dataSource)
                .sql("SELECT ID, DATA_FIELD1, DATA_FIELD2, DATA_FIELD3, DATA_FIELD4, DATA_FIELD5 FROM RESOURCE_TABLE_B WHERE ID BETWEEN ? AND ? ORDER BY ID ASC")
                .queryArguments(minId, maxId)
                .rowMapper(new DataClassRowMapper<>(ResourceTableDto.class))
                .fetchSize(1000)
                .build();

        return new SynchronizedItemStreamReaderBuilder<ResourceTableDto>()
                .delegate(itemReader)
                .build();
    }
    
    @Bean
    @StepScope
    public ItemProcessor<ResourceTableDto, TargetTableDto> tableBProcessor(){
        return item -> {
            // CompositeKey key = item.getCompositeKey();
            // 필요한 로직 구현
            return TargetTableDto.builder()
                    .id(item.id())
                    .dataField1(item.dataField1())
                    .dataField2(item.dataField2())
                    .dataField3(item.dataField3())
                    .dataField4(item.dataField4())
                    .dataField5(item.dataField5())
                    .build();
        };
    }

    // Reader: 각 파티션에 할당된 나머지(remainder)에 해당하는 데이터만 읽음
    @Bean
    @StepScope
    public JdbcPagingItemReader<ResourceTableDto> resourceReader(
            @Value("#{stepExecutionContext['modulus']}") int modulus,
            @Value("#{stepExecutionContext['remainder']}") int remainder) throws Exception {
        
        log.info("Reading data for remainder {} with modulus {}", remainder, modulus);

        Map<String, Order> sortKeys = new HashMap<>();
        sortKeys.put("id", Order.ASCENDING);

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("modulus", modulus);
        parameters.put("remainder", remainder);

        // MySQL 기준 Modulo 파티셔닝 쿼리
        String whereClause = "WHERE MOD(CONV(SUBSTRING(MD5(CONCAT(ID, DATA_FIELD1, DATA_FIELD2)), 1, 16), 16, 10), :modulus) = :remainder";

        return new JdbcPagingItemReaderBuilder<ResourceTableDto>()
                .name("resourceReader")
                .dataSource(dataSource)
                .pageSize(chunkSize)
                .fetchSize(chunkSize)
                .rowMapper(new DataClassRowMapper<>(ResourceTableDto.class))
                .selectClause("ID, DATA_FIELD1, DATA_FIELD2, DATA_FIELD3, DATA_FIELD4, DATA_FIELD5")
                .fromClause("from RESOURCE_TABLE_A")
                .whereClause(whereClause)
                .parameterValues(parameters)
                .sortKeys(sortKeys)
                .build();
    }

    @Bean
    @StepScope
    public DataCompareProcessor dataCompareProcessor() {
        return new DataCompareProcessor(dataSource, transactionManager);
    }

    @Bean
    public ItemWriter<TargetTableDto> targetWriter() {
        String mergeSql = "INSERT INTO TARGET_TABLE_A(ID, DATA_FIELD1, DATA_FIELD2, DATA_FIELD3, DATA_FIELD4, DATA_FIELD5)\n" +
                "SELECT T.ID,\n" +
                "       T.DATA_FIELD1,\n" +
                "       T.DATA_FIELD2,\n" +
                "       T.DATA_FIELD3,\n" +
                "       T.DATA_FIELD4,\n" +
                "       T.DATA_FIELD5\n" +
                "FROM RESOURCE_TABLE_A T\n" +
                "WHERE T.ID = ?\n" +
                "ON DUPLICATE KEY UPDATE\n" +
                "                     TARGET_TABLE_A.DATA_FIELD1 = T.DATA_FIELD1,\n" +
                "                     TARGET_TABLE_A.DATA_FIELD2 = T.DATA_FIELD2,\n" +
                "                     TARGET_TABLE_A.DATA_FIELD3 = T.DATA_FIELD3,\n" +
                "                     TARGET_TABLE_A.DATA_FIELD4 = T.DATA_FIELD4,\n" +
                "                     TARGET_TABLE_A.DATA_FIELD5 = T.DATA_FIELD5";
        
        return new JdbcBatchItemWriterBuilder<TargetTableDto>()
                .dataSource(dataSource)
                .sql(mergeSql)
                .itemPreparedStatementSetter((item, ps) -> {
                    ps.setLong(1, item.id());
                    if(item.id() == 1005){
                        throw new RuntimeException("에러 발생");
                    }
                })
                .build();
    }

    @Bean
    @StepScope
    public JdbcBatchItemWriter<TargetTableDto> targetTableBWriter() {
        String mergeSql = "INSERT INTO TARGET_TABLE_B(ID, DATA_FIELD1, DATA_FIELD2, DATA_FIELD3, DATA_FIELD4, DATA_FIELD5)\n" +
                "SELECT T.ID,\n" +
                "       T.DATA_FIELD1,\n" +
                "       T.DATA_FIELD2,\n" +
                "       T.DATA_FIELD3,\n" +
                "       T.DATA_FIELD4,\n" +
                "       T.DATA_FIELD5\n" +
                "FROM RESOURCE_TABLE_B T\n" +
                "WHERE T.ID = ?\n" +
                "ON DUPLICATE KEY UPDATE\n" +
                "                     TARGET_TABLE_B.DATA_FIELD1 = T.DATA_FIELD1,\n" +
                "                     TARGET_TABLE_B.DATA_FIELD2 = T.DATA_FIELD2,\n" +
                "                     TARGET_TABLE_B.DATA_FIELD3 = T.DATA_FIELD3,\n" +
                "                     TARGET_TABLE_B.DATA_FIELD4 = T.DATA_FIELD4,\n" +
                "                     TARGET_TABLE_B.DATA_FIELD5 = T.DATA_FIELD5";
        
        return new JdbcBatchItemWriterBuilder<TargetTableDto>()
                .dataSource(dataSource)
                .sql(mergeSql)
                .itemPreparedStatementSetter((item, ps) -> {
                    ps.setLong(1, item.id());
                })
                .build();
    }

    @Bean
    public ItemWriteListener<TargetTableDto> itemWriteListener() {
        return new ItemWriteListener<TargetTableDto>() {
            @Override
            public void beforeWrite(Chunk<? extends TargetTableDto> items) {
                log.info(">>>>> [Writer] Writing {} items", items.size());
            }

            @Override
            public void afterWrite(Chunk<? extends TargetTableDto> items) {
                log.info(">>>>> [Writer] Finished writing {} items", items.size());
            }

            @Override
            public void onWriteError(Exception exception, Chunk<? extends TargetTableDto> items) {
                log.error(">>>>> [Writer] Error writing items", exception);
            }
        };
    }
}
