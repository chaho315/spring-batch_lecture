package io.springbatch.spring_batch.simpleJob;

import io.springbatch.spring_batch.batch.domain.CompositeKey;
import io.springbatch.spring_batch.batch.domain.ResourceTableDto;
import io.springbatch.spring_batch.batch.domain.TargetTableDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.ItemProcessListener;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.StepExecutionListener;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
public class DataCompareProcessor implements ItemProcessor<ResourceTableDto, TargetTableDto>, StepExecutionListener, ItemProcessListener<ResourceTableDto, TargetTableDto> {
    private final DataSource dataSource;
    private final PlatformTransactionManager transactionManager;
    private Map<CompositeKey, TargetTableDto> targetDataMap;
    private StepExecution stepExecution;

    public DataCompareProcessor(DataSource dataSource, PlatformTransactionManager transactionManager) {
        this.dataSource = dataSource;
        this.transactionManager = transactionManager;
    }

    @Override
    public TargetTableDto process(ResourceTableDto resourceItem) throws Exception {
        CompositeKey key = resourceItem.getCompositeKey();
        TargetTableDto targetItem = targetDataMap.get(key);

        if (targetItem == null) {
            log.info("INSERT: key={}", key);
            return TargetTableDto
                    .builder()
                    .id(resourceItem.id())
                    .dataField1(resourceItem.dataField1())
                    .dataField2(resourceItem.dataField2())
                    .dataField3(resourceItem.dataField3())
                    .dataField4(resourceItem.dataField4())
                    .dataField5(resourceItem.dataField5())
                    .build();
        }

        if (!Objects.equals(resourceItem.getValue(), targetItem.getValue())) {
            log.info("UPDATE: key={}", key);
            return TargetTableDto
                    .builder()
                    .id(resourceItem.id())
                    .dataField1(resourceItem.dataField1())
                    .dataField2(resourceItem.dataField2())
                    .dataField3(resourceItem.dataField3())
                    .dataField4(resourceItem.dataField4())
                    .dataField5(resourceItem.dataField5())
                    .build();
        }

        return null;
    }

    @Override
    public void beforeStep(StepExecution stepExecution) {
        this.stepExecution = stepExecution;
        log.info(">>>>> Loading Target Data into Memory for partition");
        log.info("Slave Step Started. Partition: {}, Thread: {}", stepExecution.getStepName(), Thread.currentThread().getName());
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        List<TargetTableDto> targetList = jdbcTemplate.query(
                "SELECT ID, DATA_FIELD1, DATA_FIELD2, DATA_FIELD3, DATA_FIELD4, DATA_FIELD5 FROM TARGET_TABLE_A",
                new DataClassRowMapper<>(TargetTableDto.class)
        );
        this.targetDataMap = new HashMap<>();
        for (TargetTableDto dto : targetList) {
            this.targetDataMap.put(dto.getCompositeKey(), dto);
        }
        log.info(">>>>> Target Data Loading Complete. Size: {}", targetDataMap.size());
    }

    @Override
    public ExitStatus afterStep(StepExecution stepExecution){
        log.info("Slave Step Started. Partition: {}, Thread: {}", stepExecution.getStepName(), Thread.currentThread().getName());
        System.out.println("step의 최종상태====="+stepExecution.getExitStatus());
        if(stepExecution.getExitStatus().equals(ExitStatus.FAILED)){
            
            return ExitStatus.FAILED;
        }
        return null;
    }


}
