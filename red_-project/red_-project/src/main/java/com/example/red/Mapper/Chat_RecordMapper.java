package com.example.red.Mapper;


import com.example.red.Do.Chat_Record;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface Chat_RecordMapper {
    @Delete("delete from chat_record where chat_history = #{history_id}")
    void delete(@Param("history_id") int history_id);

    @Select("select count(*) from chat_record where chat_history = #{history_id}")
    int getChatNum(@Param("history_id") int history_id);

    @Select("select chat_id,question,answer from chat_record where chat_history = #{history_id} order by chat_id desc limit #{count} offset #{start}")
    List<Chat_Record> getChats(@Param("history_id") int history_id, @Param("start") int start, @Param("count") int count);

    @Select("select question,answer from chat_record where chat_history = #{history_id} order by chat_id desc limit #{num}")
    List<Chat_Record> getHistoryChats(@Param("history_id") int history_id, @Param("num") int num);

    @Insert("insert into chat_record(chat_history, question, answer) values (#{history_id},#{question},#{answer})")
    void addChats(@Param("history_id") int history_id,@Param("question") String question,@Param("answer") String answer);
}
