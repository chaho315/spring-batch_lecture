package io.springbatch.spring_batch.batch.domain;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ApiInfo {

    private String url;
    private List<? extends ApirequestVO> apiRequestList;
}
