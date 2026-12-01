package com.xunwu.leida.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xunwu.leida.mapper.ItemMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI 识图:调用 OpenAI 兼容的视觉大模型提取关键词。
 * 未配置 AI_API_KEY 或调用失败时回退到标题/描述关键词,ai_status=fallback。
 */
@Service
public class AiImageService {

    private static final Logger log = LoggerFactory.getLogger(AiImageService.class);
    private static final Pattern WORD = Pattern.compile("[\\p{IsHan}A-Za-z0-9]{2,}");

    private final ItemMapper itemMapper;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    @Value("${app.ai.enabled:false}")
    private boolean enabled;
    @Value("${app.ai.base-url:https://dashscope.aliyuncs.com/compatible-mode/v1}")
    private String baseUrl;
    @Value("${app.ai.api-key:}")
    private String apiKey;
    @Value("${app.ai.model:qwen-vl-plus}")
    private String model;
    @Value("${app.public-base-url:}")
    private String publicBaseUrl;

    public AiImageService(ItemMapper itemMapper, ObjectMapper objectMapper) {
        this.itemMapper = itemMapper;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout(45_000);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    @Async
    public void extractAsync(Long itemId, String imageUrl, String fallbackText) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return;
        }
        itemMapper.updateAi(itemId, null, "pending");
        if (!enabled || apiKey == null || apiKey.isBlank()) {
            fallback(itemId, fallbackText);
            return;
        }
        String absoluteUrl = absoluteUrl(imageUrl);
        if (absoluteUrl == null) {
            fallback(itemId, fallbackText);
            return;
        }
        try {
            String content = callModel(absoluteUrl);
            Set<String> words = new LinkedHashSet<>();
            JsonNode root = objectMapper.readTree(stripFence(content));
            JsonNode keywords = root.path("keywords");
            if (keywords.isArray()) {
                keywords.forEach(n -> words.add(n.asText()));
            }
            for (String field : List.of("category", "color", "brand")) {
                String v = root.path(field).asText("");
                if (!v.isBlank()) words.add(v);
            }
            if (words.isEmpty()) {
                fallback(itemId, fallbackText);
                return;
            }
            itemMapper.updateAi(itemId, String.join(",", words), "done");
        } catch (Exception e) {
            log.warn("AI 识图失败，回退关键词: {}", e.getMessage());
            fallback(itemId, fallbackText);
        }
    }

    private String absoluteUrl(String imageUrl) {
        if (imageUrl.startsWith("http://") || imageUrl.startsWith("https://")) return imageUrl;
        if (publicBaseUrl == null || publicBaseUrl.isBlank()) return null;
        return publicBaseUrl.replaceAll("/+$", "") + (imageUrl.startsWith("/") ? imageUrl : "/" + imageUrl);
    }

    private String callModel(String imageUrl) throws Exception {
        String prompt = "你是校园失物招领的图片信息提取器。只输出 JSON,不要解释。"
                + "字段:category(物品类别), color(主色), brand(品牌或标识), keywords(3-8个中文关键词数组), confidence(0-1)。";
        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0.1,
                "messages", List.of(
                        Map.of("role", "system", "content", "只输出 JSON,不要 markdown 代码块。"),
                        Map.of("role", "user", "content", List.of(
                                Map.of("type", "text", "text", prompt),
                                Map.of("type", "image_url", "image_url", Map.of("url", imageUrl))
                        ))
                )
        );
        String url = baseUrl.replaceAll("/+$", "") + "/chat/completions";
        String raw = restClient.post()
                .uri(url)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .body(body)
                .retrieve()
                .body(String.class);
        JsonNode root = objectMapper.readTree(raw);
        return root.path("choices").path(0).path("message").path("content").asText("");
    }

    private String stripFence(String content) {
        String s = content == null ? "" : content.trim();
        if (s.startsWith("```")) {
            s = s.replaceFirst("^```[a-zA-Z]*\\s*", "");
            s = s.replaceFirst("\\s*```$", "");
        }
        return s;
    }

    private void fallback(Long itemId, String text) {
        Set<String> words = new LinkedHashSet<>();
        Matcher m = WORD.matcher(text == null ? "" : text);
        while (m.find() && words.size() < 8) {
            words.add(m.group());
        }
        itemMapper.updateAi(itemId, String.join(",", words), "fallback");
    }
}
