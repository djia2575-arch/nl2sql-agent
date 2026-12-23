package com.dong.nl2sql.rag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

/**
 * 本地 TF-IDF 向量化实现：中文按二元分词（bigram）+ 英文按词切分，
 * 无需外部模型即可离线运行；接入真实 Embedding 模型时只需替换本类。
 *
 * @author 董嘉良
 */
@Service
public class TfidfEmbeddingService implements EmbeddingService {

    /** 词表：词 -> 维度下标。 */
    private final Map<String, Integer> vocabulary = new HashMap<>(256);
    /** IDF 权重，与词表维度对齐。 */
    private double[] idf = new double[0];

    @Override
    public synchronized void fit(List<String> corpus) {
        vocabulary.clear();
        Map<String, Integer> docFreq = new HashMap<>(256);
        for (String doc : corpus) {
            for (String token : tokenize(doc)) {
                vocabulary.computeIfAbsent(token, k -> vocabulary.size());
            }
            for (String token : new java.util.HashSet<>(tokenize(doc))) {
                docFreq.merge(token, 1, Integer::sum);
            }
        }
        idf = new double[vocabulary.size()];
        int total = Math.max(corpus.size(), 1);
        docFreq.forEach((token, freq) ->
                idf[vocabulary.get(token)] = Math.log((double) (total + 1) / (freq + 1)) + 1.0);
    }

    @Override
    public double[] embed(String text) {
        double[] vector = new double[vocabulary.size()];
        List<String> tokens = tokenize(text);
        if (tokens.isEmpty()) {
            return vector;
        }
        Map<String, Integer> termFreq = new HashMap<>(64);
        tokens.forEach(t -> termFreq.merge(t, 1, Integer::sum));
        termFreq.forEach((token, freq) -> {
            Integer index = vocabulary.get(token);
            if (index != null) {
                vector[index] = (1.0 + Math.log(freq)) * idf[index];
            }
        });
        return vector;
    }

    /**
     * 分词：中文连续串切二元组，英文/数字按词切分并转小写。
     *
     * @param text 原文
     * @return 词元列表
     */
    static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return tokens;
        }
        StringBuilder chinese = new StringBuilder();
        StringBuilder word = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (c >= '一' && c <= '鿿') {
                flushWord(word, tokens);
                chinese.append(c);
            } else if (Character.isLetterOrDigit(c) || c == '_') {
                flushChinese(chinese, tokens);
                word.append(Character.toLowerCase(c));
            } else {
                flushChinese(chinese, tokens);
                flushWord(word, tokens);
            }
        }
        flushChinese(chinese, tokens);
        flushWord(word, tokens);
        return tokens;
    }

    private static void flushChinese(StringBuilder chinese, List<String> tokens) {
        if (chinese.length() == 1) {
            tokens.add(chinese.toString());
        }
        for (int i = 0; i + 1 < chinese.length(); i++) {
            tokens.add(chinese.substring(i, i + 2));
        }
        chinese.setLength(0);
    }

    private static void flushWord(StringBuilder word, List<String> tokens) {
        if (word.length() > 0) {
            tokens.add(word.toString());
            word.setLength(0);
        }
    }
}
