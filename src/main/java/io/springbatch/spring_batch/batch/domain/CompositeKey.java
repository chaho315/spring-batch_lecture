package io.springbatch.spring_batch.batch.domain;

import java.io.Serializable;

// Map의 키로 사용하고, ExecutionContext에 저장될 수 있도록 Serializable 구현
public record CompositeKey(
    String id,
    String dataField1,
    String dataField2
) implements Serializable {
}
