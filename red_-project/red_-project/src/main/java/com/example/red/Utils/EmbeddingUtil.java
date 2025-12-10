package com.example.red.Utils;

import com.zhipu.oapi.ClientV4;
import com.zhipu.oapi.Constants;
import com.zhipu.oapi.service.v4.embedding.Embedding;
import com.zhipu.oapi.service.v4.embedding.EmbeddingApiResponse;
import com.zhipu.oapi.service.v4.embedding.EmbeddingRequest;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

@Component
public class EmbeddingUtil {
    @Resource
    ClientV4 client;

    public List<List<Double>> getEmbeddings(List<String> texts){
        EmbeddingRequest embeddingRequest = new EmbeddingRequest();
        embeddingRequest.setInput(texts);
        embeddingRequest.setModel(Constants.ModelEmbedding3);
        EmbeddingApiResponse apiResponse = client.invokeEmbeddingsApi(embeddingRequest);
        List<Embedding> embeddings = apiResponse.getData().getData();
        List<List<Double>> r = new ArrayList<>();
        for (Embedding embedding : embeddings)
            r.add(embedding.getEmbedding());
        return r;
    }
}
