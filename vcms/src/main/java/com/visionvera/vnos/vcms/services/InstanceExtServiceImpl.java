package com.visionvera.vnos.vcms.services;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.visionvera.vnos.newvcmsext.InstanceExtServiceGrpc;
import com.visionvera.vnos.newvcmsext.Newvcmsext;
import com.visionvera.vnos.vcms.extUtils.DeviceCheck;
import com.visionvera.vnos.vcms.extUtils.DeviceDeleteCheck;
import com.visionvera.vnos.vcms.utils.ParseFileUtil;
import com.visionvera.vnos.vcms.utils.VfileUtil;
import io.grpc.stub.StreamObserver;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Resource;
import java.util.*;

@Slf4j
@GrpcService
public class InstanceExtServiceImpl extends InstanceExtServiceGrpc.InstanceExtServiceImplBase {
    @Resource
    private DeviceCheck deviceUtil;
    @Resource
    private DeviceDeleteCheck deviceDeleteCheck;

    @Resource
    private ParseFileUtil parseFileUtil;

    @Resource
    private VfileUtil vfileUtil;

    @Override
    public void beforeCreateInstanceExt(Newvcmsext.BeforeCreateExtRequest request, StreamObserver<Newvcmsext.CreateResult> responseObserver) {
        var createBuilder = Newvcmsext.CreateResult.newBuilder();
        var createContextMap = request.getCreateContextMap();
        var codeIdentifier = createContextMap.get("codeIdentifierList");
        var flag = true;

        String message = "";
        String identifier = "";
        if (createContextMap.containsKey("instance.isa")) {
            String[] iden = JSONObject.parseObject(createContextMap.getOrDefault("instance.isa", ""), new TypeReference<String[]>() {
            });
            identifier = Arrays.stream(iden).iterator().next();
        }
        if ("devicetype".equals(identifier)) {
            Pair<Boolean, String> checkResult = deviceUtil.run(createContextMap);
            if (!checkResult.getKey()) {
                flag = false;
                message = checkResult.getValue();
            }
        }
        if (StringUtils.isNotBlank(codeIdentifier)) {
            if (StringUtils.isNotBlank(codeIdentifier) && codeIdentifier.contains("1")) {
                flag = flag && true;
                log.info("执行创建前置操作 用户权限校验");
            }
            if (StringUtils.isNotBlank(codeIdentifier) && codeIdentifier.contains("66")) {
                flag = flag && true;
                log.info("执行创建前置 数据权限校验");
            }
        }
        responseObserver.onNext(createBuilder.setFlag(flag).setMessage(message).build());
        responseObserver.onCompleted();
    }


    @Override
    public void beforeUpdateInstanceExt(Newvcmsext.BeforeUpdateExtRequest request, StreamObserver<Newvcmsext.UpdateResult> responseObserver) {
        var updateBuilder = Newvcmsext.UpdateResult.newBuilder();
        var updateContextMap = request.getUpdateContextMap();
        var codeIdentifier = updateContextMap.get("codeIdentifierList");
        var flag = true;
        if (StringUtils.isNotBlank(codeIdentifier)) {
            if (StringUtils.isNotBlank(codeIdentifier) && codeIdentifier.contains("1")) {
                flag = flag && true;
                log.info("执行修改前置操作 用户权限校验");
            }
            if (StringUtils.isNotBlank(codeIdentifier) && codeIdentifier.contains("66")) {
                flag = flag && true;
                log.info("执行修改前置 数据权限校验");
            }

        }
        responseObserver.onNext(updateBuilder.setResult(flag).build());
        responseObserver.onCompleted();
    }

    @Override
    public void afterCreateInstanceExt(Newvcmsext.AfterCreateExtRequest request, StreamObserver<Newvcmsext.Empty> responseObserver) {
        var createContextMap = request.getCreateContextMap();
        if (!createContextMap.isEmpty()) {
            var codeIdentifierList = createContextMap.get("codeIdentifierList");
            if (StringUtils.isNotBlank(codeIdentifierList) && codeIdentifierList.contains("44")) {
                log.info("执行创建后置操作1");
                // 创建后查询实例
            }
        }
        responseObserver.onNext(Newvcmsext.Empty.newBuilder().build());
        responseObserver.onCompleted();
    }

    @Override
    public void beforeDeleteInstanceExt(Newvcmsext.BeforeDeleteExtRequest request, StreamObserver<Newvcmsext.DeleteResult> responseObserver) {
        var operation = request.getOperationValue();
        var deleteInfoList = request.getDeleteInfoList();
        var delContextMap = request.getDelContextMap();
        var deleteBuilder = Newvcmsext.DeleteResult.newBuilder();
        var result = true;
        String message = "";
        List<Map<String, String>> checkList = deviceDeleteCheck.run(deleteInfoList);
        if (!checkList.isEmpty()) {
            Pair<Boolean, String> parsePair = parseFileUtil.writeExcel(checkList);
            message = parsePair.getValue();
            if (parsePair.getKey()) {
                Pair<Boolean, String> upload = vfileUtil.upload(message);
                message = upload.getValue();
            }
            result = false;
        }

        if (!delContextMap.isEmpty()) {
            var codeIdentifierList = delContextMap.get("codeIdentifierList");
            if (StringUtils.isNotBlank(codeIdentifierList) && codeIdentifierList.contains("")) {
                result = result && true;
                log.info("删除前置");
            }
        }
        deleteBuilder.setResult(result).setMessage(message);
        responseObserver.onNext(deleteBuilder.build());
        responseObserver.onCompleted();
    }

