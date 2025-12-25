package io.springbatch.spring_batch.batch.domain;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ApirequestVO {

    private long id;
    private ProductVO productVO;
    private ApiResponseVO apiResponseVO;
}
