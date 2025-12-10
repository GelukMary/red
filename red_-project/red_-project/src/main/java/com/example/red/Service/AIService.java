package com.example.red.Service;

import com.example.red.Do.History;
import com.example.red.Dto.AIChatRequestDto;
import com.example.red.Dto.ChatListRequestDto;
import com.example.red.Dto.ListRequestDto;
import com.example.red.Dto.Return;
import io.reactivex.rxjava3.core.Flowable;

public interface AIService {
    Return historyList(String username, ListRequestDto listRequestData);

    Return update(History history);

    Return delete(Integer historyId);

    Flowable<String> chat(AIChatRequestDto aiChatData, String username);

    Return chatList(ChatListRequestDto chatListData);
}
