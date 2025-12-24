package io.springbatch.spring_batch.batch.domain;

import lombok.Builder;

@Builder

public record ProductVO(
    Long id,
    String name,
    int price,
    String type
) {
}
