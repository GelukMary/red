package com.example.red.Utils;

import cn.hutool.json.JSONUtil;
import com.example.red.Bo.PromptBo;
import com.example.red.Config.AIConfig;
import com.zhipu.oapi.ClientV4;
import com.zhipu.oapi.Constants;
import com.zhipu.oapi.service.v4.api.VideosClientApiService;
import com.zhipu.oapi.service.v4.image.CreateImageRequest;
import com.zhipu.oapi.service.v4.image.ImageApiResponse;
import com.zhipu.oapi.service.v4.model.*;
import com.zhipu.oapi.service.v4.videos.VideoCreateParams;
import com.zhipu.oapi.service.v4.videos.VideosResponse;
import io.reactivex.rxjava3.core.Flowable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;


@Component
public class AIUtil {
    @Resource
    ClientV4 client;
    private static final Logger logger = LoggerFactory.getLogger(AIUtil.class);

    public String getAnswer(PromptBo promptData, int is_json, String modelCode){
        List<ChatMessage> messages = generateMessages(promptData);
        List<ChatTool> chatTools = generateWebSearch(promptData);
        ChatCompletionRequest chatCompletionRequest = ChatCompletionRequest.builder()
                .model(modelCode)
                .invokeMethod(Constants.invokeMethod)
                .stream(false)
                .messages(messages)
                .tools(chatTools)
                .build();
        try {
            ModelApiResponse modelApiResponse = client.invokeModelApi(chatCompletionRequest);
            Object result = modelApiResponse.getData().getChoices().get(0).getMessage().getContent();
            String r = null;
            if (is_json == 1) {
                r = JSONUtil.toJsonStr(result);
                // 移除换行符、回车符等不可见字符
                r = r.replaceFirst("```json\\n", "").replace("```", "");
            }
            else
                r = result.toString();
            return r;
        } catch (Exception e) {
            logger.error(e.getMessage());
            return null;
        }
    }

    public Flowable<String> getAnswerSSE(PromptBo promptData,String chatId,String modelCode){
        List<ChatMessage> messages = generateMessages(promptData);
        List<ChatTool> chatTools = generateWebSearch(promptData);
        ChatCompletionRequest chatCompletionRequest = ChatCompletionRequest.builder()
                .model(modelCode)
                .invokeMethod(Constants.invokeMethod)
                .stream(true)
                .requestId(chatId)
                .messages(messages)
                .tools(chatTools)
                .build();
        return getStringFlowable(client, chatCompletionRequest);
    }

    private String getAnswerView(String promptData,String chatId,String modelCode){
        CreateImageRequest createImageRequest = CreateImageRequest.builder()
                .model(modelCode)
                .requestId(chatId)
                .prompt(promptData)
                .build();
        ImageApiResponse imageApiResponse = client.createImage(createImageRequest);
        if(!imageApiResponse.isSuccess())
            throw new RuntimeException("model error : " + imageApiResponse.getError().getMessage());
        return imageApiResponse.getData().getData().get(0).getUrl();
    }

    private List<String> getAnswerVideo(String promptData,String chatId,String pictureBase64,String quality,int fps,boolean withAudio,String modelCode){
        VideoCreateParams videoRequest = VideoCreateParams.builder()
                .model(modelCode)
                .requestId(chatId)
                .prompt(promptData)
                .imageUrl(pictureBase64)
                .quality(quality)
                .fps(fps)
                .withAudio(withAudio)
                .build();
        VideosResponse response = new VideosClientApiService(client.getConfig().getHttpClient(), client.getConfig().getBaseUrl())
                .videoGenerations(videoRequest)
                .apply(client);
        if(!response.isSuccess())
            throw new RuntimeException("model error : " + response.getError().getMessage());
        String id = response.getData().getId();
        return askForVideo(client,id);
    }

    private List<String> askForVideo(ClientV4 client, String id) {
        VideoCreateParams videoRequest = VideoCreateParams.builder()
                .id(id)
                .build();
        VideosResponse response = new VideosClientApiService(client.getConfig().getHttpClient(), client.getConfig().getBaseUrl())
                .videoGenerations(videoRequest)
                .apply(client);
        while(!response.getData().getTaskStatus().equals("SUCCESS")){
            response = new VideosClientApiService(client.getConfig().getHttpClient(), client.getConfig().getBaseUrl())
                    .videoGenerations(videoRequest)
                    .apply(client);
            if(!response.isSuccess())
                throw new RuntimeException("model error : " + response.getError().getMessage());
        }
        String videoUrl = response.getData().getVideoResult().get(0).getUrl();
        String coverUrl = response.getData().getVideoResult().get(0).getCoverImageUrl();
        List<String> r = new ArrayList<>();
        r.add(videoUrl);
        r.add(coverUrl);
        return r;
    }

    private Flowable<String> getStringFlowable(ClientV4 client, ChatCompletionRequest chatCompletionRequest) {
        try{
            ModelApiResponse modelApiResponse = client.invokeModelApi(chatCompletionRequest);
            if(!modelApiResponse.isSuccess())
                return Flowable.error(new RuntimeException("Model API call failed"));
            return Flowable.fromPublisher(modelApiResponse.getFlowable().map(data -> {
                String content = data.getChoices().get(0).getDelta().getContent();
                return content != null ? content : "";
            }));
        } catch (Exception e) {
            logger.error(e.getMessage());
            return Flowable.error(new RuntimeException("Model API call failed"));
        }
    }

    private List<ChatMessage> generateMessages(PromptBo promptData){
        List<ChatMessage> messages = new ArrayList<>();
        if(promptData.getSystem_prompt() != null && !promptData.getSystem_prompt().isEmpty()){
            StringBuilder systemPrompt = new StringBuilder();
            for(String system_prompt : promptData.getSystem_prompt())
                systemPrompt.append(system_prompt).append("\n");
            messages.add(new ChatMessage(ChatMessageRole.SYSTEM.value(), systemPrompt.toString()));
        }
        if(promptData.getUser_prompt() != null && !promptData.getUser_prompt().isEmpty() && promptData.getAssistant_prompt() != null && !promptData.getAssistant_prompt().isEmpty()){
            for(int i = 0; i < promptData.getAssistant_prompt().size(); i++) {
                messages.add(new ChatMessage(ChatMessageRole.USER.value(), promptData.getUser_prompt().get(i)));
                messages.add(new ChatMessage(ChatMessageRole.ASSISTANT.value(),promptData.getAssistant_prompt().get(i)));
            }
            messages.add(new ChatMessage(ChatMessageRole.USER.value(), promptData.getUser_prompt().get(promptData.getUser_prompt().size()-1)));
        }
        else if(promptData.getUser_prompt() != null && !promptData.getUser_prompt().isEmpty()){
            StringBuilder userPrompt = new StringBuilder();
            for(String user_prompt : promptData.getUser_prompt())
                userPrompt.append(user_prompt);
            messages.add(new ChatMessage(ChatMessageRole.USER.value(), userPrompt.toString()));
        }
        return messages;
    }

    private List<ChatTool> generateWebSearch(PromptBo promptData){
        List<ChatTool> chatTools = new ArrayList<>();
        if (promptData.getWeb_search_prompt() != null){
            ChatTool chatTool = new ChatTool();
            chatTool.setType(ChatToolType.WEB_SEARCH.value());
            WebSearch webSearch = new WebSearch();
            webSearch.setSearch_query(promptData.getWeb_search_prompt());
            webSearch.setEnable(Boolean.TRUE);
            chatTool.setWeb_search(webSearch);
            chatTools.add(chatTool);
        }
        return chatTools;
    }
}
