package com.bingbaihanji.gfv.util;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;

import com.bingbaihanji.geo.common.awt.MyImage;
import com.bingbaihanji.geo.common.util.ImageManager;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.javafx.awt.MyImageFx;
import com.bingbaihanji.geo.javafx.image.FxPngEncoder;

import javafx.scene.image.Image;

/**
 * JavaFX 平台的图片管理器: 保存外部图片并生成与 GeoGebra 兼容的 md5/文件名 路径.
 */
public class ImageManagerFx extends ImageManager {

    // 外部图片存储: key 为 md5/filename
    private final Map<String, MyImage> externalImages = new HashMap<>();

    // 解析 base64 图片 URL 并加入外部图片表
    @Override
    public void addExternalImage(String filename0, String urlBase64) {
        if (filename0 == null || urlBase64 == null) {
            return;
        }
        try {
            String marker = "base64,";
            int index = urlBase64.indexOf(marker);
            if (index < 0) {
                Log.debug("unsupported image url format: " + filename0);
                return;
            }
            byte[] data = Base64.getDecoder().decode(urlBase64.substring(index + marker.length()));
            Image image = new Image(new ByteArrayInputStream(data));
            if (!image.isError()) {
                externalImages.put(filename0, new MyImageFx(image));
            }
        } catch (Exception e) {
            Log.debug(e);
        }
    }

    // 按路径登记外部图片
    @Override
    public void addExternalImage(MyImage image, String path) {
        if (image != null && path != null) {
            externalImages.put(path, image);
        }
    }

    // 按路径读取外部图片
    @Override
    public MyImage getExternalImage(String path) {
        return path == null ? null : externalImages.get(path);
    }

    /**
     * 登记用户图片并生成 md5/文件名 存储路径 (格式与 GeoGebra 一致).
     *
     * @param image JavaFX 图像
     * @param fileName 原始文件名
     * @return 存储路径, 失败返回 null
     */
    public String createExternalImage(Image image, String fileName) {
        if (image == null || image.isError() || image.getWidth() <= 0 || image.getHeight() <= 0) {
            return null;
        }
        String baseName = normalizeFileName(fileName);
        try {
            byte[] png = FxPngEncoder.encode(image);
            String md5 = md5Hex(png);
            String path = md5 + "/" + baseName;
            if (!externalImages.containsKey(path)) {
                externalImages.put(path, new MyImageFx(image));
            }
            return path;
        } catch (IOException | RuntimeException e) {
            Log.debug(e);
            return null;
        }
    }

    // 规范化文件名: 去掉目录并保证有图片扩展名
    private static String normalizeFileName(String fileName) {
        String name = fileName == null || fileName.trim().isEmpty() ? "image.png" : fileName.trim();
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        if (name.isEmpty()) {
            name = "image.png";
        }
        String lower = name.toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".png") && !lower.endsWith(".jpg") && !lower.endsWith(".jpeg")
                && !lower.endsWith(".gif") && !lower.endsWith(".bmp")) {
            name = name + ".png";
        }
        return name;
    }

    // 计算字节数组的 MD5 十六进制字符串
    private static String md5Hex(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            return HexFormat.of().formatHex(digest.digest(data));
        } catch (NoSuchAlgorithmException e) {
            // 标准 JVM 必然支持 MD5, 此处仅作兜底
            return Integer.toHexString(java.util.Arrays.hashCode(data));
        }
    }
}
