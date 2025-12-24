package io.springbatch.spring_batch.batch.chunk.writer;

import io.springbatch.spring_batch.batch.domain.ApiResponseVO;
import io.springbatch.spring_batch.batch.domain.ApirequestVO;
import io.springbatch.spring_batch.service.AbstractApiService;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;

public class ApiItemWriter3 implements ItemWriter<ApirequestVO> {
    private final AbstractApiService apiService;

    public ApiItemWriter3(AbstractApiService apiService) {
        this.apiService = apiService;
    }


    @Override
    public void write(Chunk<? extends ApirequestVO> chunk) throws Exception {
        ApiResponseVO responseVO = apiService.service(chunk.getItems());
        System.out.println("responseVO = "+ responseVO);
    }
}
