package com.xunwu.leida.service;

import com.xunwu.leida.common.BizException;
import com.xunwu.leida.util.ImageEmbedding;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Service
public class ImageEncoder {

    private final RestClient client;

    public ImageEncoder(@Value("${app.image-match.encoder-url:http://127.0.0.1:8091}") String encoderUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(1_500);
        factory.setReadTimeout(7_000);
        client = RestClient.builder().requestFactory(factory).baseUrl(encoderUrl).build();
    }

    public byte[] encode(byte[] image) {
        try {
            float[] vector = client.post().uri("/embed")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(image)
                    .retrieve()
                    .body(float[].class);
            return ImageEmbedding.encode(vector);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 400) {
                throw new BizException(400, "无法读取图片，请重新选择");
            }
            throw new BizException(503, "图片匹配服务暂不可用");
        } catch (RestClientException | IllegalArgumentException e) {
            throw new BizException(503, "图片匹配服务暂不可用");
        }
    }
}
