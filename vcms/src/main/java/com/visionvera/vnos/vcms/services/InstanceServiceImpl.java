package com.visionvera.vnos.vcms.services;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.JSONPath;
import com.alibaba.fastjson.TypeReference;
import com.google.protobuf.ByteString;
import com.visionvera.vnos.newvcms.InstanceServiceGrpc;
import com.visionvera.vnos.newvcms.Newvcms;
import com.visionvera.vnos.vcms.common.Convert;
import com.visionvera.vnos.vcms.common.Result;
import com.visionvera.vnos.vcms.entities.PropertyStruct;
import com.visionvera.vnos.vcms.entities.RequestStruct;
import com.visionvera.vnos.vcms.entities.TypeStruct;
import com.visionvera.vnos.vcms.utils.*;
import io.dgraph.DgraphClient;
import io.dgraph.DgraphProto;
import io.dgraph.Transaction;
import io.grpc.stub.StreamObserver;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.lang3.tuple.Triple;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.CollectionUtils;

import javax.annotation.Resource;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Slf4j(topic = "vcmsLog")
@GrpcService
public class InstanceServiceImpl extends InstanceServiceGrpc.InstanceServiceImplBase {
    @Resource
    private DgraphClient dgraphClient;

    @Resource
    private InstanceUtil instanceUtil;

    @Resource
    private Convert convert;

    @Resource
    private VfileUtil vfileUtil;

    @Resource
    private ParseFileUtil parseFileUtil;

    @Resource
    private ConvertUtil convertUtil;

    @Autowired
    private RequestStruct requestStruct;