    @Override
    public void afterDeleteInstanceExt(Newvcmsext.AfterDeleteExtRequest request, StreamObserver<Newvcmsext.Empty> responseObserver) {
        var deleteInfoList = request.getDeleteInfoList();
        var delContextMap = request.getDelContextMap();
        if (!delContextMap.isEmpty()) {
            var codeIdentifierList = delContextMap.get("codeIdentifierList");
            if (StringUtils.isNotBlank(codeIdentifierList)) {
                if (StringUtils.isNotBlank(codeIdentifierList) && codeIdentifierList.contains("")) {
                    log.info("执行删除后置操作");
                }
            }
        }

        responseObserver.onNext(Newvcmsext.Empty.newBuilder().build());
        responseObserver.onCompleted();
    }

    @Override
    public void afterUpdateInstanceExt(Newvcmsext.AfterUpdateExtRequest request, StreamObserver<Newvcmsext.Empty> responseObserver) {
        var updateContextMap = request.getUpdateContextMap();
        if (!updateContextMap.isEmpty()) {
            var codeIdentifierList = updateContextMap.get("codeIdentifierList");
            if (StringUtils.isNotBlank(codeIdentifierList) && codeIdentifierList.contains("44")) {
                log.info("执行修改后置操作1");
                // 创建后查询实例
            }
        }
        responseObserver.onNext(Newvcmsext.Empty.newBuilder().build());
        responseObserver.onCompleted();
    }

    @Override
    public void beforeFindInstanceExt(Newvcmsext.BeforeInstanceFindRequest request
            , StreamObserver<Newvcmsext.BeforeInstanceFindResponse> responseObserver) {
        var beforeInstanceFindResponseBuilder = Newvcmsext.BeforeInstanceFindResponse.newBuilder();
        Map<String, String> findBeforeContextMap = request.getFindBeforeContextMap();
        var responseMap = new HashMap<String, String>();
        if (!findBeforeContextMap.isEmpty()) {
            var codeIdentifier = findBeforeContextMap.get("codeIdentifierList");
            if (Objects.nonNull(codeIdentifier)) {
                if (codeIdentifier.contains("45")) {
                    responseMap.put("instance.identifier", "user1");
                    log.info("------------执行前置条件1");
                }
                if (codeIdentifier.contains("66")) {
                    log.info("------------执行前置条件2");
                }
            }
            log.info("beforeFindInstanceExt");
        }
        beforeInstanceFindResponseBuilder.putAllResult(responseMap);
        responseObserver.onNext(beforeInstanceFindResponseBuilder.build());
        responseObserver.onCompleted();
    }


    @Override
    public void beforeFindByIdInstanceExt(Newvcmsext.BeforeInstanceFindByIdRequest request, StreamObserver<Newvcmsext.BeforeInstanceFindByIdResponse> responseObserver) {
        var uid = request.getUid();
        var findByIdBeforeContextMap = request.getFindByIdBeforeContextMap();
        var builder = Newvcmsext.BeforeInstanceFindByIdResponse.newBuilder();
        boolean flag = true;
        if (!findByIdBeforeContextMap.isEmpty()) {
            var codeIdentifierList = findByIdBeforeContextMap.get("codeIdentifierList");
            if (StringUtils.isNotBlank(codeIdentifierList) && codeIdentifierList.contains("1")) {
                // 验证数据权限前置操作
                flag = flag && true;
                log.info("beforeFindByIdInstanceExt查询uid前置操作1");
            }
            if (StringUtils.isNotBlank(codeIdentifierList) && codeIdentifierList.contains("2")) {
                flag = flag && true;
                log.info("beforeFindByIdInstanceExt查询uid前置操作2");
            }
        }
        log.info("beforeFindByIdInstanceExt");
        responseObserver.onNext(builder.setResult(flag).build());
        responseObserver.onCompleted();
    }

    @Override
    public void afterFindInstanceExt(Newvcmsext.AfterInstanceFindRequest request, StreamObserver<Newvcmsext.Empty> responseObserver) {
        var findAfterContextMap = request.getFindAfterContextMap();
        var conditionMap = request.getConditionRequestList();
        if (!findAfterContextMap.isEmpty()) {
            var codeIdentifier = findAfterContextMap.get("codeIdentifier");
            if (Objects.nonNull(codeIdentifier) && codeIdentifier.contains("45")) {
                log.info("执行查询后置");
            }
            if (Objects.nonNull(codeIdentifier) && codeIdentifier.contains("66")) {
                log.info("执行查询后置");
            }
        }
        log.info("afterFindInstanceExt");
        responseObserver.onNext(Newvcmsext.Empty.newBuilder().build());
        responseObserver.onCompleted();
    }

    @Override
    public void afterFindByIdInstanceExt(Newvcmsext.AfterInstanceFindByIdRequest request, StreamObserver<Newvcmsext.Empty> responseObserver) {
        var data = request.getData();
        var uid = request.getUid();
        var contextMap = request.getContextMap();
        if (!contextMap.isEmpty()) {
            var codeIdentifier = contextMap.get("codeIdentifierList");
            if (Objects.nonNull(codeIdentifier) && codeIdentifier.contains("1")) {
                // 执行逻辑
                log.info("afterFindByIdInstanceExt 1:");
            }
            if (Objects.nonNull(codeIdentifier) && codeIdentifier.contains("2")) {
                // 执行逻辑
                log.info("afterFindByIdInstanceExt:");
            }
        }
        log.info("afterFindByIdInstanceExt");
        responseObserver.onNext(Newvcmsext.Empty.newBuilder().build());
        responseObserver.onCompleted();
    }
}
