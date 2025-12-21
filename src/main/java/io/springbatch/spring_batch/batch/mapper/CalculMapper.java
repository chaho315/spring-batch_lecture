package io.springbatch.spring_batch.batch.mapper;

import io.springbatch.spring_batch.batch.domain.BodyVO;
import io.springbatch.spring_batch.batch.domain.HeaderVO;
import io.springbatch.spring_batch.batch.domain.TailVO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CalculMapper {
    void insertHeader(HeaderVO header);
    void insertBody(BodyVO body);
    void insertTail(TailVO tail);
}
