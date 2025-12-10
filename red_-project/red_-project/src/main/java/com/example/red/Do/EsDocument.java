package com.example.red.Do;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EsDocument {
    int document_id; // 切片对应的文档id
    int index; // 切片id，-1表示未切片的文档
    String document_name;
    String content;
    List<Double> embedding;
}
