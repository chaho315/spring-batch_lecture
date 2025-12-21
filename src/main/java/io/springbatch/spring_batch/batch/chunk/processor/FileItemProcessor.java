package io.springbatch.spring_batch.batch.chunk.processor;

import io.springbatch.spring_batch.batch.domain.Product;
import io.springbatch.spring_batch.batch.domain.ProductVO;
import org.springframework.batch.item.ItemProcessor;

public class FileItemProcessor implements ItemProcessor<ProductVO, Product> {
    @Override
    public Product process(ProductVO item) throws Exception {
        // ModelMapper 대신 수동 매핑 사용 (Record 타입 호환성 및 성능 향상)
        return Product.builder()
                .id(item.id())
                .name(item.name())
                .price(item.price())
                .type(item.type())
                .build();
    }
}
