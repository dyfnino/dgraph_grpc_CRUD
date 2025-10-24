package com.visionvera.vnos.vcms.utils;

import com.google.protobuf.ByteString;
import com.visionvera.vnos.vcms.common.Result;
import com.visionvera.vnos.vfile.FileServiceGrpc;
import com.visionvera.vnos.vfile.Vfile;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.*;

/**
 * @name com.visionvera.vnos.vcms.utils
 * @author tanxianchen
 * @date 2022/7/27
 */
@Component
@Slf4j(topic = "vfileLog")
public class VfileUtil {
    @Resource
    private FileServiceGrpc.FileServiceBlockingStub fileServiceBlockingStub;

    @Value("${vfile.download.path}")
    private String vfilePath;

    public Pair<Boolean, String> download(String fileName) {
        String uri = "vfile://" + fileName;
        Vfile.DownloadRequest downloadRequest = Vfile.DownloadRequest.newBuilder().setUri(uri).build();
        Vfile.DownloadResponse downloadResponse = fileServiceBlockingStub.download(downloadRequest);
        if (downloadResponse.getCode() != Result.OK.getCode()) {
            log.error("文件下载失败: {}", downloadResponse.getMessage());
            return Pair.of(false, downloadResponse.getMessage());
        }
        Pair<Boolean, String> file = Pair.of(false, "写入文件失败");
        try {
            file = writeFile(downloadResponse);
        } catch (IOException e) {
            log.error("文件写入失败: {}", e.getMessage());
        }
        if (file.getKey()) {
            return Pair.of(true, file.getValue());
        }
        return Pair.of(false, file.getValue());
    }

    private Pair<Boolean, String> writeFile(Vfile.DownloadResponse downloadResponse) throws IOException {
        Vfile.MetaData metaData = downloadResponse.getMetadata();
        Vfile.File file = downloadResponse.getFile();
        byte[] content = file.getContent().toByteArray();
        FileOutputStream fos;
        String fileName = vfilePath + metaData.getUri();
        File path = new File(vfilePath);
        if (!path.exists()) {
            path.mkdir();
        }
        File f = new File(fileName);
        if (f.exists()) {
            f.delete();
            f.createNewFile();
        }
        try {
            fos = new FileOutputStream(f);
            fos.write(content);
            fos.close();
            return Pair.of(true, fileName);
        } catch (IOException e) {
            e.printStackTrace();
        }
        return Pair.of(false, "写入文件失败");
    }

    public Pair<Boolean, String> upload(String fileName) {
        File file = new File(fileName);
        byte[] content = fileToByte(fileName);
        String hash;
        try {
            hash = DigestUtils.md5Hex(new FileInputStream(fileName));
        } catch (Exception e) {
            log.error("文件hash失败: {} - {}", fileName, e.getMessage());
            return Pair.of(false, "文件hash失败");
        }
        Vfile.UploadRequest uploadRequest = Vfile.UploadRequest.newBuilder()
                .setMetadata(Vfile.MetaData.newBuilder()
                        .setFileName(file.getName())
                        .setType(fileName.substring(fileName.lastIndexOf(".") + 1))
                        .setHash(hash)
                        .setFileSize(file.length())
                        .build())
                .setFile(Vfile.File.newBuilder().setContent(ByteString.copyFrom(content)).build())
                .build();
        Vfile.UploadResponse uploadResponse = fileServiceBlockingStub.upload(uploadRequest);
        if (uploadResponse.getCode() != Result.OK.getCode()) {
            log.error("批量结果上传失败: {} - {}", fileName, uploadResponse.getMessage());
            return Pair.of(false, uploadResponse.getMessage());
        }
        return Pair.of(true, uploadResponse.getUri());
    }

    public byte[] fileToByte(String filePath) {
        byte[] bytes = new byte[0];
        try {
            java.io.File file = new java.io.File(filePath);
            FileInputStream fileInputStream = new FileInputStream(file);
            bytes = fileInputStream.readAllBytes();
            fileInputStream.close();
        } catch (Exception e) {
            log.error("文件读取失败: {}", e.getMessage());
        }
        return bytes;
    }
}
