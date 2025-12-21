package io.springbatch.spring_batch.batch.domain;

public record TailVO(
    String type,             // 1. 구분 (T)
    String bodyRecordCount,  // 5. Body 레코드 건수
    String currency,         // 17. 통화구분
    Long totalSettleAmount,  // 18. 정산금액 합계
    Long totalFee,           // 19. 정산수수료 합계
    Long totalVat,           // 20. 부가세 합계
    Long totalHoldAmount,    // 21. 지급보류금액 합계
    Long totalDepositAmount  // 22. 입금 금액 합계
) implements CalculData {
}
