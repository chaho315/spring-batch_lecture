package io.springbatch.spring_batch.batch.job.file;

import io.springbatch.spring_batch.batch.domain.BodyVO;
import io.springbatch.spring_batch.batch.domain.CalculData;
import io.springbatch.spring_batch.batch.domain.HeaderVO;
import io.springbatch.spring_batch.batch.domain.TailVO;
import lombok.RequiredArgsConstructor;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.batch.MyBatisBatchItemWriter;
import org.mybatis.spring.batch.builder.MyBatisBatchItemWriterBuilder;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.file.mapping.FieldSetMapper;
import org.springframework.batch.item.file.transform.DelimitedLineTokenizer;
import org.springframework.batch.item.file.transform.LineTokenizer;
import org.springframework.batch.item.file.transform.PatternMatchingCompositeLineTokenizer;
import org.springframework.batch.item.support.ClassifierCompositeItemWriter;
import org.springframework.batch.item.support.builder.ClassifierCompositeItemWriterBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.classify.Classifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Configuration
@RequiredArgsConstructor
public class CalculJobConfiguration {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final SqlSessionFactory sqlSessionFactory; // MyBatis SqlSessionFactory 주입

    @Bean
    public Job calculJob() {
        return new JobBuilder("calculJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(calculStep())
                .build();
    }

    @Bean
    public Step calculStep() {
        return new StepBuilder("calculStep", jobRepository)
                .<CalculData, CalculData>chunk(10, transactionManager)
                .reader(calculItemReader(null))
                .writer(calculItemWriter())
                .build();
    }

    @Bean
    @StepScope
    public FlatFileItemReader<CalculData> calculItemReader(@Value("#{jobParameters['requestDate']}") String requestDate) {
        return new FlatFileItemReaderBuilder<CalculData>()
                .name("calculItemReader")
                .resource(new ClassPathResource("calcul_" + requestDate + ".csv"))
                .lineTokenizer(calculLineTokenizer())
                .fieldSetMapper(calculFieldSetMapper())
                .build();
    }

    private LineTokenizer calculLineTokenizer() {
        Map<String, LineTokenizer> tokenizers = new HashMap<>();
        
        DelimitedLineTokenizer headerTokenizer = new DelimitedLineTokenizer("|");
        headerTokenizer.setIncludedFields(0, 1, 2, 3, 4, 6);
        headerTokenizer.setNames("type", "queryDate", "errorCode", "errorMsg", "totalRecordCount", "gidMid");
        tokenizers.put("H*", headerTokenizer);

        DelimitedLineTokenizer bodyTokenizer = new DelimitedLineTokenizer("|");
        bodyTokenizer.setIncludedFields(0, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24);
        bodyTokenizer.setNames("type", "seq", "payMethod", "mid", "settleDate", "acquirerCode", "cardCode", "tid", "originalTid", "orderId", "transType", "authDate", "cancelDate", "currency", "settleAmount", "fee", "vat", "holdAmount", "depositAmount", "defaultYn", "branchMid", "branchOrderId");
        tokenizers.put("B*", bodyTokenizer);

        DelimitedLineTokenizer tailTokenizer = new DelimitedLineTokenizer("|");
        tailTokenizer.setIncludedFields(0, 4, 16, 17, 18, 19, 20, 21);
        tailTokenizer.setNames("type", "bodyRecordCount", "currency", "totalSettleAmount", "totalFee", "totalVat", "totalHoldAmount", "totalDepositAmount");
        tokenizers.put("T*", tailTokenizer);

        PatternMatchingCompositeLineTokenizer compositeLineTokenizer = new PatternMatchingCompositeLineTokenizer();
        compositeLineTokenizer.setTokenizers(tokenizers);
        return compositeLineTokenizer;
    }

    private FieldSetMapper<CalculData> calculFieldSetMapper() {
        return fieldSet -> {
            String type = fieldSet.readString("type");
            return switch (type) {
                case "H" -> new HeaderVO(
                        type,
                        fieldSet.readString("queryDate").trim(),
                        fieldSet.readString("errorCode"),
                        fieldSet.readString("errorMsg"),
                        fieldSet.readString("totalRecordCount"),
                        fieldSet.readString("gidMid")
                );
                case "B" -> new BodyVO(
                        type,
                        fieldSet.readString("seq"),
                        fieldSet.readString("payMethod"),
                        fieldSet.readString("mid"),
                        fieldSet.readString("settleDate"),
                        fieldSet.readString("acquirerCode"),
                        fieldSet.readString("cardCode"),
                        fieldSet.readString("tid"),
                        fieldSet.readString("originalTid"),
                        fieldSet.readString("orderId"),
                        fieldSet.readString("transType"),
                        fieldSet.readString("authDate"),
                        fieldSet.readString("cancelDate"),
                        fieldSet.readString("currency"),
                        parseLong(fieldSet.readString("settleAmount")),
                        parseLong(fieldSet.readString("fee")),
                        parseLong(fieldSet.readString("vat")),
                        parseLong(fieldSet.readString("holdAmount")),
                        parseLong(fieldSet.readString("depositAmount")),
                        fieldSet.readString("defaultYn"),
                        fieldSet.readString("branchMid"),
                        fieldSet.readString("branchOrderId")
                );
                case "T" -> new TailVO(
                        type,
                        fieldSet.readString("bodyRecordCount"),
                        fieldSet.readString("currency"),
                        parseLong(fieldSet.readString("totalSettleAmount")),
                        parseLong(fieldSet.readString("totalFee")),
                        parseLong(fieldSet.readString("totalVat")),
                        parseLong(fieldSet.readString("totalHoldAmount")),
                        parseLong(fieldSet.readString("totalDepositAmount"))
                );
                default -> throw new IllegalArgumentException("Unknown type: " + type);
            };
        };
    }
    
    private Long parseLong(String value) {
        return StringUtils.hasText(value) ? Long.parseLong(value) : null;
    }

    @Bean
    public ClassifierCompositeItemWriter<CalculData> calculItemWriter() {
        Classifier<CalculData, ItemWriter<? super CalculData>> classifier = new Classifier<CalculData, ItemWriter<? super CalculData>>() {
            @Override
            public ItemWriter<? super CalculData> classify(CalculData item) {
                if (item instanceof HeaderVO) {
                    return new ItemWriterAdapter<>(headerWriter());
                } else if (item instanceof BodyVO) {
                    return new ItemWriterAdapter<>(bodyWriter());
                } else if (item instanceof TailVO) {
                    return new ItemWriterAdapter<>(tailWriter());
                } else {
                    throw new IllegalArgumentException("Unknown item type: " + item.getClass());
                }
            }
        };

        return new ClassifierCompositeItemWriterBuilder<CalculData>()
                .classifier(classifier)
                .build();
    }

    private static class ItemWriterAdapter<T extends CalculData> implements ItemWriter<CalculData> {
        private final ItemWriter<T> delegate;

        public ItemWriterAdapter(ItemWriter<T> delegate) {
            this.delegate = delegate;
        }

        @Override
        public void write(Chunk<? extends CalculData> chunk) throws Exception {
            List<T> items = new ArrayList<>();
            for (CalculData item : chunk) {
                @SuppressWarnings("unchecked")
                T typedItem = (T) item;
                items.add(typedItem);
            }
            delegate.write(new Chunk<>(items));
        }
    }

    // MyBatisBatchItemWriter 사용
    private MyBatisBatchItemWriter<HeaderVO> headerWriter() {
        return new MyBatisBatchItemWriterBuilder<HeaderVO>()
                .sqlSessionFactory(sqlSessionFactory)
                .statementId("io.springbatch.spring_batch.batch.mapper.CalculMapper.insertHeader")
                .build();
    }

    private MyBatisBatchItemWriter<BodyVO> bodyWriter() {
        return new MyBatisBatchItemWriterBuilder<BodyVO>()
                .sqlSessionFactory(sqlSessionFactory)
                .statementId("io.springbatch.spring_batch.batch.mapper.CalculMapper.insertBody")
                .build();
    }

    private MyBatisBatchItemWriter<TailVO> tailWriter() {
        return new MyBatisBatchItemWriterBuilder<TailVO>()
                .sqlSessionFactory(sqlSessionFactory)
                .statementId("io.springbatch.spring_batch.batch.mapper.CalculMapper.insertTail")
                .build();
    }
}
