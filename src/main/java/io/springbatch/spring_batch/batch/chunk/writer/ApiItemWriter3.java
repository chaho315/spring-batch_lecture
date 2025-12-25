package io.springbatch.spring_batch.batch.chunk.writer;

import io.springbatch.spring_batch.batch.domain.ApiResponseVO;
import io.springbatch.spring_batch.batch.domain.ApirequestVO;
import io.springbatch.spring_batch.service.AbstractApiService;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ExecutionContext;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.file.FlatFileItemWriter;
import org.springframework.batch.item.file.transform.DelimitedLineAggregator;
import org.springframework.core.io.FileSystemResource;

public class ApiItemWriter3 extends FlatFileItemWriter<ApirequestVO> {
    private final AbstractApiService apiService;

    public ApiItemWriter3(AbstractApiService apiService) {
        this.apiService = apiService;
    }


    @Override
    public void write(Chunk<? extends ApirequestVO> chunk) throws Exception {
        ApiResponseVO responseVO = apiService.service(chunk.getItems());
        System.out.println("responseVO = "+ responseVO);

        chunk.forEach(item -> item.setApiResponseVO(responseVO));

        super.setResource(new FileSystemResource("D:\\spring-batch\\spring-batch\\src\\main\\resources\\product3.txt"));
        super.open(new ExecutionContext());
        super.setLineAggregator(new DelimitedLineAggregator<>());
        super.setAppendAllowed(true);
        super.write(chunk);
    }
}
