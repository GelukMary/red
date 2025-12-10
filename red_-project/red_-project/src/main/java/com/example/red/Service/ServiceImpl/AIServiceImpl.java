package com.example.red.Service.ServiceImpl;

import cn.hutool.json.JSONUtil;
import com.example.red.Bo.ESContentBo;
import com.example.red.Bo.PromptBo;
import com.example.red.Do.Chat_Record;
import com.example.red.Do.History;
import com.example.red.Dto.*;
import com.example.red.Mapper.Chat_RecordMapper;
import com.example.red.Mapper.HistoryMapper;
import com.example.red.Service.AIService;
import com.example.red.Utils.AIUtil;
import com.example.red.Utils.EmbeddingUtil;
import com.example.red.Utils.EsUtil;
import com.zhipu.oapi.Constants;
import io.reactivex.rxjava3.core.Flowable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static com.example.red.Utils.MyConstants.*;

@Service
public class AIServiceImpl implements AIService {
    @Resource
    HistoryMapper historyMapper;
    @Resource
    Chat_RecordMapper chatRecordMapper;
    @Resource
    AIUtil aiUtil;
    @Resource
    EmbeddingUtil embeddingUtil;
    @Resource
    EsUtil esUtil;
    private static final Logger logger = LoggerFactory.getLogger(AIServiceImpl.class);

    @Override
    public Return historyList(String username, ListRequestDto listRequestData) {
        int startIndex = listRequestData.getStart_index();
        int count = listRequestData.getCount();
        int total = historyMapper.getHistoriesNum(username);
        if(total == 0)
            return Return.ok("还没有历史记录",new ListResponseDto(total,new ArrayList<>()));
        List<History> histories = historyMapper.getHistories(username,startIndex,Math.min(count,total-startIndex));
        if (histories.isEmpty())
            return Return.ok("这一页还没有历史记录",new ListResponseDto(total,histories));
        return Return.ok(new ListResponseDto(total,histories));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Return update(History history) {
        try {
            return update1(history);
        } catch (Exception e){
            return Return.fail(1,"修改失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Return delete(Integer historyId) {
        try {
            return delete1(historyId);
        } catch (Exception e){
            return Return.fail(1,"删除失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Flowable<String> chat(AIChatRequestDto aiChatData, String username) {
        String question = aiChatData.getQuestion();
        Integer historyId;
        History history;
        List<String> userMessages = new ArrayList<>();
        List<String> systemMessages = new ArrayList<>();
        List<String> assistantMessages = new ArrayList<>();
        Flowable<String> aiStream;
        Flowable<String> historyStream = Flowable.empty();
        systemMessages.add(SYSTEM_PROMPT);
        if(aiChatData.getIs_rag() == 1){
            addRAGMessage(question,systemMessages,aiChatData.getIs_think() == 0 ? 10 : 5);
        }
        if (aiChatData.getHistory_id() != null) {
            historyId = aiChatData.getHistory_id();
            assistantMessages = addHistoryMessage(userMessages,historyId,aiChatData.getIs_think() == 0 ? 6 : 4);
        }
        else {
            String history_name = question;
            if (history_name.length() > HISTORY_NAME_MAX_LENGTH)
                history_name = history_name.substring(0, HISTORY_NAME_MAX_LENGTH);
            history = new History(0, history_name, username);
            historyMapper.add(history);
            historyId = history.getHistory_id();
            historyStream = Flowable.just(JSONUtil.toJsonStr(history));
        }
        userMessages.add(question);
        PromptBo prompt = new PromptBo(userMessages, systemMessages, assistantMessages,aiChatData.getIs_web() == 0 ? null : question);
        StringBuilder aiResponse = new StringBuilder();
        if(aiChatData.getIs_think() == 0)
            aiStream = aiUtil.getAnswerSSE(prompt, AI_REQUEST_ID+historyId.toString(), Constants.ModelChatGLM4Plus);
        else
            aiStream = aiUtil.getAnswerSSE(prompt, AI_REQUEST_ID+historyId.toString(), AI_MODEL_CODE[2]);
        if(aiChatData.getHistory_id() != null)
            return aiStream.doOnNext(aiResponse::append).doOnComplete(() -> {
                chatRecordMapper.addChats(historyId, question, aiResponse.toString());
            });
        return Flowable.concat(
                historyStream, // 先返回 history JSON
                aiStream.doOnNext(aiResponse::append) // 再返回 AI 生成的内容
        ).doOnComplete(() -> {
            addChats(historyId,question,aiResponse.toString());
        });
    }

    @Override
    public Return chatList(ChatListRequestDto chatListData) {
        int total = chatRecordMapper.getChatNum(chatListData.getHistory_id());
        if(total == 0 || chatListData.getStart_index() >= total)
            return Return.ok("还没有聊天记录",new ListResponseDto(total,new ArrayList<>()));
        List<Chat_Record> chats = chatRecordMapper.getChats(chatListData.getHistory_id(),chatListData.getStart_index(),Math.min(chatListData.getCount(),total-chatListData.getStart_index()));
        if (chats.isEmpty())
            return Return.ok("这一页还没有聊天记录",new ListResponseDto(total,chats));
        return Return.ok(new ListResponseDto(total,chats));
    }

    @Transactional(rollbackFor = Exception.class)
    public Return update1(History history){
        try {
            historyMapper.update(history);
            return Return.ok();
        } catch (Exception e){
            logger.error(e.getMessage());
            throw new RuntimeException(e);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public Return delete1(Integer historyId) {
        try {
            historyMapper.delete(historyId);
            chatRecordMapper.delete(historyId);
            return Return.ok();
        } catch (Exception e){
            logger.error(e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void addRAGMessage(String question, List<String> system_messages,int num) {
        List<String> questions = new ArrayList<>();
        questions.add(question);
        List<List<Double>> embedding = embeddingUtil.getEmbeddings(questions);
        try {
            List<ESContentBo> similarityContents = esUtil.searchByEmbedding(embedding.get(0),num);
            List<ESContentBo> similarityContents2 = similarityContents.stream().filter(similarityContent -> similarityContent.getSimilarityScore() > 0.6).collect(Collectors.toList());
            if(!similarityContents2.isEmpty()) {
                StringBuilder similarityContentMessage = new StringBuilder(AI_CHAT_SYSTEM_PROMPT2);
                for(ESContentBo similarityContent : similarityContents2)
                    similarityContentMessage.append(similarityContent.getContent()).append("\n\n");
                system_messages.add(similarityContentMessage.toString());
            }
        } catch (IOException e){
            logger.error(e.getMessage());
        }
    }

    private List<String> addHistoryMessage(List<String> userMessages, Integer history_id, int num) {
        List<Chat_Record> histories = chatRecordMapper.getHistoryChats(history_id,num);
        List<String> assistant_message = new ArrayList<>();
        for(int i = histories.size()-1;i >= 0;i--){
            Chat_Record history = histories.get(i);
            userMessages.add(history.getQuestion());
            assistant_message.add(history.getAnswer());
        }
        return assistant_message;
    }

    @Async
    @Transactional(rollbackFor = Exception.class)
    protected void addChats(int history_id,String question,String response){
        chatRecordMapper.addChats(history_id, question, response);
    }
}
