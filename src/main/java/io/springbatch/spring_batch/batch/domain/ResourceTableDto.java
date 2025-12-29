package io.springbatch.spring_batch.batch.domain;

import lombok.Builder;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@Builder
public record ResourceTableDto(
        long id,
        String dataField1,
        String dataField2,
        String dataField3,
        String dataField4,
        String dataField5
) {
    public CompositeKey getCompositeKey() {
        return new CompositeKey(String.valueOf(id), dataField1, dataField2);
    }

    public String getValue() throws NoSuchAlgorithmException {
        return sha256(dataField1 + dataField2 + dataField3 + dataField4 + dataField5);
    }

    public static String sha256(String text) throws NoSuchAlgorithmException {
        MessageDigest md = MessageDigest.getInstance("SHA-256"); // 또는 "MD5", "SHA-512"
        byte[] hashBytes = md.digest(text.getBytes()); // 문자열을 바이트로 변환 후 해시

        // 바이트 배열을 16진수 문자열로 변환하는 헬퍼 함수
        StringBuilder hexString = new StringBuilder();
        for (byte b : hashBytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    }
}
