package io.springbatch.spring_batch.batch.classifier;

import io.springbatch.spring_batch.batch.domain.ApirequestVO;
import io.springbatch.spring_batch.batch.domain.ProductVO;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.classify.Classifier;

import java.util.HashMap;
import java.util.Map;

public class ProcessorClassifier<C, T> implements Classifier<C, T> {
    private Map<String, ItemProcessor<ProductVO, ApirequestVO>> processorMap = new HashMap<>();

    @Override
    public T classify(C classifiable) {

        return (T)processorMap.get(((ProductVO)classifiable).type());

    }

    public void setProcessorMap(Map<String, ItemProcessor<ProductVO, ApirequestVO>> processorMap) {
        this.processorMap = processorMap;
    }
}
