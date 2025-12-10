package com.example.red.Controller;

import com.example.red.Do.History;
import com.example.red.Dto.*;
import com.example.red.Service.AIService;
import com.example.red.Utils.JwtUtil;
import io.reactivex.rxjava3.schedulers.Schedulers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;

@RestController
@RequestMapping("/ai")
public class AIController {
    @Resource
    AIService aiService;
    private static final Logger logger = LoggerFactory.getLogger(AIController.class);

    @PostMapping("/historyList")
    public Return historyList(HttpServletRequest request, ListRequestDto listRequestData){
        String token = JwtUtil.getTokenFromCookie(request);
        String username = JwtUtil.getUsername(token);
        return aiService.historyList(username,listRequestData);
    }

    @PostMapping("/update")
    public Return update(@RequestBody History history){
        return aiService.update(history);
    }

    @PostMapping("/delete")
    public Return delete(@RequestBody History historyId){
        return aiService.delete(historyId.getHistory_id());
    }

    @PostMapping("/chat")
    public SseEmitter chat(@RequestBody AIChatRequestDto aiChatData, HttpServletRequest request){
        SseEmitter emitter = new SseEmitter();

        emitter.onTimeout(() -> {
            logger.warn("SSE Timeout, closing emitter");
            emitter.complete();
        });
        emitter.onCompletion(() -> logger.info("SSE Completed"));

        String token = JwtUtil.getTokenFromCookie(request);
        String username = JwtUtil.getUsername(token);
        aiService.chat(aiChatData, username)
                .subscribeOn(Schedulers.io()) // 切换到 IO 线程池
                .subscribe(
                        content -> {
                            try {
                                emitter.send(new AIChatResponseDto(content));
                            } catch (IOException e) {
                                logger.error("Error sending SSE message: " + e.getMessage());
                                emitter.completeWithError(e);
                            }
                        },
                        throwable -> {
                            logger.error("Error in SSE streaming: " + throwable.getMessage());
                            emitter.completeWithError(throwable);
                        },
                        () -> {
                            logger.info("All content streamed successfully.");
                            emitter.complete();
                        }
                );
        return emitter;
    }

    @PostMapping("/chatList")
    public Return chatList(@RequestBody ChatListRequestDto chatListData){
        return aiService.chatList(chatListData);
    }
}
