package com.movie.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
public class SentimentService {

    private static final List<String> POSITIVE_WORDS = Arrays.asList(
            "好", "精彩", "棒", "喜欢", "爱", "优秀", "完美", "感动", "震撼", "燃",
            "好看", "精彩", "优秀", "完美", "推荐", "必看", "神作", "经典", "感动",
            "happy", "good", "great", "excellent", "amazing", "love", "perfect",
            "精彩", "赞", "牛逼", "牛", "强", "太棒", "厉害", "优秀", "超赞",
            "推荐", "推荐大家看", "一定要看", "值得", "超值", "好看", "过瘾",
            "治愈", "温暖", "感动哭", "哭了", "流泪", "热血", "激情", "感动",
            "高分", "满分", "五星", "好评", "不错", "可以", "还行", "挺好"
    );

    private static final List<String> NEGATIVE_WORDS = Arrays.asList(
            "烂", "差", "垃圾", "不好", "讨厌", "恶心", "无聊", "失望", "烂片", "垃圾",
            "糟糕", "浪费", "时间", "不值", "烂尾", "尴尬", "狗血", "脑残", "傻逼",
            "bad", "terrible", "awful", "boring", "disappointed", "hate", "waste",
            "难看", "辣眼睛", "烂透", "烂爆", "恶心", "想吐", "看不下去", "弃",
            "低分", "差评", "一星", "垃圾", "屎", "狗屎", "垃圾片", "浪费时间",
            "失望", "无语", "无奈", "气愤", "愤怒", "生气", "烂大街", "山寨",
            "抄袭", "剽窃", "尴尬癌", "尴尬", "幼稚", "低幼", "弱智", "脑残",
            "不好看", "难看", "丑", "辣鸡", "垃圾", "差", "不行", "失败"
    );

    private static final List<String> INTENSIFIERS = Arrays.asList(
            "非常", "特别", "很", "超级", "太", "真的", "实在", "简直", "极其", "尤其",
            "非常", "特别", "超级", "死", "真", "太", "巨", "超", "特", "好",
            "非常", "特别", "极其", "尤其", "特别", "超级", "很", "真的", "确实"
    );

    public double analyzeSentiment(String text) {
        if (text == null || text.trim().isEmpty()) {
            return 0.5;
        }

        String lowerText = text.toLowerCase();
        int positiveCount = 0;
        int negativeCount = 0;

        for (String word : POSITIVE_WORDS) {
            int count = countOccurrences(lowerText, word);
            if (count > 0) {
                positiveCount += count * getIntensifierMultiplier(lowerText, word);
            }
        }

        for (String word : NEGATIVE_WORDS) {
            int count = countOccurrences(lowerText, word);
            if (count > 0) {
                negativeCount += count * getIntensifierMultiplier(lowerText, word);
            }
        }

        int total = positiveCount + negativeCount;
        if (total == 0) {
            return 0.5;
        }

        double score = (double) positiveCount / total;
        
        score = normalizeScore(score);
        
        return score;
    }

    private int countOccurrences(String text, String word) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(word, index)) != -1) {
            count++;
            index += word.length();
        }
        return count;
    }

    private int getIntensifierMultiplier(String text, String word) {
        int wordIndex = text.indexOf(word);
        if (wordIndex == -1) {
            return 1;
        }

        String context = text.substring(Math.max(0, wordIndex - 10), Math.min(text.length(), wordIndex + word.length() + 10));
        
        int multiplier = 1;
        for (String intensifier : INTENSIFIERS) {
            if (context.contains(intensifier)) {
                multiplier = 2;
                break;
            }
        }

        if (context.contains("不") || context.contains("没") || context.contains("无")) {
            for (String negation : Arrays.asList("不", "没", "无")) {
                int negIndex = context.indexOf(negation);
                if (negIndex != -1 && negIndex < context.indexOf(word, context.indexOf(negation))) {
                    return 0;
                }
            }
        }

        return multiplier;
    }

    private double normalizeScore(double score) {
        if (score > 0.9) return 1.0;
        if (score > 0.7) return 0.8;
        if (score > 0.55) return 0.6;
        if (score >= 0.45) return 0.5;
        if (score > 0.3) return 0.4;
        if (score > 0.1) return 0.2;
        return 0.0;
    }

    public String getSentimentLabel(double score) {
        if (score >= 0.7) return "非常正面";
        if (score >= 0.55) return "正面";
        if (score >= 0.45) return "中性";
        if (score >= 0.3) return "负面";
        return "非常负面";
    }
}
