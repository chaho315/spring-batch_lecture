package io.springbatch.spring_batch.batch.chunk.processor;

import io.springbatch.spring_batch.batch.domain.ApirequestVO;
import io.springbatch.spring_batch.batch.domain.ProductVO;
import org.springframework.batch.item.ItemProcessor;

public class ApiItemProcessor3 implements ItemProcessor<ProductVO, ApirequestVO> {
    @Override
    public ApirequestVO process(ProductVO item) throws Exception {
        return ApirequestVO.builder()
                .id(item.id())
                .productVO(item)
                .build();
    }
}
