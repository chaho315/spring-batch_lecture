package io.springbatch.spring_batch.simpleJob;

import org.springframework.web.bind.annotation.RestController;

@RestController
public class JobLauncherController {
/*
    private final Job jobLauncherJob;

    private final JobLauncher jobLauncher;

    public JobLauncherController(Job jobLauncherJob, JobLauncher jobLauncher) {
        this.jobLauncherJob = jobLauncherJob;
        this.jobLauncher = jobLauncher;
    }

    @PostMapping("/batch")
    public String launch(@RequestBody Member member) throws JobInstanceAlreadyCompleteException, JobExecutionAlreadyRunningException, JobParametersInvalidException, JobRestartException {

        JobParameters jobParameters = new JobParametersBuilder()
                .addString("id", member.getId())
                .addDate("date",new Date())
                .toJobParameters();

//        SimpleJobLauncher jobLauncher = (SimpleJobLauncher)basicBatchConfigurer.getJobLauncher();
//        jobLauncher.setTaskExecutor(new SimpleAsyncTaskExecutor());
        //Spring boot3.x버전의 경우 기본적으로 비동기 방식으로 진행
        jobLauncher.run(jobLauncherJob, jobParameters);

        return "batch completed";
    }*/
}
