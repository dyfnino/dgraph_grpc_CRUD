package com.visionvera.vnos.vcms.utils;

import com.visionvera.vnos.newvcms.ExtPluginServiceGrpc;
import com.visionvera.vnos.newvcms.Newvcms;
import com.visionvera.vnos.vcms.common.Result;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.TimeUnit;


/**
 * @author tanxianchen
 * @name com.visionvera.vnos.vcms.utils
 * @date 2022/9/7
 */
@Component
@Slf4j(topic = "extendPluginLog")
public class ExtendPluginUtil {
    /**
     * @param hostList         -
     * @param extPluginRequest -
     * @return -
     * @desc 调用前置后置服务
     * @author tanxianchen
     * @date 2022/9/9
     */
    public static Pair<Boolean, Newvcms.ExtPluginResponse> run(List<Map<String, String>> hostList, Newvcms.ExtPluginRequest extPluginRequest) throws InterruptedException {
        if (Objects.isNull(hostList) || hostList.size() < 1) {
            return Pair.of(true, Newvcms.ExtPluginResponse.newBuilder()
                    .setInstanceCreateRequest(extPluginRequest.getInstanceCreateRequest())
                    .setInstanceUpdateRequest(extPluginRequest.getInstanceUpdateRequest())
                    .setInstanceFindRequest(extPluginRequest.getInstanceFindRequest())
                    .setInstanceDeleteRequest(extPluginRequest.getInstanceDeleteRequest())
                    .setCreateResult(extPluginRequest.getCreateResult())
                    .setUpdateResult(extPluginRequest.getUpdateResult())
                    .setInstanceFindResponse(extPluginRequest.getInstanceFindResponse())
                    .setDeleteResult(extPluginRequest.getDeleteResult())
                    .build());
        }
        ManagedChannel channel = null;
        try {
            Newvcms.ExtPluginResponse extPluginResponse = Newvcms.ExtPluginResponse.newBuilder().build();
            List<String> codeIdentifier = getCodeIdentifier(extPluginRequest);
            for (Map<String, String> host : hostList) {
                List<String> list = Arrays.asList(host.getOrDefault("extendtype.codeIdentifier", "").split(","));
                if (StringUtils.isNotBlank(host.getOrDefault("extendtype.host", "")) && list.stream().filter(codeIdentifier::contains).count() > 0) {
                    channel = ManagedChannelBuilder.forTarget(host.get("extendtype.host")).usePlaintext().build();
                    // log.info("ExtendPluginUtil-run metadata前后置协议请求头:{}",extPluginRequest.getHeaderMapMap());
                    ExtPluginServiceGrpc.ExtPluginServiceBlockingStub stub = ExtPluginServiceGrpc.newBlockingStub(channel);
                    Newvcms.ExtPluginRequest extPluginRequestNew = extPluginRequest.toBuilder().setCodeIdentifier(host.getOrDefault("extendtype.codeIdentifier", "")).build();
                    log.info("请求信息: {}---{}---{}", extPluginRequest.getBeforeOrAfter(), extPluginRequest.getMethodIdentifier(), extPluginRequestNew);
                    extPluginResponse = stub.run(extPluginRequestNew);
                    extPluginResponse = format(extPluginResponse.toBuilder(), extPluginRequest);
                    log.info("响应信息: {}---{}---{}", extPluginRequest.getBeforeOrAfter(), extPluginRequest.getMethodIdentifier(), extPluginResponse);
                    if (Result.OK.getCode() != extPluginResponse.getCode()) {
                        return Pair.of(false, extPluginResponse);
                    }
                    channel.shutdown().awaitTermination(1, TimeUnit.SECONDS);
                } else {
                    extPluginResponse = extPluginResponse.toBuilder().setInstanceCreateRequest(extPluginRequest.getInstanceCreateRequest())
                            .setInstanceUpdateRequest(extPluginRequest.getInstanceUpdateRequest())
                            .setInstanceFindRequest(extPluginRequest.getInstanceFindRequest())
                            .setInstanceDeleteRequest(extPluginRequest.getInstanceDeleteRequest())
                            .setCreateResult(extPluginRequest.getCreateResult())
                            .setUpdateResult(extPluginRequest.getUpdateResult())
                            .setInstanceFindResponse(extPluginRequest.getInstanceFindResponse())
                            .setDeleteResult(extPluginRequest.getDeleteResult())
                            .setCode(Result.OK.getCode())
                            .build();
                }
            }
            return Pair.of(true, extPluginResponse);
        } catch (Exception e) {
            log.info("调用前置｜后置失败: {}---{}---{}", extPluginRequest.getBeforeOrAfter(), extPluginRequest.getMethodIdentifier(), e.getMessage());
            boolean flag = "findInstance".equals(extPluginRequest.getMethodIdentifier());
            return Pair.of(flag, Newvcms.ExtPluginResponse.newBuilder()
                    .setInstanceCreateRequest(extPluginRequest.getInstanceCreateRequest())
                    .setInstanceUpdateRequest(extPluginRequest.getInstanceUpdateRequest())
                    .setInstanceFindRequest(extPluginRequest.getInstanceFindRequest())
                    .setInstanceDeleteRequest(extPluginRequest.getInstanceDeleteRequest())
                    .setCreateResult(extPluginRequest.getCreateResult())
                    .setUpdateResult(extPluginRequest.getUpdateResult())
                    .setInstanceFindResponse(extPluginRequest.getInstanceFindResponse())
                    .setDeleteResult(extPluginRequest.getDeleteResult())
                    .setCode(Result.FAILED.getCode())
                    .setMessage(e.getMessage())
                    .build());
        } finally {
            if (channel != null) {
                channel.shutdown().awaitTermination(1, TimeUnit.SECONDS);
            }
        }
    }

