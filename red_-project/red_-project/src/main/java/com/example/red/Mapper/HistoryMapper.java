package com.example.red.Mapper;

import com.example.red.Do.History;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface HistoryMapper {
    @Select("select count(*) from history where history_user = #{username}")
    int getHistoriesNum(@Param("username") String username);

    @Select("select history_id,history_name from history where history_user = #{id} order by history_id desc limit #{count} offset #{start}")
    List<History> getHistories(@Param("username") String username,@Param("start") int start,@Param("count") int count);

    @Update("update history set history_name = #{history.history_name} where history_id = #{history.history_id}")
    void update(@Param("history") History history);

    @Delete("delete from history where history_id = #{history_id}")
    void delete(@Param("history_id") int history_id);

    @Insert("insert into history(history_name, history_user) values (#{history.history_name},#{history.history_user})")
    @Options(useGeneratedKeys = true, keyProperty = "history_id")
    void add(@Param("history") History history);
}
