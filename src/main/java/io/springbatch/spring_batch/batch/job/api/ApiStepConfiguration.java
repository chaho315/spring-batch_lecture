package io.springbatch.spring_batch.batch.job.api;

import io.springbatch.spring_batch.batch.chunk.processor.ApiItemProcessor1;
import io.springbatch.spring_batch.batch.chunk.processor.ApiItemProcessor2;
import io.springbatch.spring_batch.batch.chunk.processor.ApiItemProcessor3;
import io.springbatch.spring_batch.batch.chunk.writer.ApiItemWriter1;
import io.springbatch.spring_batch.batch.chunk.writer.ApiItemWriter2;
import io.springbatch.spring_batch.batch.chunk.writer.ApiItemWriter3;
import io.springbatch.spring_batch.batch.classifier.ProcessorClassifier;
import io.springbatch.spring_batch.batch.classifier.WriterClassifier;
import io.springbatch.spring_batch.batch.domain.ApirequestVO;
import io.springbatch.spring_batch.batch.domain.ProductVO;
import io.springbatch.spring_batch.batch.partition.ProductPartitioner;
import io.springbatch.spring_batch.service.ApiService1;
import io.springbatch.spring_batch.service.ApiService2;
import io.springbatch.spring_batch.service.ApiService3;
import io.springbatch.spring_batch.service.ApiService1;
import io.springbatch.spring_batch.service.ApiService2;
import io.springbatch.spring_batch.service.ApiService3;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.database.JdbcPagingItemReader;
import org.springframework.batch.item.database.Order;
import org.springframework.batch.item.database.builder.JdbcPagingItemReaderBuilder;
import org.springframework.batch.item.database.support.MySqlPagingQueryProvider;
import org.springframework.batch.item.support.ClassifierCompositeItemProcessor;
import org.springframework.batch.item.support.ClassifierCompositeItemWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@Configuration
@RequiredArgsConstructor
public class ApiStepConfiguration {
    private final DataSource dataSource;
    private final ApiService1 apiService1;
    private final ApiService2 apiService2;
    private final ApiService3 apiService3;
    private int chunkSize = 10;

    @Bean
    public Step apiMasterStep(JobRepository jobRepository, PlatformTransactionManager transactionManager, Step apiSlaveStep)throws Exception{
        return new StepBuilder("apiMasterStep",jobRepository)
                .partitioner(apiSlaveStep.getName(), partitioner())
                .step(apiSlaveStep)
                .gridSize(3)
                .taskExecutor(taskExecutor())
                .build();
    }

    @Bean
    public TaskExecutor taskExecutor(){
        ThreadPoolTaskExecutor taskExecutor = new ThreadPoolTaskExecutor();
        taskExecutor.setCorePoolSize(3);
        taskExecutor.setMaxPoolSize(6);
        taskExecutor.setThreadNamePrefix("api-thread-");
        return taskExecutor;
    }

    @Bean
    public Step apiSlaveStep(JobRepository jobRepository, PlatformTransactionManager transactionManager) throws Exception {
        return new StepBuilder("apiSlaveStep",jobRepository)
                .<ProductVO, ProductVO>chunk(chunkSize,transactionManager)
                .reader(itemReader(null))
                .processor(itemProcessor())
                .writer(itemWriter())
                .build();
    }

    @Bean
    public ProductPartitioner partitioner(){
        ProductPartitioner productPartitioner = new ProductPartitioner();
        productPartitioner.setDataSource(dataSource);
        return productPartitioner;
    }

    @Bean
    @StepScope
    public ItemReader<ProductVO> itemReader(@Value("#{stepExecutionContext['product']}") ProductVO productVO) throws Exception{
        JdbcPagingItemReader<ProductVO> reader = new JdbcPagingItemReader<>();

        reader.setDataSource(dataSource);
        reader.setPageSize(chunkSize);
        reader.setRowMapper(new DataClassRowMapper<>(ProductVO.class));

        MySqlPagingQueryProvider queryProvider = new MySqlPagingQueryProvider();
        queryProvider.setSelectClause("id, name, price, type");
        queryProvider.setFromClause("from product");
        queryProvider.setWhereClause("where type = :type");

        Map<String, Order> sortKeys = new HashMap<>(1);
        sortKeys.put("id", Order.ASCENDING);

        queryProvider.setSortKeys(sortKeys);

        reader.setParameterValues(QueryGenerator.getParameterForQuery("type", productVO.type()));
        reader.setQueryProvider(queryProvider);
        reader.afterPropertiesSet();

        return reader;
    }

    @Bean
    public ItemProcessor itemProcessor(){
        ClassifierCompositeItemProcessor<ProductVO, ApirequestVO> processor = new ClassifierCompositeItemProcessor<>();

        ProcessorClassifier<ProductVO, ItemProcessor<?, ? extends ApirequestVO>> classifier = new ProcessorClassifier<>();
        Map<String, ItemProcessor<ProductVO, ApirequestVO>> processorMap = new HashMap<>();
        processorMap.put("1", new ApiItemProcessor1());
        processorMap.put("2", new ApiItemProcessor2());
        processorMap.put("3", new ApiItemProcessor3());

        classifier.setProcessorMap(processorMap);

        processor.setClassifier(classifier);
        return processor;
    }

    @Bean
    public ItemWriter itemWriter(){
        ClassifierCompositeItemWriter<ApirequestVO> writer = new ClassifierCompositeItemWriter<>();

        WriterClassifier<ApirequestVO, ItemWriter<? super ApirequestVO>> classifier = new WriterClassifier<>();
        Map<String, ItemWriter<ApirequestVO>> writerMap = new HashMap<>();
        writerMap.put("1", new ApiItemWriter1(apiService1));
        writerMap.put("2", new ApiItemWriter2(apiService2));
        writerMap.put("3", new ApiItemWriter3(apiService3));

        classifier.setWriterMap(writerMap);

        writer.setClassifier(classifier);
        return writer;
    }
}