    public static Metadata convertMetadata(Map<String,String> headerMap){
        Metadata metadata = new Metadata();
        if(MapUtils.isEmpty(headerMap)){
            return metadata;
        }
        headerMap.forEach((k,v)->metadata.put( Metadata.Key.of(k, Metadata.ASCII_STRING_MARSHALLER),StringUtils.isBlank(v)?"":v));
        return metadata;
    }

    public static Newvcms.ExtPluginResponse format(Newvcms.ExtPluginResponse.Builder extPluginResponse, Newvcms.ExtPluginRequest extPluginRequest) {
        if (!extPluginResponse.hasInstanceCreateRequest()) {
            extPluginResponse.setInstanceCreateRequest(extPluginRequest.getInstanceCreateRequest());
        }
        if (!extPluginResponse.hasCreateResult()) {
            extPluginResponse.setCreateResult(extPluginRequest.getCreateResult());
        }
        if (!extPluginResponse.hasInstanceUpdateRequest()) {
            extPluginResponse.setInstanceUpdateRequest(extPluginRequest.getInstanceUpdateRequest());
        }
        if (!extPluginResponse.hasUpdateResult()) {
            extPluginResponse.setUpdateResult(extPluginRequest.getUpdateResult());
        }
        if (!extPluginResponse.hasInstanceFindRequest()) {
            extPluginResponse.setInstanceFindRequest(extPluginRequest.getInstanceFindRequest());
        }
        if (!extPluginResponse.hasInstanceFindResponse()) {
            extPluginResponse.setInstanceFindResponse(extPluginRequest.getInstanceFindResponse());
        }
        if (!extPluginResponse.hasInstanceDeleteRequest()) {
            extPluginResponse.setInstanceDeleteRequest(extPluginRequest.getInstanceDeleteRequest());
        }
        if (!extPluginResponse.hasDeleteResult()) {
            extPluginResponse.setDeleteResult(extPluginRequest.getDeleteResult());
        }
        return extPluginResponse.build();
    }

    private static List<String> getCodeIdentifier(Newvcms.ExtPluginRequest extPluginRequest) {
        List<String> list = new ArrayList<>();
        list.add("");
        switch (extPluginRequest.getMethodIdentifier().toLowerCase()) {
            case "createinstance":
                List<Newvcms.InstanceInfo> createInstance = extPluginRequest.getInstanceCreateRequest().getInstancesList();
                for (Newvcms.InstanceInfo instanceInfo : createInstance) {
                    list.add(instanceInfo.getTypeIdentifier());
                }
                break;
            case "updateinstance":
                List<Newvcms.InstanceInfo> updateInstance = extPluginRequest.getInstanceUpdateRequest().getInstancesList();
                for (Newvcms.InstanceInfo instanceInfo : updateInstance) {
                    list.add(instanceInfo.getTypeIdentifier());
                }
                break;
            case "findinstance":
                List<Newvcms.SearchCondition> findInstance = extPluginRequest.getInstanceFindRequest().getConditionList();
                for (Newvcms.SearchCondition searchCondition : findInstance) {
                    list.add(searchCondition.getTypeIdentifier());
                }
                break;
            case "deleteinstance":
                List<Newvcms.DeleteInfo> deleteInstance = extPluginRequest.getInstanceDeleteRequest().getDeleteInfoList();
                for (Newvcms.DeleteInfo deleteInfo : deleteInstance) {
                    list.add(deleteInfo.getIdentifier());
                }
                break;
        }
        return list;
    }
}
