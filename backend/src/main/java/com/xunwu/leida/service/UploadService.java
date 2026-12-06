package com.xunwu.leida.service;

import com.xunwu.leida.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 图片上传:只收 image/* 且扩展名在白名单内,大小 ≤2MB,UUID 命名存本地
 */
@Service
public class UploadService {

    private static final int MAX_SIZE = 2 * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");

    private static final String UPLOAD_PATH = "/uploads/";
    private static final Pattern UPLOAD_NAME = Pattern.compile(
            "[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}\\.(?:jpe?g|png|gif|webp)");

    private final Path uploadDir;
    private final Set<String> externalHosts;
    private final String publicBaseUrl;

    public UploadService(@Value("${app.upload.dir:uploads}") String dir,
                         @Value("${app.upload.public-base-url:}") String publicBaseUrl,
                         @Value("${app.image-match.external-hosts:images.unsplash.com}") String externalHosts) {
        this.uploadDir = Paths.get(dir).toAbsolutePath().normalize();
        // 去掉末尾斜杠,避免拼出双斜杠
        this.publicBaseUrl = publicBaseUrl == null ? ""
                : publicBaseUrl.replaceAll("/+$", "");
        this.externalHosts = Arrays.stream(externalHosts.split(","))
                .map(host -> host.strip().toLowerCase(Locale.ROOT))
                .filter(host -> !host.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    /** 返回可直接提交的图片 url */
    public String saveImage(MultipartFile file) {
        String filename = UUID.randomUUID() + "." + validateImage(file);
        try {
            Files.createDirectories(uploadDir);
            file.transferTo(uploadDir.resolve(filename));
        } catch (IOException e) {
            throw new BizException(500, "图片保存失败");
        }
        return publicBaseUrl + UPLOAD_PATH + filename;
    }

    public byte[] readQueryImage(MultipartFile file) {
        validateImage(file);
        try (InputStream stream = file.getInputStream()) {
            return readLimited(stream);
        } catch (IOException e) {
            throw new BizException(400, "无法读取图片，请重新选择");
        }
    }

    public byte[] readStoredImage(String url) {
        String localUrl = !publicBaseUrl.isEmpty() && url.startsWith(publicBaseUrl + UPLOAD_PATH)
                ? url.substring(publicBaseUrl.length()) : url;
        try {
            if (localUrl.startsWith(UPLOAD_PATH)) {
                String filename = localUrl.substring(UPLOAD_PATH.length());
                if (!UPLOAD_NAME.matcher(filename).matches()) {
                    throw new BizException(400, "无效的上传图片地址");
                }
                try (InputStream stream = Files.newInputStream(uploadDir.resolve(filename), LinkOption.NOFOLLOW_LINKS)) {
                    return readLimited(stream);
                }
            }
            return readExternalImage(URI.create(url));
        } catch (IOException | IllegalArgumentException e) {
            throw new BizException(400, "无法读取物品图片");
        }
    }

    private byte[] readExternalImage(URI uri) throws IOException {
        String host = uri.getHost();
        if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null || uri.getUserInfo() != null
                || (uri.getPort() != -1 && uri.getPort() != 443)
                || !externalHosts.contains(host.toLowerCase(Locale.ROOT))) {
            throw new BizException(400, "图片地址不在已配置的来源内");
        }
        HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(2_000);
        connection.setReadTimeout(3_000);
        try {
            if (connection.getResponseCode() != 200 || connection.getContentLengthLong() > MAX_SIZE) {
                throw new BizException(400, "无法读取物品图片");
            }
            try (InputStream stream = connection.getInputStream()) {
                return readLimited(stream);
            }
        } finally {
            connection.disconnect();
        }
    }

    private byte[] readLimited(InputStream stream) throws IOException {
        byte[] bytes = stream.readNBytes(MAX_SIZE + 1);
        if (bytes.length == 0 || bytes.length > MAX_SIZE) {
            throw new BizException(400, "图片大小须在 2MB 以内");
        }
        return bytes;
    }

    private String validateImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "请选择要上传的图片");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException(400, "图片大小不能超过 2MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new BizException(400, "只允许上传图片文件");
        }
        String extension = extensionOf(file.getOriginalFilename());
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BizException(400, "只支持 jpg/jpeg/png/gif/webp 格式");
        }
        return extension;
    }

    private String extensionOf(String originalFilename) {
        if (originalFilename == null) {
            return "";
        }
        int dot = originalFilename.lastIndexOf('.');
        if (dot < 0 || dot == originalFilename.length() - 1) {
            return "";
        }
        return originalFilename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
