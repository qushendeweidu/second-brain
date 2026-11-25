package com.laodeng.backend.utils;

import cn.hutool.core.util.ObjectUtil;
import com.laodeng.backend.common.ErrorCode;
import com.laodeng.backend.config.properties.MinIOProperties;
import com.laodeng.backend.exception.BusinessException;
import io.minio.*;
import io.minio.http.Method;
import io.minio.messages.DeleteError;
import io.minio.messages.DeleteObject;
import io.minio.messages.Item;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/8/3 23:30
 * @description MinIO 工具类，封装了常用的上传、删除、获取 URL 等操作
 */

@Slf4j
@Component
public class MinIOUtils {
    /** MinIO 配置，含端点、密钥、默认桶与文件访问前缀 */
    private final MinIOProperties minIOProperties;
    /** MinIO 官方 SDK 客户端，线程安全，整个应用复用一个实例 */
    @Getter
    private MinioClient client;

    /** 对象名按日期分目录，避免单目录文件爆量 */
    private final DateTimeFormatter DATE_FMT;

    /** 流式上传分片大小（5 MB），仅在文件大小未知时启用 */
    private final long PART_SIZE;

    @Autowired
    public MinIOUtils(MinIOProperties minIOProperties) {
        this.minIOProperties = minIOProperties;
        this.DATE_FMT = DateTimeFormatter.ofPattern("yyyy/MM/dd");
        this.PART_SIZE = 5L * 1024 * 1024;
    }

    // ============================================================
    //  初始化
    // ============================================================

    /**
     * 初始化 MinIO 客户端，并确保默认桶存在
     * 由 Spring 在依赖注入完成后调用
     */
    @PostConstruct
    public void init() {
        this.client = MinioClient.builder()
                .endpoint(this.minIOProperties.getEndpoint())
                .credentials(this.minIOProperties.getAccessKey(), this.minIOProperties.getSecretKey())
                .build();
        ensureBucket(this.minIOProperties.getBucketName());
        log.info("[MinIO] 初始化完成, defaultBucket={}", this.minIOProperties.getBucketName());
    }