    /**
     * 创建模型的实例
     * 入参： 模型标识    实例数据
     * @param request
     * @param responseObserver
     */
    @Override
    public void createInstance(Newvcms.InstanceCreateRequest request, StreamObserver<Newvcms.CreateResult> responseObserver) {
        log.info("createInstance Params: {}", request);
        var createResultBuilder = Newvcms.CreateResult.newBuilder();
        createResultBuilder.setCode(Result.DATA_LOSS.getCode()).setMessage(Result.DATA_LOSS.getMessage());
        // 创建事务
        var transaction = dgraphClient.newTransaction();
        var flag = true;
        List<Newvcms.InstanceInfo> instanceCreateList = request.getInstancesList();
        if (instanceCreateList.isEmpty()) {
            flag = false;
            createResultBuilder.setMessage(Result.DATA_LOSS.getMessage()).setCode(Result.DATA_LOSS.getCode());
        }
        Map<String, String> uidIdentifierMap = new HashMap<>();
        boolean addType = false;
        String addTypeIdentifier = "";
        for (Newvcms.InstanceInfo instance : instanceCreateList) {
            if (instance.getTypeIdentifier().equals("type")) {
                addTypeIdentifier = instance.getValuesMap().get("type.identifier");
                addType = true;
            }
            if (!instance.getUid().isEmpty()) {
                uidIdentifierMap.put(instance.getUid(), instance.getTypeIdentifier());
            }
            // 入参检查
            if (StringUtils.isBlank(instance.getTypeIdentifier())) {
                flag = false;
                createResultBuilder.setMessage(Result.INVALID_ARGUMENT.getMessage()).setCode(Result.INVALID_ARGUMENT.getCode());
                break;
            }
            if (instance.getValuesMap().isEmpty() && instance.getRelationInfoList().isEmpty()) {
                flag = false;
                createResultBuilder.setMessage(Result.INVALID_ARGUMENT.getMessage()).setCode(Result.INVALID_ARGUMENT.getCode());
                break;
            }
        }

        try {
            if (flag) {
                // 前置
                Newvcms.ExtPluginRequest.Builder extPluginRequestBefore = Newvcms.ExtPluginRequest.newBuilder();
                extPluginRequestBefore.setBeforeOrAfter("before").setMethodIdentifier("createInstance").putAllHeaderMap(requestStruct.getHeaderMap()).setToken(requestStruct.getToken()).setProductId(requestStruct.getProductId()).setInstanceCreateRequest(request);
                // 前置返回结果
                Pair<Boolean, Newvcms.ExtPluginResponse> extPairBefore = ExtendPluginUtil.run(instanceUtil.getExtPluginHost("before", "createInstance"), extPluginRequestBefore.build());
                // 如果前置返回结果为true
                if (extPairBefore.getKey()) {
                    if (extPairBefore.getValue().hasInstanceCreateRequest()) {
                        request = extPairBefore.getValue().getInstanceCreateRequest();
                    }
                    instanceCreateList = request.getInstancesList();
                    List<Map> mapList = new ArrayList<>();
                    boolean execFlag = true;
                    for (Newvcms.InstanceInfo instance : instanceCreateList) {
                        String identifier = instance.getTypeIdentifier();
                        Map<String, String> dataMap = instance.getValuesMap();
                        // 如果是添加关系模型则建立边和边的关系
                        if (dataMap.containsKey("relation.identifier")) {
                            String schema = "<" + dataMap.get("relation.identifier") + ">: [uid] @count @reverse .";
                            DgraphProto.Operation operation = DgraphProto.Operation.newBuilder().setSchema(schema).build();
                            dgraphClient.alter(operation);
                        }
                        // 获取模型的有效属性   =  获取元数据
                        PropertyStruct[] type_properties = convert.getPropertyStruct(identifier);
                        if (Objects.nonNull(type_properties) && type_properties.length > 0) {
                            // 根据属性元数据  实例数据   模型标识   生成新的JsonMap
                            var realMap = convert.convertPropertyValueToJsonMap(identifier, type_properties, dataMap);
                            // 关系建立
                            if (!realMap.isEmpty() || !instance.getRelationInfoList().isEmpty()) {
                                // uid
                                if (!instance.getUid().isEmpty()) {
                                    realMap.put("uid", instance.getUid());
                                }
                                // 调用完善实例基本数据
                                realMap = completeInstanceMap(identifier, dataMap, realMap);
                                // 旧版模型创建规则
                                if (dataMap.containsKey("type.property") && Objects.equals("type", identifier)) {
                                    String typeIdentifier = (String) realMap.get("type.identifier");
                                    var s = dataMap.get("type.property");
                                    var propertyStructs = JSONObject.parseArray(s);
                                    //
                                    List<Map> list = new ArrayList<>();
                                    StringBuilder schema = new StringBuilder();
                                    propertyStructs.forEach(p -> {
                                        String predicateType = instanceUtil.getPredicateType((String) JSONPath.read(JSONObject.toJSONString(p), "$['property.type']"));
                                        String index = "";
                                        if (Objects.nonNull(JSONPath.read(JSONObject.toJSONString(p), "$['property.index']"))) {
                                            index = (String) JSONPath.read(JSONObject.toJSONString(p), "$['property.index']");
                                        }
                                        schema.append("<").append(typeIdentifier).append(".").append(JSONPath.read(JSONObject.toJSONString(p), "$['property.identifier']")).append("> : ").append(predicateType).append(" ").append(index).append(" ").append(".\n");
                                        String propertyIdentifier = "property";
                                        var property = convert.getPropertyStruct(propertyIdentifier);
                                        var map = convert.convertPropertyValueToJsonMap(propertyIdentifier, property, JSONObject.parseObject(JSONObject.toJSONString(p), new TypeReference<Map<String, String>>() {
                                        }));
                                        list.add(completeInstanceMap(propertyIdentifier, map, map));
                                    });
                                    schema.append("<").append(typeIdentifier).append(".").append("createTime").append("> : ").append("int").append(" ").append("@index(int)").append(" ").append(".\n");
                                    schema.append("<").append(typeIdentifier).append(".").append("updateTime").append("> : ").append("int").append(" ").append("@index(int)").append(" ").append(".\n");
                                    realMap.put("type.property", list);
                                    DgraphProto.Operation operation = DgraphProto.Operation.newBuilder().setSchema(schema.toString()).build();
                                    dgraphClient.alter(operation);
                                }

                                // 新版模型创建
                                if (addType && Objects.equals("property", identifier)) {
                                    Map<String, String> proValues = instance.getValuesMap();
                                    StringBuilder schema = new StringBuilder();
                                    String predicateType = instanceUtil.getPredicateType(proValues.getOrDefault("property.type", ""));
                                    schema.append("<").append(addTypeIdentifier).append(".").append(proValues.getOrDefault("property.identifier", "")).append("> : ").append(predicateType).append(" ").append(proValues.getOrDefault("property.index", "")).append(" ").append(".\n");
                                    schema.append("<").append(addTypeIdentifier).append(".").append("createTime").append("> : ").append("int").append(" ").append("@index(int)").append(" ").append(".\n");
                                    schema.append("<").append(addTypeIdentifier).append(".").append("updateTime").append("> : ").append("int").append(" ").append("@index(int)").append(" ").append(".\n");
                                    DgraphProto.Operation operation = DgraphProto.Operation.newBuilder().setSchema(schema.toString()).build();
                                    dgraphClient.alter(operation);
                                }
                                // 确认关系模型
                                if (!instance.getRelationInfoList().isEmpty()) {
                                    for (Newvcms.RelationInfo relationInfo : instance.getRelationInfoList()) {
                                        if (StringUtils.isBlank(relationInfo.getRelationIdentifier())) {
                                            createResultBuilder.setCode(Result.RELATION_NOT_FOUND.getCode()).setMessage(Result.RELATION_NOT_FOUND.getMessage());
                                            execFlag = false;
                                            break;
                                        }
                                        // 确认关系是否存在
                                        Triple<Boolean, String, Integer> hasRelation = instanceUtil.checkRelation(relationInfo.getRelationIdentifier(), relationInfo.getSourceIdentifier(), relationInfo.getTargetIdentifier());
                                        if (!hasRelation.getLeft()) {
                                            createResultBuilder.setCode(hasRelation.getRight()).setMessage(hasRelation.getMiddle());
                                            execFlag = false;
                                            break;
                                        }
                                        if (!relationInfo.getRelationUidList().isEmpty()) {
                                            // 判断模型关系是否对应
                                            String checkIdentifier = relationInfo.getSourceIdentifier();
                                            if (instance.getTypeIdentifier().equals(relationInfo.getSourceIdentifier())) {
                                                checkIdentifier = relationInfo.getTargetIdentifier();
                                            }
                                            List<String> checkUidList = new ArrayList<>();
                                            for (String uid : relationInfo.getRelationUidList()) {
                                                if (uid.matches("_:(.*)")) {
                                                    if (!uidIdentifierMap.getOrDefault(uid, "").equals(checkIdentifier)) {
                                                        createResultBuilder.setCode(Result.UID_LIST_NOT_MATCH.getCode()).setMessage(Result.UID_LIST_NOT_MATCH.getMessage());
                                                        execFlag = false;
                                                        break;
                                                    }
                                                } else {
                                                    checkUidList.add(uid);
                                                }
                                            }
                                            if (!execFlag) {
                                                break;
                                            }
                                            if (!checkUidList.isEmpty()) {
                                                boolean checkResult = instanceUtil.checkType(checkUidList, checkIdentifier);
                                                if (!checkResult) {
                                                    createResultBuilder.setCode(Result.UID_LIST_NOT_MATCH.getCode()).setMessage(Result.UID_LIST_NOT_MATCH.getMessage());
                                                    execFlag = false;
                                                    break;
                                                }
                                            }
                                            List<Map<String, String>> relationList = new ArrayList<>();
                                            for (String uid : relationInfo.getRelationUidList()) {
                                                // 正向&反向关系建立
                                                if (relationInfo.getSourceIdentifier().equals(identifier)) {
                                                    // 正向关系建立
                                                    Map<String, String> relationMap = new HashMap<>();
                                                    relationMap.put("uid", uid);
                                                    relationList.add(relationMap);
                                                } else {
                                                    // 反向关系建立
                                                    Map<String, Object> relationReverseMap = new HashMap<>();
                                                    List<Map> relList = new ArrayList<>();
                                                    Map<String, Object> relMap = new HashMap<>();
                                                    relMap.put("uid", instance.getUid());
                                                    relList.add(relMap);
                                                    relationReverseMap.put("uid", uid);
                                                    relationReverseMap.put(relationInfo.getRelationIdentifier(), relList);
                                                    mapList.add(relationReverseMap);
                                                }
                                            }
                                            realMap.put(relationInfo.getRelationIdentifier(), relationList);
                                        }
                                    }
                                    if (!execFlag) {
                                        break;
                                    }
                                }
                            } else {
                                createResultBuilder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
                                execFlag = false;
                                break;
                            }
                            realMap.put(identifier + ".createTime", System.currentTimeMillis());
                            realMap.put(identifier + ".updateTime", System.currentTimeMillis());
                            mapList.add(realMap);
                        } else {
                            responseObserver.onNext(createResultBuilder.setMessage(Result.INVALID_ARGUMENT.getMessage()).setCode(Result.INVALID_ARGUMENT.getCode()).build());
                            execFlag = false;
                            break;
                        }
                    }

                    if (execFlag && !mapList.isEmpty()) {
                        // 执行插入数据
                        log.info("createInstances Request: {}", mapList);
                        DgraphProto.Mutation mutation = DgraphProto.Mutation.newBuilder().setSetJson(ByteString.copyFromUtf8(JSONObject.toJSONString(mapList))).build();
                        List<String> uids = null;
                        try {
                            var mutateResponse = transaction.mutate(mutation);
                            uids = Optional.ofNullable(mutateResponse).map(m -> new ArrayList<>(m.getUidsMap().values())).get();
                            log.info("createInstances Response: {}", uids);
                            transaction.commit();
                            createResultBuilder.setCode(Result.OK.getCode()).setMessage(Result.OK.getMessage()).addAllUid(uids);

                            // 后置操作
                            Newvcms.ExtPluginRequest.Builder extPluginRequestAfter = Newvcms.ExtPluginRequest.newBuilder();
                            extPluginRequestAfter.setBeforeOrAfter("after").setMethodIdentifier("createInstance").putAllHeaderMap(requestStruct.getHeaderMap()).setToken(requestStruct.getToken()).setProductId(requestStruct.getProductId()).setInstanceCreateRequest(request).setData(extPairBefore.getValue().getData()).setCreateResult(createResultBuilder.build());
                            // 前置返回结果
                            Pair<Boolean, Newvcms.ExtPluginResponse> extPairAfter = ExtendPluginUtil.run(instanceUtil.getExtPluginHost("after", "createInstance"), extPluginRequestAfter.build());
                            if (!extPairAfter.getKey()) {
                                log.info("createInstances 执行后置失败:{}", extPairAfter.getValue().getMessage());
                                createResultBuilder.setCode(extPairAfter.getValue().getCreateResult().getCode()).setMessage(extPairAfter.getValue().getMessage());
                            } else {
                                if (extPluginRequestAfter.hasCreateResult()) {
                                    createResultBuilder.clearUid();
                                    createResultBuilder.setCode(extPairAfter.getValue().getCreateResult().getCode()).setMessage(extPairAfter.getValue().getCreateResult().getMessage()).addAllUid(extPairAfter.getValue().getCreateResult().getUidList());
                                }
                            }
                        } catch (Exception e) {
                            // responseObserver.onError(e);
                            log.error("createInstances 执行error: {}", e.getMessage());
                            createResultBuilder.setCode(Result.INTERNAL.getCode()).setMessage(e.getMessage());
                        } finally {
                            transaction.discard();
                        }
                    }
                } else {
                    createResultBuilder.setCode(extPairBefore.getValue().getCode()).setMessage(extPairBefore.getValue().getMessage());
                    log.info("前置添加错误: {}", createResultBuilder.build());
                }
            }
        } catch (Exception e) {
            log.error("添加数据错误: ", e);
            createResultBuilder.setCode(Result.UNAUTHENTICATED.getCode()).setMessage("添加数据错误！");
        }
        log.info("createInstance return: {}", createResultBuilder.build());
        responseObserver.onNext(createResultBuilder.build());
        responseObserver.onCompleted();
    }

