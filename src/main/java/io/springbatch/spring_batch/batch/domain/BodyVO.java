package io.springbatch.spring_batch.batch.domain;

public record BodyVO(
    String type,             // 1. 구분 (B)
    String seq,              // 5. 레코드 순번
    String payMethod,        // 6. 지불수단
    String mid,              // 7. 거래승인 MID
    String settleDate,       // 8. 정산입금일자
    String acquirerCode,     // 9. 매입사코드
    String cardCode,         // 10. 카드코드
    String tid,              // 11. 거래번호 TID
    String originalTid,      // 12. 부분취소 시 원거래 TID
    String orderId,          // 13. 주문번호
    String transType,        // 14. 승인/취소/부분취소 구분
    String authDate,         // 15. 승인일시
    String cancelDate,       // 16. 취소일시
    String currency,         // 17. 통화구분
    Long settleAmount,       // 18. 정산금액
    Long fee,                // 19. 정산수수료
    Long vat,                // 20. 부가세
    Long holdAmount,         // 21. 지급보류금액
    Long depositAmount,      // 22. 입금 금액
    String defaultYn,        // 23. 부도차감 여부
    String branchMid,        // 24. 장바구니(지점) MID
    String branchOrderId     // 25. 장바구니(교환권) 주문번호
) implements CalculData {
}
