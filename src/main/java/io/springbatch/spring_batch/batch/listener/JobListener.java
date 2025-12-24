package io.springbatch.spring_batch.batch.listener;

import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
@Component
public class JobListener implements JobExecutionListener {
    @Override
    public void beforeJob(JobExecution jobExecution){
        System.out.println("beforeJob");
    }

    @Override
    public void afterJob(JobExecution jobExecution){

    long time =    jobExecution.getEndTime().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() -
                jobExecution.getStartTime().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        System.out.println("총 소요시간 = " + time);
    }
}