    // ============================================================
    //  桶相关
    // ============================================================
    /**
     * 确保指定桶存在，不存在则创建
     *
     * @param bucket 桶名称
     */
    public void ensureBucket(String bucket) {
        try {
            boolean exists = this.client.bucketExists(
                    BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) {
                this.client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                log.info("[MinIO] 已创建桶: {}", bucket);
            }
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR,"检查/创建桶失败: " + bucket);
        }
    }

    // ============================================================
    //  上传
    // ============================================================

    /**
     * 上传 {@link MultipartFile}（最常用入口）。
     * 自动按 {@code yyyy/MM/dd/UUID.ext} 规则生成对象名。
     *
     * @param file 待上传的文件，不能为空
     * @return 对象名（桶内相对路径），用于后续拼接 URL 或落库
     */
    public String uploadFile(MultipartFile file) {
        if (ObjectUtil.isEmpty(file) || file.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "上传文件不能为空");
        }
        String objectName = generateObjectName(file.getOriginalFilename());
        try (InputStream in = file.getInputStream()) {
            String fileContentType = resolveContentType(file);
            log.info("当前传输的文件类型>>>>>>>>>{}",fileContentType);
            return upload(in, objectName, fileContentType, file.getSize());
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR ,"读取上传文件流失败");
        }
    }

    /**
     * 流式上传（底层方法）
     *
     * @param in          文件输入流
     * @param objectName  对象名（桶内相对路径）
     * @param contentType 文件 MIME 类型，为空时使用 application/octet-stream
     * @param size        文件字节数，未知或为 0 时按分片大小流式上传
     * @return 上传后的对象名
     */
    public String upload(InputStream in, String objectName, String contentType, long size) {
        try {
            this.client.putObject(PutObjectArgs.builder()
                    .bucket(this.minIOProperties.getBucketName())
                    .object(objectName)
                    .stream(in, size, size > 0 ? -1 : this.PART_SIZE)
                    .contentType(contentType != null ? contentType : "application/octet-stream")
                    .build());
            return objectName;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR,"上传失败: " + objectName);
        }
    }

    // ============================================================
    //  删除
    // ============================================================

    /**
     * 删除单个对象
     *
     * @param objectName 对象名（桶内相对路径）
     */
    public void delete(String objectName) {
        try {
            this.client.removeObject(RemoveObjectArgs.builder()
                    .bucket(this.minIOProperties.getBucketName())
                    .object(objectName)
                    .build());
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR,"删除失败: " + objectName);
        }
    }

    /**
     * 批量删除。
     * <p><b>实现要点：</b>{@code removeObjects} 返回的是<b>惰性</b> {@link Iterable}，
     * 不遍历就不会真正发请求，因此必须在循环中调用 {@code result.get()} 才会触发，
     * 并顺带把单项失败收集出来打日志。
     *
     * @param objectNames 待删除的对象名列表，为空时直接返回
     */
    public void deleteBatch(List<String> objectNames) {
        if (ObjectUtil.isEmpty(objectNames)) {
            return;
        }
        List<DeleteObject> targets = objectNames.stream().map(DeleteObject::new).toList();
        Iterable<Result<DeleteError>> results = this.client.removeObjects(
                RemoveObjectsArgs.builder()
                        .bucket(this.minIOProperties.getBucketName())
                        .objects(targets)
                        .build());
        try {
            for (Result<DeleteError> r : results) {
                DeleteError err = r.get();
                log.warn("[MinIO] 批量删除项失败: object={}, message={}",
                        err.objectName(), err.message());
            }
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR,"批量删除异常");
        }
    }

    // ============================================================
    //  访问 URL
    // ============================================================

    /**
     * 获取当前文件在minio的url
     *
     * @param objectName 对象名（桶内相对路径）
     * @return 由文件访问前缀、桶名与对象名拼接的直链
     */
    public String getFileUrl(String objectName) {
        return this.minIOProperties.getFileHost() + "/" + this.minIOProperties.getBucketName() + "/" + objectName;
    }

    /**
     * 生成临时预签名 GET URL。
     *
     * @param objectName    对象名（桶内相对路径）
     * @param expireMinutes 有效期，单位分钟
     * @return 带签名的临时访问 URL
     */
    public String getPresignedUrl(String objectName, int expireMinutes) {
        try {
            return this.client.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(this.minIOProperties.getBucketName())
                    .object(objectName)
                    .expiry(expireMinutes, TimeUnit.MINUTES)
                    .build());
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR,"临时预签名生成失败");
        }
    }

    /**
     * 获取的是当前存储的信息
     *
     * @param prefix 对象名前缀，按此前缀递归列出
     * @return 匹配前缀的对象名列表
     */
    public List<String> listObjects(String prefix) {
        List<String> names = new ArrayList<>();
        try {
            Iterable<Result<Item>> results = this.client.listObjects(ListObjectsArgs.builder()
                    .bucket(this.minIOProperties.getBucketName())
                    .prefix(prefix)
                    .recursive(true)
                    .build());
            for (Result<Item> r : results) {
                names.add(r.get().objectName());
            }
            return names;
        } catch (Exception e) {
            throw new  BusinessException(ErrorCode.OPERATION_ERROR, "列出对象异常");
        }
    }

    /**
     * 通过原始文件名获取文件后缀之后根据当前时间和UUID结合防止文件名重复，返回文件名
     *
     * @param originalFilename 原始文件名，可为 null（此时无后缀）
     * @return 形如 yyyy/MM/dd/UUID.ext 的对象名
     */
    public String generateObjectName(String originalFilename) {
        String ext = "";
        if (originalFilename != null) {
            int dot = originalFilename.lastIndexOf('.');
            if (dot >= 0) {
                ext = originalFilename.substring(dot);
            }
        }
        return this.DATE_FMT.format(LocalDate.now())
                + "/" + UUID.randomUUID().toString().replace("-", "")
                + ext;
    }


    /**
     * 根据文件后缀
     * @param file 上传文件，优先使用其携带的 Content-Type
     * @return 解析出的 MIME 类型，无法识别时返回 application/octet-stream
     */
    private String resolveContentType(MultipartFile file) {
        String ct = file.getContentType(); //先去获取一下文件上传请求的时候文件携带的文件类型字段
        if (ObjectUtil.isNotEmpty(ct) && ObjectUtil.notEqual(ct, "application/octet-stream")) {
            //如果当前类型字段不是默认字段的话就按照传输的请求头携带的文件类型
            return ct;
        }
        String name = file.getOriginalFilename(); //获取文件的原始文件名
        if (name == null) return "application/octet-stream"; //如果没有文件名就直接返回默认的文件类型
        int dot = name.lastIndexOf('.'); // 获取这个文件的后缀名
        if (dot < 0) return "application/octet-stream"; //如果后缀名是空的那么就直接返回默认文件类型
        return switch (name.substring(dot).toLowerCase()) {
            case ".jpg", ".jpeg" -> "image/jpeg";
            case ".png" -> "image/png";
            case ".gif" -> "image/gif";
            case ".webp" -> "image/webp";
            case ".ico" -> "image/x-icon";
            case ".pdf" -> "application/pdf";
            case ".mp4" -> "video/mp4";
            case ".mp3" -> "audio/mpeg";
            case ".svg" -> "image/svg+xml";
            default -> "application/octet-stream";
        };
    }
}
