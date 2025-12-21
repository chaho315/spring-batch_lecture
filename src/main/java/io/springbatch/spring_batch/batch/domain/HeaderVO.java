package io.springbatch.spring_batch.batch.domain;

public record HeaderVO(
    String type,             // 1. 구분 (H)
    String queryDate,        // 2. 조회일시
    String errorCode,        // 3. 에러코드
    String errorMsg,         // 4. 에러메시지
    String totalRecordCount, // 5. 총 레코드 건수
    String gidMid            // 7. 조회 GID/MID
) implements CalculData {
}
