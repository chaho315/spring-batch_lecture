package io.springbatch.spring_batch.batch.classifier;

import io.springbatch.spring_batch.batch.domain.ApirequestVO;
import io.springbatch.spring_batch.batch.domain.ProductVO;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemWriter;
import org.springframework.classify.Classifier;

import java.util.HashMap;
import java.util.Map;

public class WriterClassifier<C, T> implements Classifier<C, T> {
    private Map<String, ItemWriter<ApirequestVO>> writerMap = new HashMap<>();

    @Override
    public T classify(C classifiable) {

        return (T) writerMap.get(((ApirequestVO)classifiable).getProductVO().type());

    }

    public void setWriterMap(Map<String, ItemWriter<ApirequestVO>> writerMap) {
        this.writerMap = writerMap;
    }
}