    /**
     * 完善实例数据
     * @param identifier
     * @param dataMap
     * @param realMap
     * @return
     */
    public Map completeInstanceMap(String identifier, Map<String, String> dataMap, Map<String, Object> realMap) {
        // instance.identifier
        String instance_identifier = "instance.identifier";
        if (dataMap.containsKey(instance_identifier)) {
            realMap.put(instance_identifier, convert.convertValueByType(dataMap.get(instance_identifier), "string"));
        } else {
            // 随机一个ID
            realMap.put(instance_identifier, UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        }
        // instance.isa
        String instance_isa = "instance.isa";
        realMap.put(instance_isa, new String[]{identifier});

        // dgraph.type
        String dgraph_type = "dgraph.type";
        if (dataMap.containsKey(dgraph_type)) {
            realMap.put(dgraph_type, dataMap.get(dgraph_type));
        } else {
            realMap.put(dgraph_type, identifier);
        }

        return realMap;
    }

    /**
     * 更新实例
     * @param request
     * @param responseObserver
     */
    @Override
    public void updateInstance(Newvcms.InstanceUpdateRequest request, StreamObserver<Newvcms.UpdateResult> responseObserver) {
        log.info("updateInstance Params: {}", request);
        var updateResultBuilder = Newvcms.UpdateResult.newBuilder();
        updateResultBuilder.setCode(Result.DATA_LOSS.getCode()).setMessage(Result.DATA_LOSS.getMessage());
        // 创建事务
        var transaction = dgraphClient.newTransaction();
        // 入参检查
        var flag = true;
        if (Objects.isNull(request)) {
            flag = false;
            updateResultBuilder.setMessage(Result.INVALID_ARGUMENT.getMessage()).setCode(Result.INVALID_ARGUMENT.getCode());
        }
        List<Newvcms.InstanceInfo> instancesList = request.getInstancesList();
        boolean addType = false;
        String addTypeIdentifier = "";
        for (Newvcms.InstanceInfo instanceInfo : instancesList) {
            if (instanceInfo.getTypeIdentifier().equals("type")) {
                addTypeIdentifier = instanceInfo.getValuesMap().get("type.identifier");
                addType = true;
            }
            if (StringUtils.isBlank(instanceInfo.getTypeIdentifier())) {
                flag = false;
                updateResultBuilder.setMessage(Result.INVALID_ARGUMENT.getMessage()).setCode(Result.INVALID_ARGUMENT.getCode());
                break;
            }
            if (instanceInfo.getValuesMap().isEmpty() && instanceInfo.getRelationInfoList().isEmpty()) {
                flag = false;
                updateResultBuilder.setMessage(Result.INVALID_ARGUMENT.getMessage()).setCode(Result.INVALID_ARGUMENT.getCode());
                break;
            }
            if (instanceInfo.getUid().isEmpty()) {
                flag = false;
                updateResultBuilder.setMessage(Result.INVALID_ARGUMENT.getMessage()).setCode(Result.INVALID_ARGUMENT.getCode());
                break;
            }
        }
        try {
            if (flag) {
                // 前置操作
                Newvcms.ExtPluginRequest.Builder extPluginRequestBefore = Newvcms.ExtPluginRequest.newBuilder();
                extPluginRequestBefore.setBeforeOrAfter("before").setMethodIdentifier("updateInstance").putAllHeaderMap(requestStruct.getHeaderMap()).setToken(requestStruct.getToken()).setProductId(requestStruct.getProductId()).setInstanceUpdateRequest(request);
                // 前置返回结果
                Pair<Boolean, Newvcms.ExtPluginResponse> extPairBefore = ExtendPluginUtil.run(instanceUtil.getExtPluginHost("before", "updateInstance"), extPluginRequestBefore.build());
                // 如果前置返回结果为true
                if (extPairBefore.getKey()) {
                    if (extPairBefore.getValue().hasInstanceUpdateRequest()) {
                        request = extPairBefore.getValue().getInstanceUpdateRequest();
                    }
                    instancesList = request.getInstancesList();
                    List<Map> mapList = new ArrayList<>();
                    boolean execFlag = true;
                    for (Newvcms.InstanceInfo instance : instancesList) {
                        String identifier = instance.getTypeIdentifier();
                        String uid = instance.getUid();
                        Map<String, String> dataMap = instance.getValuesMap();
                        // 获取模型的有效属性   = // 获取元数据
                        var type_propertys = convert.getPropertyStruct(identifier);
                        if (Objects.nonNull(type_propertys) && type_propertys.length > 0) {
                            // 根据属性元数据  实例数据   模型标识   生成新的JsonMap
                            var realMap = convert.convertToJsonMap(identifier, type_propertys, dataMap);
                            // uid
                            if (StringUtils.isNotBlank(uid)) {
                                realMap.put("uid", uid);
                            }
                            // 新版模型创建
                            if (addType && Objects.equals("property", identifier) && (StringUtils.isBlank(uid) || uid.matches("_:(.*)"))) {
                                Map<String, String> proValues = instance.getValuesMap();
                                StringBuilder schema = new StringBuilder();
                                String predicateType = instanceUtil.getPredicateType(proValues.getOrDefault("property.type", ""));
                                schema.append("<").append(addTypeIdentifier).append(".").append(proValues.getOrDefault("property.identifier", "")).append("> : ").append(predicateType).append(" ").append(proValues.getOrDefault("property.index", "")).append(" ").append(".\n");
                                schema.append("<").append(addTypeIdentifier).append(".").append("createTime").append("> : ").append("int").append(" ").append("@index(int)").append(" ").append(".\n");
                                schema.append("<").append(addTypeIdentifier).append(".").append("updateTime").append("> : ").append("int").append(" ").append("@index(int)").append(" ").append(".\n");
                                DgraphProto.Operation operation = DgraphProto.Operation.newBuilder().setSchema(schema.toString()).build();
                                dgraphClient.alter(operation);
                            }
                            // 建立关系数据
                            if (!instance.getRelationInfoList().isEmpty()) {
                                for (Newvcms.RelationInfo relationInfo : instance.getRelationInfoList()) {
                                    if (StringUtils.isBlank(relationInfo.getRelationIdentifier())) {
                                        updateResultBuilder.setCode(Result.RELATION_NOT_FOUND.getCode()).setMessage(Result.RELATION_NOT_FOUND.getMessage());
                                        execFlag = false;
                                        break;
                                    }
                                    // 确认关系是否存在
                                    Triple<Boolean, String, Integer> hasRelation = instanceUtil.checkRelation(relationInfo.getRelationIdentifier(), relationInfo.getSourceIdentifier(), relationInfo.getTargetIdentifier());
                                    if (!hasRelation.getLeft()) {
                                        updateResultBuilder.setCode(hasRelation.getRight()).setMessage(hasRelation.getMiddle());
                                        execFlag = false;
                                        break;
                                    }
                                    // 处理边集关系
                                    Boolean edgeManage = instanceUtil.EdgeManage(uid, relationInfo.getTargetIdentifier(), relationInfo.getRelationIdentifier(), relationInfo.getEdgeEnum(), transaction);
                                    if (!edgeManage) {
                                        updateResultBuilder.setCode(Result.EDGE_MANAGER_ERROR.getCode()).setMessage(Result.EDGE_MANAGER_ERROR.getMessage());
                                        execFlag = false;
                                        break;
                                    }
                                    if (!relationInfo.getRelationUidList().isEmpty()) {
                                        // 判断模型关系是否对应
                                        String checkIdentifier = relationInfo.getSourceIdentifier();
                                        if (instance.getTypeIdentifier().equals(relationInfo.getSourceIdentifier())) {
                                            checkIdentifier = relationInfo.getTargetIdentifier();
                                        }
                                        boolean checkResult = instanceUtil.checkType(relationInfo.getRelationUidList(), checkIdentifier);
                                        if (!checkResult) {
                                            updateResultBuilder.setCode(Result.UID_LIST_NOT_MATCH.getCode()).setMessage(Result.UID_LIST_NOT_MATCH.getMessage());
                                            execFlag = false;
                                            break;
                                        }
                                        List<Map<String, String>> relationList = new ArrayList<>();

                                        // 边关系建立
                                        for (String realationUid : relationInfo.getRelationUidList()) {
                                            // 正向&反向关系建立
                                            if (relationInfo.getSourceIdentifier().equals(identifier)) {
                                                // 正向关系建立
                                                Map<String, String> relationMap = new HashMap<>();
                                                relationMap.put("uid", realationUid);
                                                relationList.add(relationMap);
                                            } else {
                                                // 反向关系建立
                                                Map<String, Object> relationReverseMap = new HashMap<>();
                                                List<Map> relList = new ArrayList<>();
                                                Map<String, Object> relMap = new HashMap<>();
                                                relMap.put("uid", instance.getUid());
                                                relList.add(relMap);
                                                relationReverseMap.put("uid", realationUid);
                                                relationReverseMap.put(relationInfo.getRelationIdentifier(), relList);
                                                mapList.add(relationReverseMap);
                                            }
                                        }
                                        realMap.put(relationInfo.getRelationIdentifier(), relationList);
                                    }
                                }
                                if (!execFlag) {
                                    break;
                                }
                            }
                            // 修改instance的
                            realMap.putAll(convert.convertToJsonMap("instance", convert.getPropertyStruct("instance"), dataMap));
                            realMap.remove(identifier + ".createTime");
                            realMap.put(identifier + ".updateTime", System.currentTimeMillis());
                            realMap.put(identifier + ".status", 1);
                            realMap.put("instance.isa", Collections.singletonList(identifier));
                            realMap.put("instance.status", 1);
                            String newUid = (String) realMap.get("uid");
                            if (!realMap.containsKey("instance.identifier") && newUid.matches("_:(.*)")) {
                                realMap.put("instance.identifier", UUID.randomUUID().toString().replace("-", "").substring(0, 16));
                                realMap.put(identifier + ".createTime", System.currentTimeMillis());
                            }
                            // 放入整体数据
                            mapList.add(realMap);
                        } else {
                            updateResultBuilder.setCode(Result.UNAVAILABLE.getCode()).setMessage(Result.UNAVAILABLE.getMessage());
                            break;
                        }
                    }
                    // 执行修改操作
                    if (execFlag && !mapList.isEmpty()) {
                        log.info("updateInstance Request: {}", mapList);
                        DgraphProto.Mutation mutation = DgraphProto.Mutation.newBuilder().setSetJson(ByteString.copyFromUtf8(JSONObject.toJSONString(mapList))).build();
                        try {
                            DgraphProto.Response response = transaction.mutate(mutation);
                            log.info("updateInstance Response: {}", response);
                            transaction.commit();
                            if (Objects.nonNull(response)) {
                                updateResultBuilder.setCode(Result.OK.getCode()).setMessage(Result.OK.getMessage());
                                // 后置操作
                                Newvcms.ExtPluginRequest.Builder extPluginRequestAfter = Newvcms.ExtPluginRequest.newBuilder();
                                extPluginRequestAfter.setBeforeOrAfter("after").setMethodIdentifier("updateInstance").putAllHeaderMap(requestStruct.getHeaderMap()).setProductId(requestStruct.getProductId()).setToken(requestStruct.getToken()).setInstanceUpdateRequest(request).setData(extPairBefore.getValue().getData()).setUpdateResult(updateResultBuilder.build());
                                // 前置返回结果
                                Pair<Boolean, Newvcms.ExtPluginResponse> extPairAfter = ExtendPluginUtil.run(instanceUtil.getExtPluginHost("after", "updateInstance"), extPluginRequestAfter.build());
                                if (!extPairAfter.getKey()) {
                                    log.info("updateInstance 执行后置失败:{}", extPairAfter.getValue().getMessage());
                                    updateResultBuilder.setCode(extPairAfter.getValue().getCreateResult().getCode()).setMessage(extPairAfter.getValue().getMessage());
                                } else {
                                    if (extPairAfter.getValue().hasUpdateResult()) {
                                        updateResultBuilder.setCode(extPairAfter.getValue().getUpdateResult().getCode()).setMessage(extPairAfter.getValue().getUpdateResult().getMessage());
                                    }
                                }
                            }
                        } catch (Exception e) {
                            log.error("updateInstance 执行error: {}", e.getMessage());
                            // responseObserver.onError(e);
                            updateResultBuilder.setCode(Result.INTERNAL.getCode()).setMessage(e.getMessage());
                        } finally {
                            transaction.discard();
                        }
                    }
                } else {
                    updateResultBuilder.setCode(extPairBefore.getValue().getCode()).setMessage(extPairBefore.getValue().getMessage());
                    log.info("前置更新数据错误: {}", updateResultBuilder.build());
                }
            } else {
                updateResultBuilder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
            }
        } catch (Exception e) {
            log.error("修改数据错误: ", e);
            updateResultBuilder.setCode(Result.UNAUTHENTICATED.getCode()).setMessage("修改数据错误！");
        }
        log.info("updateInstance return: {}", updateResultBuilder.build());
        responseObserver.onNext(updateResultBuilder.build());
        responseObserver.onCompleted();
    }

    /**
     * @param identifiers
     * @param uid
     * @return
     */
    public List<String> filterInvalidIdentifierForUid(List<String> identifiers, String uid) {
        StringBuilder propertyQuery = new StringBuilder("{ data(func:uid(");
        propertyQuery.append(uid).append(")){");
        identifiers.stream().forEach(i -> {
            propertyQuery.append(i).append(":").append(i).append(".status ");
        });
        propertyQuery.append("}}");
        var queryResponse = dgraphClient.newReadOnlyTransaction().query(propertyQuery.toString());
        // 查一下没数据的是否正确
        String s = Optional.ofNullable(queryResponse).map(r -> r.getJson().toStringUtf8()).get();
        Map<String, Integer> map = (Map<String, Integer>) JSONPath.read(s, "$['data'][0]");
        List list = new ArrayList();
        if (!CollectionUtils.isEmpty(map)) {
            list = map.entrySet().stream().filter(e -> Objects.equals(1, e.getValue()) || Objects.equals("1", e.getValue())).map(a -> a.getKey()).collect(Collectors.toList());
        }
        return list;
    }

    public TypeStruct getTypeStruct(String identifier) {
        StringBuilder propertyQuery = new StringBuilder("{data(func:eq(type.identifier,");
        propertyQuery.append(identifier);
        propertyQuery.append("))@filter(eq(type.status,1))");
        propertyQuery.append("{uid instance_identifier:instance.identifier instance_isa:instance.isa type_identifier:type.identifier type_extend:type.extend type_name:type.name type_category:type.category type_options:type.options type_property:type.property @filter(eq(property.status,1)){ uid instance_isa:instance.isa instance_identifier:instance.identifier property_identifier: property.identifier property_index:property.index property_type:property.type property_options:property.options property_default:property.default property_description:property.description property_name:property.name property_placeholder:property.placeholder property_status:property.status  property_PropertyRule:property.PropertyRule @filter(eq(PropertyRule.status, 1)){ " + convert.getPropertyRuleAsALias() + " }}}}");
        var queryResponse = dgraphClient.newReadOnlyTransaction().query(propertyQuery.toString());
        // 查一下没数据的是否正确
        String s = Optional.ofNullable(queryResponse).map(r -> r.getJson().toStringUtf8()).get();
        TypeStruct typeStruct = JSONPath.read(s, "$['data'][0]", TypeStruct.class);
        if (Objects.nonNull(typeStruct)) {
            return typeStruct;
        }
        return null;
    }

    /**
     * 查询模型实例  可实现分页  过滤   排序功能
     * @param request
     * @param responseObserver
     */
    @Override
    public void findInstance(Newvcms.InstanceFindRequest request, StreamObserver<Newvcms.InstanceFindResponse> responseObserver) {
        log.info("findInstance Params: {}", request);
        Newvcms.InstanceFindResponse.Builder builder = Newvcms.InstanceFindResponse.newBuilder();
        builder.setCode(Result.DATA_LOSS.getCode()).setMessage(Result.DATA_LOSS.getMessage());
        var flag = true;
        // 入参检查
        List<Newvcms.SearchCondition> searchConditionList = request.getConditionList();
        if (searchConditionList.isEmpty()) {
            flag = false;
            builder.setCode(Result.DATA_LOSS.getCode()).setMessage(Result.DATA_LOSS.getMessage());
        }
        for (Newvcms.SearchCondition searchCondition : searchConditionList) {
            if (StringUtils.isBlank(searchCondition.getTypeIdentifier())) {
                flag = false;
                builder.setMessage(Result.INVALID_ARGUMENT.getMessage()).setCode(Result.INVALID_ARGUMENT.getCode());
            }
        }
        try {
            if (flag) {
                // 前置操作
                Newvcms.ExtPluginRequest.Builder extPluginRequestBefore = Newvcms.ExtPluginRequest.newBuilder();
                extPluginRequestBefore.setBeforeOrAfter("before").setMethodIdentifier("findInstance").putAllHeaderMap(requestStruct.getHeaderMap()).setToken(requestStruct.getToken()).setProductId(requestStruct.getProductId()).setInstanceFindRequest(request);
                // 前置返回结果
                Pair<Boolean, Newvcms.ExtPluginResponse> extPairBefore = ExtendPluginUtil.run(instanceUtil.getExtPluginHost("before", "findInstance"), extPluginRequestBefore.build());
                if (extPairBefore.getKey()) {
                    if (extPairBefore.getValue().hasInstanceFindRequest()) {
                        request = extPairBefore.getValue().getInstanceFindRequest();
                    }
                    // 如果前置返回结果为true
                    Transaction newReadOnlyTransaction = dgraphClient.newReadOnlyTransaction();
                    // 接收查询结果
                    List<Newvcms.FindResponse> findResponseList = new ArrayList<>();
                    boolean execFlag = true;
                    // 获取前置修改的参数
                    searchConditionList = request.getConditionList();
                    for (Newvcms.SearchCondition searchCondition : searchConditionList) {
                        Newvcms.FindResponse.Builder findResponseBuilder = Newvcms.FindResponse.newBuilder();
                        String identifier = searchCondition.getTypeIdentifier();
                        // 查询状态正常模型的正常状态属性
                        PropertyStruct[] propertys = convert.getPropertyStruct(identifier);
                        if (Objects.nonNull(propertys) && propertys.length > 0) {
                            boolean groupBy = searchCondition.getIsGroupby();
                            Triple<Boolean, String, Integer> queryCount = instanceUtil.getSearchCondition(searchCondition, true, true);
                            // System.out.println(queryCount.getMiddle());
                            if (!queryCount.getLeft() || StringUtils.isBlank(queryCount.getMiddle())) {
                                builder.setCode(queryCount.getRight()).setMessage(queryCount.getMiddle());
                                execFlag = false;
                                break;
                            }
                            Triple<Boolean, String, Integer> queryData = instanceUtil.getSearchCondition(searchCondition, true, false);
                            // System.out.println(queryData.getMiddle());
                            if (!queryData.getLeft() || StringUtils.isBlank(queryData.getMiddle())) {
                                builder.setCode(queryData.getRight()).setMessage(queryData.getMiddle());
                                execFlag = false;
                                break;
                            }
                            try {
                                // 分页和总数统计
                                log.info("查询count语句：{}", queryCount.getMiddle());
                                DgraphProto.Response countResponse = newReadOnlyTransaction.query(queryCount.getMiddle());
                                // 查询结果
                                if (!groupBy) {
                                    findResponseBuilder.setPage(searchCondition.getPage()).setPageSize(searchCondition.getPageSize());
                                    findResponseBuilder.setTotal(countResponse.getJson().toStringUtf8());
                                    log.info("查询data语句：{}", queryData.getMiddle());
                                    DgraphProto.Response queryResponse = newReadOnlyTransaction.query(queryData.getMiddle());
                                    findResponseBuilder.setData(queryResponse.getJson().toStringUtf8());
                                } else {
                                    findResponseBuilder.setData(countResponse.getJson().toStringUtf8());
                                }
                            } catch (Exception e) {
                                log.error("查询语句定位 ABORTED ：{}---{}", e.getMessage(), queryData);
                                builder.setCode(Result.ABORTED.getCode()).setMessage(Result.ABORTED.getMessage());
                                execFlag = false;
                                break;
                            }
                            findResponseList.add(findResponseBuilder.build());
                        } else {
                            execFlag = false;
                            builder.setCode(Result.INVALID_MODEL.getCode()).setMessage(Result.INVALID_MODEL.getMessage());
                            break;
                        }
                    }
                    if (execFlag) {
                        builder.setCode(Result.OK.getCode()).setMessage(Result.OK.getMessage()).addAllResult(findResponseList);
                    }
                    // 后置操作
                    Newvcms.ExtPluginRequest.Builder extPluginRequestAfter = Newvcms.ExtPluginRequest.newBuilder();
                    extPluginRequestAfter.setBeforeOrAfter("after").setMethodIdentifier("findInstance").putAllHeaderMap(requestStruct.getHeaderMap()).setToken(requestStruct.getToken()).setProductId(requestStruct.getProductId()).setInstanceFindRequest(request).setData(extPairBefore.getValue().getData()).setInstanceFindResponse(builder.build());
                    // 后置返回结果
                    Pair<Boolean, Newvcms.ExtPluginResponse> extPairAfter = ExtendPluginUtil.run(instanceUtil.getExtPluginHost("after", "findInstance"), extPluginRequestAfter.build());
                    if (!extPairAfter.getKey()) {
                        log.info("findInstance 执行后置失败:{}", extPairAfter);
                        builder.setCode(extPairAfter.getValue().getCode()).setMessage(extPairAfter.getValue().getMessage());
                    } else {
                        if (extPairAfter.getValue().hasInstanceFindResponse() && extPairAfter.getValue().getInstanceFindResponse().getResultList().size() > 0) {
                            builder.clearResult();
                            builder.setCode(extPairAfter.getValue().getInstanceFindResponse().getCode()).setMessage(extPairAfter.getValue().getInstanceFindResponse().getMessage()).addAllResult(extPairAfter.getValue().getInstanceFindResponse().getResultList());
                        }
                    }
                } else {
                    builder.setCode(extPairBefore.getValue().getCode()).setMessage(extPairBefore.getValue().getMessage());
                    log.info("前置查找数据错误: {}", builder.build());
                }
            } else {
                builder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
            }
        } catch (Exception e) {
            log.error("查找数据错误: ", e);
            builder.setCode(Result.UNAUTHENTICATED.getCode()).setMessage("查找数据错误！");
        }
        log.info("findInstance return: {}", builder.build());
        responseObserver.onNext(builder.build());
        responseObserver.onCompleted();
    }

    /**
     * 根据uid和identifier查询实例
     * @param request
     * @param responseObserver
     */
    @Override
    public void findInstanceById(Newvcms.InstanceFindByIdRequest request, StreamObserver<Newvcms.InstanceFindByIdResponse> responseObserver) {

//        Newvcms.InstanceFindByIdResponse instanceFindByIdResponse = null;
        Newvcms.InstanceFindByIdResponse.Builder builder = Newvcms.InstanceFindByIdResponse.newBuilder();
        builder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
        var uid = request.getUid();
        List<String> identifiersList = request.getIdentifiersList().asByteStringList().stream().map(s -> s.toStringUtf8()).collect(Collectors.toList());
        // 入参检查
        var flag = true;
        if (Objects.isNull(request)) {
            flag = false;
            builder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
        }
        if (StringUtils.isBlank(uid)) {
            flag = false;
            builder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
        }
        if (CollectionUtils.isEmpty(identifiersList)) {
            flag = false;
            builder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
        }
        if (flag) {
            // 过滤掉无用的identifier
            identifiersList = filterInvalidIdentifierForUid(identifiersList, uid);
            var stateQuery = new StringBuilder("{ data(func:uid(");
            stateQuery.append(uid).append(")) ");
            // 求出每个identifier的属性值
            identifiersList.forEach(i -> {
                var propertyStruct = convert.getPropertyStruct(i);
                // todo 查询关系
                String stringBuilder = "{ uid instance.isa instance.identifier " + instanceUtil.appendProperty(i, propertyStruct, Collections.emptyList(), Collections.emptyList(), 1) + "}";
                stateQuery.append(stringBuilder);
            });
            if (identifiersList.isEmpty()) {
                stateQuery.append("{ uid instance.isa instance.identifier}");
            }
            // 添加结束标志
            stateQuery.append("}");
            log.info("findInstanceById 查询语句：{}", stateQuery.toString());
            var readOnlyTransaction = dgraphClient.newReadOnlyTransaction();
            var queryResponse = readOnlyTransaction.query(stateQuery.toString());
            builder.setData(Optional.ofNullable(queryResponse).map(q -> q.getJson().toStringUtf8()).get()).setCode(Result.OK.getCode()).setMessage(Result.OK.getMessage());
        }
        responseObserver.onNext(builder.build());
        responseObserver.onCompleted();
    }

    @Override
    public void deleteInstance(Newvcms.InstanceDeleteRequest request, StreamObserver<Newvcms.DeleteResult> responseObserver) {
        log.info("deleteInstance Params: {}", request);
        Newvcms.DeleteResult.Builder deleteBuilder = Newvcms.DeleteResult.newBuilder();
        // 入参检查
        List<Newvcms.DeleteInfo> deleteInfoList = request.getDeleteInfoList();
        var flag = true;
        if (deleteInfoList.isEmpty()) {
            flag = false;
            deleteBuilder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
        }

        try {
            if (flag) {
                // 前置
                Newvcms.ExtPluginRequest.Builder extPluginRequestBefore = Newvcms.ExtPluginRequest.newBuilder();
                extPluginRequestBefore.setBeforeOrAfter("before").setMethodIdentifier("deleteInstance").putAllHeaderMap(requestStruct.getHeaderMap()).setToken(requestStruct.getToken()).setProductId(requestStruct.getProductId()).setInstanceDeleteRequest(request);
                // 前置返回结果
                Pair<Boolean, Newvcms.ExtPluginResponse> extPairBefore = ExtendPluginUtil.run(instanceUtil.getExtPluginHost("before", "deleteInstance"), extPluginRequestBefore.build());
                // 如果前置返回结果为true
                if (extPairBefore.getKey()) {
                    if (extPairBefore.getValue().hasInstanceDeleteRequest()) {
                        request = extPairBefore.getValue().getInstanceDeleteRequest();
                    }
                    deleteInfoList = request.getDeleteInfoList();
                    boolean execFlag = true;
                    AtomicInteger count = new AtomicInteger();
                    List<Map> deleteList = new ArrayList<>();
                    for (Newvcms.DeleteInfo deleteInfo : deleteInfoList) {
                        if (StringUtils.isBlank(deleteInfo.getIdentifier()) || StringUtils.isBlank(deleteInfo.getUid())) {
                            execFlag = false;
                            deleteBuilder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
                            break;
                        }
                        // 循环遍历数组内所有语句
                        List<Newvcms.RelationDeleteInfo> relationList = deleteInfo.getRelationDeleteInfoList();
                        Map map = new HashMap<>();
                        if (Newvcms.OperationEnum.RELATION_VALUE == request.getOperationValue()) {
                            if (StringUtils.isBlank(deleteInfo.getIdentifier()) || StringUtils.isBlank(deleteInfo.getUid()) || relationList.isEmpty()) {
                                execFlag = false;
                                deleteBuilder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
                                break;
                            }
                            map.put("uid", deleteInfo.getUid());
                            for (Newvcms.RelationDeleteInfo relation : relationList) {
                                if (relation.getRelationUidList().isEmpty()) {
                                    execFlag = false;
                                    deleteBuilder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
                                    break;
                                }
                                List<Map> uidList = new ArrayList<>();
                                for (String uid : relation.getRelationUidList()) {
                                    Map<String, String> uidMap = new HashMap<>();
                                    uidMap.put("uid", uid);
                                    uidList.add(uidMap);
                                }
                                map.put(relation.getRelationIdentifier(), uidList);
                            }
                        } else if (Newvcms.OperationEnum.PROPERTY_VALUE == request.getOperationValue()) {
                            if (deleteInfo.getPropertyListDeleteCount() == 0) {
                                execFlag = false;
                                deleteBuilder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
                                break;
                            }
                            map.put("uid", deleteInfo.getUid());
                            for (Newvcms.PropertyListDelete propertyList : deleteInfo.getPropertyListDeleteList()) {
                                map.put(propertyList.getProperty(), propertyList.getValueList());
                            }
                        } else {
                            map.put("uid", deleteInfo.getUid());
                            map.put(deleteInfo.getIdentifier() + ".status", "0");
                        }
                        if (!execFlag) {
                            break;
                        }
                        map.put(deleteInfo.getIdentifier() + ".updateTime", System.currentTimeMillis());
                        deleteList.add(map);
                        // 循环记录语句循环次数，提供删除次数
                        count.addAndGet(1);
                    }
                    // 删除结果集判断
                    if (deleteList.isEmpty()) {
                        execFlag = false;
                        deleteBuilder.setCode(Result.DATA_LOSS.getCode()).setMessage(Result.DATA_LOSS.getMessage());
                    }
                    // 组装语句
                    String action = "set";
                    if (Newvcms.OperationEnum.NORMAL_VALUE != request.getOperationValue()) {
                        action = "delete";
                    }
                    String deleteQuery = JSONObject.toJSONString(deleteList);
                    // 执行操作
                    if (execFlag) {
                        // 打印语句拼接的结果
                        log.info("deleteInstance Request: {{}: {}}", action, deleteQuery);
                        // 执行删除
                        var del = dgraphClient.newTransaction();
                        DgraphProto.Mutation mu;
                        if (action.equals("set")) {
                            mu = DgraphProto.Mutation.newBuilder().setSetJson(ByteString.copyFromUtf8(deleteQuery)).build();
                        } else {
                            mu = DgraphProto.Mutation.newBuilder().setDeleteJson(ByteString.copyFromUtf8(deleteQuery)).build();
                        }
                        try {
                            var mutationResponse = del.mutate(mu);
                            log.info("deleteInstance Response: {}", mutationResponse);
                            del.commit();
                        } catch (Exception e) {
                            log.info(e.getMessage());
                        } finally {
                            // 提交之后  这个不做操作
                            // 没有提交 则重新提交事务
                            del.discard();
                        }
                        deleteBuilder.setNum(count.intValue()).setCode(Result.OK.getCode()).setMessage(Result.OK.getMessage());
                        // 后置操作
                        Newvcms.ExtPluginRequest.Builder extPluginRequestAfter = Newvcms.ExtPluginRequest.newBuilder();
                        extPluginRequestAfter.setBeforeOrAfter("after").setMethodIdentifier("deleteInstance").putAllHeaderMap(requestStruct.getHeaderMap()).setToken(requestStruct.getToken()).setProductId(requestStruct.getProductId()).setInstanceDeleteRequest(request).setData(extPairBefore.getValue().getData()).setDeleteResult(deleteBuilder.build());
                        // 前置返回结果
                        Pair<Boolean, Newvcms.ExtPluginResponse> extPairAfter = ExtendPluginUtil.run(instanceUtil.getExtPluginHost("after", "deleteInstance"), extPluginRequestAfter.build());
                        if (!extPairAfter.getKey()) {
                            log.info("删除成功执行后置失败:{}", extPairAfter);
                            deleteBuilder.setCode(extPairAfter.getValue().getCreateResult().getCode()).setMessage(extPairAfter.getValue().getMessage());
                        } else {
                            if (extPairAfter.getValue().hasDeleteResult()) {
                                deleteBuilder.setCode(extPairAfter.getValue().getDeleteResult().getCode()).setMessage(extPairAfter.getValue().getDeleteResult().getMessage()).setData(extPairAfter.getValue().getDeleteResult().getData()).setNum(extPairAfter.getValue().getDeleteResult().getNum());
                            }
                        }
                    }
                } else {
                    deleteBuilder.setCode(extPairBefore.getValue().getCode()).setMessage(extPairBefore.getValue().getMessage()).setData(extPairBefore.getValue().getMessage());
                    log.info("前置删除数据错误: {}", deleteBuilder.build());
                }
            } else {
                deleteBuilder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
            }
        } catch (Exception e) {
            log.error("删除数据错误: ", e);
            deleteBuilder.setCode(Result.UNAUTHENTICATED.getCode()).setMessage("删除数据错误！");
        }
        log.info("deleteInstance return: {}", deleteBuilder.build());
        responseObserver.onNext(deleteBuilder.build());
        responseObserver.onCompleted();
    }

    @Override
    public void findMetaDataByIdentifier(Newvcms.MetaDataFindRequest request, StreamObserver<Newvcms.MetaDataFindResponse> responseObserver) {
        var identifier = request.getIdentifier();
        var builder = Newvcms.MetaDataFindResponse.newBuilder();
        builder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
        // 入参检查
        var flag = true;
        if (Objects.isNull(request)) {
            flag = false;
            builder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
        }
        if (StringUtils.isBlank(identifier)) {
            flag = false;
            builder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
        }
        if (flag) {
            // 判断是否是模型
            var typeStruct = getTypeStruct(identifier);
            builder.setData(JSONObject.toJSONString(typeStruct)).setCode(Result.OK.getCode()).setMessage(Result.OK.getMessage());
            log.info("findMetaDataByIdentifier 查询结果{}", JSONObject.toJSONString(typeStruct));
        } else {
            builder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
        }
        responseObserver.onNext(builder.build());
        responseObserver.onCompleted();
    }

    @Override
    public void batchImportInstanceStream(Newvcms.BatchImportRequest request, StreamObserver<Newvcms.BatchImportResponse> responseObserver) {
        Newvcms.BatchImportResponse.Builder batchCreateResultBuilder = Newvcms.BatchImportResponse.newBuilder();
        String uri = request.getFileUri();
        long success = 0L;
        long failed = 0L;
        try {
            if (StringUtils.isNotBlank(uri)) {
                Pair<Boolean, String> fileInfo = vfileUtil.download(uri);
                if (fileInfo.getKey()) {
                    Triple<Boolean, List<Map<String, Object>>, String> listMap = parseFileUtil.readExcelFile(fileInfo.getValue());
                    if (listMap.getLeft() && listMap.getMiddle().size() > 0) {
                        float amount = 30;
                        int count = 1;
                        if (listMap.getMiddle().size() > amount) {
                            count = (int) Math.ceil(listMap.getMiddle().size() / amount);
                        }
                        // 处理数据并返回结果
                        for (int i = 1; i <= count; i++) {
                            double persent = (i * Math.ceil(100.0 / count));
                            if (persent > 100) {
                                persent = 100;
                            }
                            List<Map<String, String>> mapList = new ArrayList<>();
                            // TODO
                            for (int j = 1; j <= amount; j++) {
                                Map<String, String> mapRes = new HashMap<>();
                                float index = (j + ((i - 1) * amount)) - 1;
                                if (listMap.getMiddle().size() <= (int) index) {
                                    break;
                                }
                                Map<String, Object> map = listMap.getMiddle().get((int) index);
                                // 前置
                                Newvcms.ExtPluginRequest.Builder extPluginRequestBefore = Newvcms.ExtPluginRequest.newBuilder();
                                extPluginRequestBefore.setBeforeOrAfter("before").setMethodIdentifier("batchImportInstanceStream").setData(JSONObject.toJSONString(map));
                                // 前置返回结果
                                Pair<Boolean, Newvcms.ExtPluginResponse> extPairBefore = ExtendPluginUtil.run(instanceUtil.getExtPluginHost("before", "deleteInstance"), extPluginRequestBefore.build());
                                // 如果前置返回结果为true
                                if (extPairBefore.getKey()) {
                                    DgraphProto.Mutation mutation = DgraphProto.Mutation.newBuilder().setSetJson(ByteString.copyFromUtf8(JSONObject.toJSONString(map))).build();
                                    Transaction transaction = dgraphClient.newTransaction();
                                    DgraphProto.Response response = transaction.mutate(mutation);
                                    transaction.commit();
                                    List<String> uids = Optional.ofNullable(response).map(m -> new ArrayList<>(m.getUidsMap().values())).get();
                                    log.info("batchImportInstanceStream 批量执行结果uid：{}", uids);
                                    if (uids.size() > 0) {
                                        success = success + 1;
                                        mapRes.put("result", "成功");
                                        mapRes.put("reason", "");
                                    } else {
                                        failed = failed + 1;
                                        mapRes.put("result", "失败");
                                        mapRes.put("reason", "上传数据失败");
                                    }
                                } else {
                                    log.info("batchImportInstanceStream 批量执行前置失败：{} - {}", extPairBefore.getValue().getMessage(), map);
                                    failed = failed + 1;
                                    mapRes.put("result", "失败");
                                    mapRes.put("reason", extPairBefore.getValue().getMessage());
                                }
                                mapList.add(mapRes);
                            }
                            Pair<Boolean, String> parseFile = parseFileUtil.setErrors(fileInfo.getValue(), (int) (amount * (i - 1)), mapList);
                            log.info("batchImportInstanceStream 上传Error记录：{}", parseFile);
                            if (!parseFile.getKey()) {
                                batchCreateResultBuilder.setCode(Result.UPLOAD_ERROR_FILE_FAILED.getCode()).setMessage(Result.UPLOAD_ERROR_FILE_FAILED.getMessage());
                                responseObserver.onNext(batchCreateResultBuilder.build());
                                responseObserver.onCompleted();
                                break;
                            }
                            if (persent >= 100) {
                                Pair<Boolean, String> uploadInfo = vfileUtil.upload(fileInfo.getValue());
                                log.info("batchImportInstanceStream 上传记录：{}", uploadInfo);
                                batchCreateResultBuilder.setMessage(uploadInfo.getValue());
                                if (!uploadInfo.getKey()) {
                                    batchCreateResultBuilder.setCode(Result.UPLOAD_FILE_FAILED.getCode()).setMessage(Result.UPLOAD_FILE_FAILED.getMessage()).setRateOfProgress("100%");
                                    responseObserver.onNext(batchCreateResultBuilder.build());
                                } else {
                                    batchCreateResultBuilder.setMessage(uploadInfo.getValue());
                                }
                            }
                            batchCreateResultBuilder.setCode(200).setSuccess(String.valueOf(success)).setFailed(String.valueOf(failed)).setRateOfProgress(persent + "%");
                            responseObserver.onNext(batchCreateResultBuilder.build());
                        }
                    } else {
                        batchCreateResultBuilder.setCode(Result.ABORTED.getCode()).setMessage(listMap.getRight());
                        responseObserver.onNext(batchCreateResultBuilder.build());
                    }
                } else {
                    batchCreateResultBuilder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(fileInfo.getValue());
                    responseObserver.onNext(batchCreateResultBuilder.build());
                }
            } else {
                batchCreateResultBuilder.setCode(Result.INVALID_ARGUMENT.getCode()).setMessage(Result.INVALID_ARGUMENT.getMessage());
                responseObserver.onNext(batchCreateResultBuilder.build());
            }
        } catch (Exception e) {
            log.error("batchImportInstanceStream 导入数据错误: {}", e.getMessage());
            batchCreateResultBuilder.setCode(Result.UNAUTHENTICATED.getCode()).setMessage("导入数据错误！");
        }
        responseObserver.onCompleted();
    }

    @Override
    public void findByScript(Newvcms.InstanceFindByScriptRequest request, StreamObserver<Newvcms.InstanceFindByScriptResponse> responseObserver) {
        boolean flag = true;
        int code = Result.OK.getCode();
        String message = Result.OK.getMessage();
        String result = "";
        Map<String, String> data = request.getArgsMap();
        String scriptName = request.getScriptName();
        if (StringUtils.isBlank(scriptName)) {
            flag = false;
            code = Result.INVALID_ARGUMENT.getCode();
            message = Result.INVALID_ARGUMENT.getMessage();
        }
        if (flag) {
            try {
                List<Map<String, String>> scriptInfo = convertUtil.getConvertScript(scriptName);
                if (scriptInfo.isEmpty()) {
                    code = Result.SCRIPT_NOT_FOUND.getCode();
                    message = Result.SCRIPT_NOT_FOUND.getMessage();
                } else {
                    String dql = convertUtil.formatJson(scriptInfo.get(0), null, true);
                    if (StringUtils.isNotBlank(dql)) {
                        Transaction transaction = dgraphClient.newReadOnlyTransaction();
                        DgraphProto.Response response = transaction.queryWithVars(dql, data);
                        result = convertUtil.formatJson(scriptInfo.get(0), response.getJson().toStringUtf8(), false);
                    } else {
                        code = Result.PARSE_DQL_FAILED.getCode();
                        message = Result.PARSE_DQL_FAILED.getMessage();
                    }
                }
            } catch (Exception e) {
                code = Result.UNAUTHENTICATED.getCode();
                message = e.getMessage();
            }
        }
        Newvcms.InstanceFindByScriptResponse findByScriptResponse = Newvcms.InstanceFindByScriptResponse.newBuilder().setCode(code).setMessage(message).setData(result).build();
        responseObserver.onNext(findByScriptResponse);
        responseObserver.onCompleted();
    }

    @Override
    public void saveByScript(Newvcms.InstanceSaveByScriptRequest request, StreamObserver<Newvcms.InstanceSaveByScriptResponse> responseObserver) {
        boolean flag = true;
        int code = Result.OK.getCode();
        String message = Result.OK.getMessage();
        String result = "";
        Map<String, String> data = request.getArgsMap();
        String scriptName = request.getScriptName();
        if (data.isEmpty() || StringUtils.isBlank(scriptName)) {
            flag = false;
            code = Result.INVALID_ARGUMENT.getCode();
            message = Result.INVALID_ARGUMENT.getMessage();
        }
        if (flag) {
            try {
                List<Map<String, String>> scriptInfo = convertUtil.getConvertScript(scriptName);
                if (scriptInfo.isEmpty()) {
                    code = Result.SCRIPT_NOT_FOUND.getCode();
                    message = Result.SCRIPT_NOT_FOUND.getMessage();
                } else {
                    String dql = convertUtil.formatJson(scriptInfo.get(0), JSONObject.toJSONString(data), true);
                    if (StringUtils.isNotBlank(dql)) {
                        Transaction transaction = dgraphClient.newTransaction();
                        DgraphProto.Mutation mutation = DgraphProto.Mutation.newBuilder().setSetJson(ByteString.copyFromUtf8(dql)).build();
                        DgraphProto.Response response = transaction.mutate(mutation);
                        transaction.commit();
                        result = convertUtil.formatJson(scriptInfo.get(0), response.getJson().toStringUtf8(), false);
                    } else {
                        code = Result.PARSE_DQL_FAILED.getCode();
                        message = Result.PARSE_DQL_FAILED.getMessage();
                    }
                }
            } catch (Exception e) {
                code = Result.UNAUTHENTICATED.getCode();
                message = e.getMessage();
            }
        }
        Newvcms.InstanceSaveByScriptResponse saveByScriptResponse = Newvcms.InstanceSaveByScriptResponse.newBuilder().setCode(code).setMessage(message).setData(result).build();
        responseObserver.onNext(saveByScriptResponse);
        responseObserver.onCompleted();
    }
}
