package io.springbatch.spring_batch.batch.domain;

import lombok.Builder;

import java.io.Serializable;

@Builder
public record ProductVO(
    Long id,
    String name,
    int price,
    String type
) implements Serializable { // Serializable 구현 추가
}
