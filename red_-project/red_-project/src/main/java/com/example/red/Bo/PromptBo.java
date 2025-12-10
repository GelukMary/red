package com.example.red.Bo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PromptBo {
    List<String> user_prompt;
    List<String> system_prompt;
    List<String> assistant_prompt;
    String web_search_prompt;

    public PromptBo(List<String> user_prompt,List<String> system_prompt){
        this.user_prompt = user_prompt;
        this.system_prompt = system_prompt;
    }

    public PromptBo(List<String> user_prompt,List<String> system_prompt,String web_search_prompt){
        this.user_prompt = user_prompt;
        this.system_prompt = system_prompt;
        this.web_search_prompt = web_search_prompt;
    }
}
