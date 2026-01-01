package io.springbatch.spring_batch.simpleJob;

import io.springbatch.spring_batch.batch.domain.ResourceTableDto;
import io.springbatch.spring_batch.batch.domain.TargetTableDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.ItemProcessListener;
import org.springframework.batch.core.ItemReadListener;
import org.springframework.batch.core.ItemWriteListener;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.item.Chunk;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;

@Slf4j
public class ErrorListener implements ItemReadListener<ResourceTableDto>, ItemWriteListener<TargetTableDto>, ItemProcessListener<ResourceTableDto, TargetTableDto> {
    private final DataSource dataSource;
    private final PlatformTransactionManager transactionManager;
    private StepExecution stepExecution;

    public ErrorListener(DataSource dataSource, PlatformTransactionManager transactionManager) {
        this.dataSource = dataSource;
        this.transactionManager = transactionManager;
    }

    @Override
    public void onReadError(Exception ex) {
    }

    @Override
    public void onProcessError(ResourceTableDto item, Exception e) {
        log.error("Error processing item: {}", item, e);

        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        transactionTemplate.execute(status -> {
            JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
            // 실패 로그 테이블 (BATCH_FAIL_LOG)에 저장하는 예시
            // 실제 환경에 맞게 테이블명과 컬럼을 수정해주세요.
            String sql = "INSERT INTO BATCH_FAIL_LOG (JOB_NAME, STEP_NAME, ERROR_MSG, FAIL_DATA_ID, CREATED_AT) VALUES (?, ?, ?, ?, NOW())";
            try {
                jdbcTemplate.update(sql,
                        stepExecution.getJobExecution().getJobInstance().getJobName(),
                        stepExecution.getStepName(),
                        e.getMessage(),
                        item.id()
                );
            } catch (Exception dbEx) {
                log.error("Failed to insert error log", dbEx);
            }
            return null;
        });
    }

    @Override
    public void onWriteError(Exception exception, Chunk<? extends TargetTableDto> items){

    }
}
