package com.visionvera.vnos.vcms.service;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.alibaba.fastjson.parser.Feature;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.protobuf.ByteString;
import com.visionvera.vnos.newvcms.InstanceServiceGrpc;
import com.visionvera.vnos.newvcms.Newvcms.*;
import com.visionvera.vnos.vcms.utils.ConvertUtil;
import com.visionvera.vnos.vcms.utils.ParseFileUtil;
import com.visionvera.vnos.vcms.utils.VfileUtil;
import io.burt.jmespath.Expression;
import io.burt.jmespath.JmesPath;
import io.burt.jmespath.jackson.JacksonRuntime;
import io.dgraph.DgraphClient;
import io.dgraph.DgraphProto;
import io.dgraph.Transaction;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.*;

@SpringBootTest
public class InstanceServiceTest {
    @Resource
    private DgraphClient dgraphClient;

    @Resource
    private VfileUtil vfileUtil;
    @Resource
    private ParseFileUtil parseFileUtil;
    @Resource
    private InstanceServiceGrpc.InstanceServiceBlockingStub instanceServiceBlockingStub;
    @Resource
    private ConvertUtil convertUtil;

    @Test
    public void generateUUID() {
        System.out.println("\"instance.identifier\": \"" + UUID.randomUUID().toString().replace("-", "").substring(0, 16) + "\",");
        System.out.println("\"instance.identifier\": \"" + UUID.randomUUID().toString().replace("-", "").substring(0, 16) + "\",");
        System.out.println("\"instance.identifier\": \"" + UUID.randomUUID().toString().replace("-", "").substring(0, 16) + "\",");
        System.out.println("\"instance.identifier\": \"" + UUID.randomUUID().toString().replace("-", "").substring(0, 16) + "\",");
        System.out.println("\"instance.identifier\": \"" + UUID.randomUUID().toString().replace("-", "").substring(0, 16) + "\",");
        System.out.println("\"instance.identifier\": \"" + UUID.randomUUID().toString().replace("-", "").substring(0, 16) + "\",");
        System.out.println("\"instance.identifier\": \"" + UUID.randomUUID().toString().replace("-", "").substring(0, 16) + "\",");
        System.out.println("\"instance.identifier\": \"" + UUID.randomUUID().toString().replace("-", "").substring(0, 16) + "\",");
        System.out.println("\"instance.identifier\": \"" + UUID.randomUUID().toString().replace("-", "").substring(0, 16) + "\",");
        System.out.println("\"instance.identifier\": \"" + UUID.randomUUID().toString().replace("-", "").substring(0, 16) + "\",");
    }

    @Test
    void createUser() throws ClassNotFoundException {
        Map<String, Object> userMap = new HashMap<>();
        userMap.put("userlisttype.loginAccount", "testAccount");
        userMap.put("userlisttype.username", "testAccount");
        userMap.put("userlisttype.role", "testAccount");
        userMap.put("userlisttype.phone", "testAccount");
        userMap.put("userlisttype.loginPassword", "testAccount");
        userMap.put("userlisttype.aa", Collections.singletonMap("a", "b"));
        Map<String, String> map = new HashMap<>();
        map.put("set", JSONObject.toJSONString(Collections.singletonList(userMap)));
        map.put("delete", JSONObject.toJSONString(Collections.singletonList(userMap)));
        String data = JSONObject.toJSONString(map);
        String dql = jsonScript(data);
        System.out.println(dql);
    }

    public String jsonScript(String data) throws ClassNotFoundException {
        Map<String, Object> map = new HashMap<>();
        Map<String, String> mapData = JSONObject.parseObject(data, Map.class);
        map.put("set", JSONObject.parseObject(mapData.getOrDefault("set", JSONObject.toJSONString(Collections.emptyList())), List.class));
        map.put("delete", JSONObject.parseObject(mapData.getOrDefault("delete", JSONObject.toJSONString(Collections.emptyList())), List.class));
        return JSONObject.toJSONString(map);
    }

    @Test
    public void test() throws IOException {
        // Map<String, String> m = new HashMap<>();
        // m.put("uid", "0x2882");
        // m.put("$identifier", "ConvertScript");
        // m.put("$dql", "");
        // String query = "{instances(func: anyfoterms(instance.isa, \"@identifier\"))@filter(eq(@identifier.status, 1)){}}";
        String query = "";
        Transaction transaction = dgraphClient.newTransaction();
        DgraphProto.Mutation mutation = DgraphProto.Mutation.newBuilder().setSetJson(ByteString.copyFromUtf8(query)).build();
        DgraphProto.Response response = transaction.mutate(mutation);
        System.out.println(response);

        // System.out.println(convertUtil.getConvertScript("0x2882"));
        // Pair<Boolean, String> vfile = vfileUtil.upload("./tmp/e3fba12ed158a6e9b4e737353fb4ef7b.xlsx");
        // System.out.println(vfile);
        // List<Map<String, String>> mapList = new ArrayList<>();
        // Map<String, String> map1 = new HashMap<>();
        // map1.put("result", "成功");
        // map1.put("reason", "");
        // Map<String, String> map2 = new HashMap<>();
        // map2.put("result", "失败");
        // map2.put("reason", "----");
        // mapList.add(map1);
        // mapList.add(map2);
        // Pair<Boolean, String> parseFile = parseFileUtil.setErrors("./tmp/7a9573588ff1d1522aaf6f9f66a18c19.xlsx", 0, mapList);
        // System.out.println(parseFile);
    }

    @Test
    public void testJmesPath() throws JsonProcessingException {
        ObjectMapper oj = new ObjectMapper();
        String info = "{\"instances\": [{\"name\":\"dalong\",\"age\":20,\"version\":\"v1\",\"demo\": {\"demo\": \"aa\"}},{\"name\":\"dalongrong\",\"age\":21,\"version\":\"v2\"}]}";
        JmesPath<JsonNode> jmespath = new JacksonRuntime();
        // Expression<JsonNode> expression = jmespath.compile("[? age > `10`].{Name:name,Age:age,Version:version} | sort_by(@, &Age)");
        // Expression<JsonNode> expression = jmespath.compile("[? age > `10` && contains(version, 'v') == `true`].{Name:name,Age:age,Version:version,Demo:demo} | sort_by(@, &Age)");
        Expression<JsonNode> expression = jmespath.compile("@");
        JsonNode input = oj.readTree(info);
        JsonNode result = expression.search(input);
        System.out.println(result.toString());
    }

    @Test
    public void findByScript() {
        InstanceFindByScriptRequest findByScriptRequest = InstanceFindByScriptRequest.newBuilder().setScriptName("test").putArgs("testUnique1.unique", "true").build();
        InstanceFindByScriptResponse findResponse = instanceServiceBlockingStub.findByScript(findByScriptRequest);
        System.out.println("返回结果：" + findResponse);
    }

    @Test
    public void batchCreate() {
        BatchImportRequest batchImportRequest = BatchImportRequest.newBuilder().setFileUri("877ca5f1830acbad3324e93ce03307a8.xlsx").build();
        Iterator<BatchImportResponse> createResult = instanceServiceBlockingStub.batchImportInstanceStream(batchImportRequest);
        while (createResult.hasNext()) {
            System.out.println("返回结果：" + createResult.next());
        }
    }

    @Test
    public void findIdResult() {
        InstanceFindByIdRequest instanceFindByIdRequest = InstanceFindByIdRequest.newBuilder()
                .setUid("0x112a0")
                .addIdentifiers("DeviceTypeInfo")
                .build();
        InstanceFindByIdResponse findResponse = instanceServiceBlockingStub.findInstanceById(instanceFindByIdRequest);
        System.out.println("返回结果：" + findResponse);
    }

    @Test
    public void createRelation() {
        // 数据1
        Map<String, String> dataMap1 = new HashMap<>();
        dataMap1.put("type.identifier", "TestTime");
        List<RelationInfo> relationInfoList1 = new ArrayList<>();
        relationInfoList1.add(RelationInfo.newBuilder()
                .setRelationIdentifier("type.property")
                .setSourceIdentifier("type")
                .setTargetIdentifier("property")
                .addRelationUid("_:property")
                .build());
        InstanceInfo instanceCreate1 = InstanceInfo.newBuilder()
                .setTypeIdentifier("type")
                .putAllValues(dataMap1)
                .setUid("_:type")
                .addAllRelationInfo(relationInfoList1)
                .build();
        // 数据2
        Map<String, String> dataMap2 = new HashMap<>();
        dataMap2.put("property.type", "string");
        dataMap2.put("property.identifier", "excelHeadName");
        dataMap2.put("property.index", "@index(term)");
        dataMap2.put("property.name", "excel头信息");
        List<RelationInfo> relationInfoList2 = new ArrayList<>();
        relationInfoList2.add(RelationInfo.newBuilder()
                .setRelationIdentifier("property.PropertyRule")
                .addRelationUid("_:PropertyRule")
                .setSourceIdentifier("property")
                .setTargetIdentifier("PropertyRule")
                .build());
        InstanceInfo instanceCreate2 = InstanceInfo.newBuilder()
                .setTypeIdentifier("property")
                .putAllValues(dataMap2)
                .setUid("_:property")
                .addAllRelationInfo(relationInfoList2)
                .build();
        // 数据3
        Map<String, String> dataMap3 = new HashMap<>();
        dataMap3.put("PropertyRule.searchEnable", "true");
        dataMap3.put("PropertyRule.inputRequired", "true");
        InstanceInfo instanceCreate3 = InstanceInfo.newBuilder()
                .setTypeIdentifier("PropertyRule")
                .putAllValues(dataMap3)
                .setUid("_:PropertyRule")
                .build();
        InstanceCreateRequest.Builder builder = InstanceCreateRequest.newBuilder();
        List<InstanceInfo> instanceCreateList = new ArrayList<>();
        instanceCreateList.add(instanceCreate1);
        instanceCreateList.add(instanceCreate2);
        instanceCreateList.add(instanceCreate3);
        InstanceCreateRequest instanceCreateRequest = builder.addAllInstances(instanceCreateList).build();
        CreateResult createResult = instanceServiceBlockingStub.createInstance(instanceCreateRequest);
        System.out.println("返回结果：" + createResult);
    }

    @Test
    public void updateRelation() {
        // 数据1
        InstanceUpdateRequest.Builder builder = InstanceUpdateRequest.newBuilder();
        List<InstanceInfo> instanceUpdateList = new ArrayList<>();
        instanceUpdateList.add(InstanceInfo.newBuilder()
                .setTypeIdentifier("userlisttype")
                .putValues("instance.identifier", "4b96cb44058849bb")
                .putValues("instance.isa", "[\"userlisttype\"]")
                .putValues("uid", "0x64b584")
                .putValues("userlisttype.LockedState", "0")
                .putValues("userlisttype.loginAccount", "tanxc")
                .putValues("userlisttype.menuauth", "[\"0x428\"]")
                .putValues("userlisttype.phone", "15211111111")
                .putValues("userlisttype.region", "北京市,市辖区,东城区")
                .putValues("userlisttype.status", "1")
                .putValues("userlisttype.unit", "")
                .putValues("userlisttype.username", "tanxc")
                .putValues("userlisttype.createTime", "2022-12-08")
                .putValues("userlisttype.updateTime", "2022-12-08")
                .setUid("0x64b584")
                .addRelationInfo(RelationInfo.newBuilder()
                        .setRelationIdentifier("userlisttype.RoleType")
                        .setSourceIdentifier("userlisttype")
                        .setTargetIdentifier("RoleType")
                        .addRelationUid("0x428")
                        .build())
                .addRelationInfo(RelationInfo.newBuilder()
                        .setRelationIdentifier("userlisttype.ClientUser")
                        .setSourceIdentifier("userlisttype")
                        .setTargetIdentifier("ClientUser")
                        .addRelationUid("0x64b585")
                        .build())
                .build());
        instanceUpdateList.add(InstanceInfo.newBuilder()
                .setTypeIdentifier("ClientUser")
                .putValues("ClientUser.ClientSystem", "password")
                .setUid("0x64b585")
                .build());
        InstanceUpdateRequest instanceUpdateRequest = builder.addAllInstances(instanceUpdateList).build();
        UpdateResult updateResult = instanceServiceBlockingStub.updateInstance(instanceUpdateRequest);
        System.out.println("返回结果：" + updateResult);
    }

    @Test
    public void deleteRelation() {
        // 1
        List<String> uidList1 = new ArrayList<>();
        uidList1.add("0xc3ea");
        List<RelationDeleteInfo> relationList1 = new ArrayList<>();
        RelationDeleteInfo relationDeleteInfo1 = RelationDeleteInfo.newBuilder()
                .setRelationIdentifier("testUnique1.testUnique2")
                .setSourceIdentifier("testUnique1")
                .setTargetIdentifier("testUnique2")
                .addAllRelationUid(uidList1)
                .build();
        relationList1.add(relationDeleteInfo1);
        DeleteInfo deleteInfo1 = DeleteInfo.newBuilder()
                .setIdentifier("testUnique1")
                .setUid("0x9c5e")
                // .addAllRelationDeleteInfo(relationList1)
                .build();
        List<DeleteInfo> deleteInfoList = new ArrayList<>();
        deleteInfoList.add(deleteInfo1);
        InstanceDeleteRequest.Builder builder = InstanceDeleteRequest.newBuilder();
        InstanceDeleteRequest instanceDeleteRequest = builder
                .addAllDeleteInfo(deleteInfoList)
                .setOperation(OperationEnum.NORMAL)
                .build();
        DeleteResult deleteResult = instanceServiceBlockingStub.deleteInstance(instanceDeleteRequest);
        System.out.println("返回结果：" + deleteResult);
    }

    @Test
    public void findRelation() throws JsonProcessingException {
        // 1
        InstanceFindRequest.Builder builder = InstanceFindRequest.newBuilder();
        builder.addCondition(SearchCondition.newBuilder()
                .setTypeIdentifier("MenuType")
                .setExpression("%s and (%s or %s)")
                .addPropertyExpression(PropertyExpression.newBuilder()
                        .setProperty("MenuType.level")
                        .setOperator("eq")
                        .setValue("1")
                        .build())
                .addPropertyExpression(PropertyExpression.newBuilder()
                        .setProperty("MenuType.code")
                        .setOperator("eq")
                        .setValue("up-1-2")
                        .build())
                .addPropertyExpression(PropertyExpression.newBuilder()
                        .setProperty("MenuType.code")
                        .setOperator("eq")
                        .setValue("up-1")
                        .build())
                .addPropertyExpression(PropertyExpression.newBuilder()
                        .setProperty("count(Metrics.MetricsValue)")
                        .setOperator("gt")
                        .setValue("3")
                        .build())
                .addRelationFilters(RelationFilter.newBuilder().setRelationIdentifier("MenuType.children")
                        .setCondition(SearchCondition.newBuilder()
                                .setTypeIdentifier("MenuType")
                                .setExpression("%s and (%s or %s)")
                                .addPropertyExpression(PropertyExpression.newBuilder()
                                        .setProperty("MenuType.level")
                                        .setOperator("eq")
                                        .setValue("2")
                                        .build())
                                .addPropertyExpression(PropertyExpression.newBuilder()
                                        .setProperty("MenuType.code")
                                        .setOperator("eq")
                                        .setValue("up-1-2")
                                        .build())
                                .addPropertyExpression(PropertyExpression.newBuilder()
                                        .setProperty("MenuType.code")
                                        .setOperator("eq")
                                        .setValue("up-1")
                                        .build())
                                .addRelationFilters(RelationFilter.newBuilder()
                                        .setRelationIdentifier("MenuType.children")
                                        .setSourceIdentifier("MenuType")
                                        .setTargetIdentifier("MenuType")
                                        .setCondition(SearchCondition.newBuilder()
                                                .setTypeIdentifier("MenuType")
                                                .setExpression("%s and (%s or %s)")
                                                .addPropertyExpression(PropertyExpression.newBuilder()
                                                        .setProperty("MenuType.level")
                                                        .setOperator("eq")
                                                        .setValue("3")
                                                        .build())
                                                .addPropertyExpression(PropertyExpression.newBuilder()
                                                        .setProperty("MenuType.code")
                                                        .setOperator("eq")
                                                        .setValue("up-1-2")
                                                        .build())
                                                .addPropertyExpression(PropertyExpression.newBuilder()
                                                        .setProperty("MenuType.code")
                                                        .setOperator("eq")
                                                        .setValue("up-1")
                                                        .build())
                                                .build())
                                        .build())
                                .build())
                        .setSourceIdentifier("MenuType")
                        .setTargetIdentifier("MenuType")
                        .build())
                .build());
        InstanceFindResponse findResponse = instanceServiceBlockingStub.findInstance(builder.build());
        System.out.println("返回结果：" + findResponse);
    }

    @Test
    public void createData() {
        List<InstanceInfo> instanceCreateList = new ArrayList<>();
        // properties
        String propertyIsa = JSONObject.toJSONString(new String[]{"property"});
        List<Map<String, String>> properties = new ArrayList<>();
        Map<String, String> property1 = new HashMap<>();
        property1.put("instance.identifier", "唯一");
        property1.put("instance.isa", propertyIsa);
        property1.put("property.identifier", "unique");
        property1.put("property.name", "唯一");
        property1.put("property.type", "string");
        property1.put("property.index", "@index(term)");
        property1.put("property.status", "1");
        Map<String, String> property2 = new HashMap<>();
        property2.put("instance.identifier", "状态");
        property2.put("instance.isa", propertyIsa);
        property2.put("property.identifier", "status");
        property2.put("property.name", "状态");
        property2.put("property.type", "int");
        property2.put("property.index", "");
        property2.put("property.status", "1");
        properties.add(property1);
        properties.add(property2);
        // 创建数据
        Map<String, String> dataMap1 = new HashMap<>();
        dataMap1.put("instance.identifier", "testUnique1");
        dataMap1.put("instance.isa", JSONObject.toJSONString(new String[]{"type"}));
        dataMap1.put("type.identifier", "testUnique1");
        dataMap1.put("type.name", "testUnique1");
        dataMap1.put("type.property", JSONObject.toJSONString(properties));
        dataMap1.put("type.status", "1");
        // instanceCreateList.add(InstanceInfo.newBuilder()
        //         .setTypeIdentifier("type")
        //         .putAllValues(dataMap1)
        //         .build());
        // properties
        List<Map<String, String>> properties2 = new ArrayList<>();
        Map<String, String> property3 = new HashMap<>();
        property3.put("instance.identifier", "identifier");
        property3.put("instance.isa", propertyIsa);
        property3.put("property.identifier", "identifier");
        property3.put("property.name", "identifier");
        property3.put("property.type", "string");
        property3.put("property.index", "@index(term)");
        property3.put("property.status", "1");

        Map<String, String> property4 = new HashMap<>();
        property4.put("instance.identifier", "excelName");
        property4.put("instance.isa", propertyIsa);
        property4.put("property.identifier", "excelName");
        property4.put("property.name", "excelName");
        property4.put("property.type", "string");
        property4.put("property.index", "@index(term)");
        property4.put("property.status", "1");

        Map<String, String> property5 = new HashMap<>();
        property5.put("instance.identifier", "vcmsName");
        property5.put("instance.isa", propertyIsa);
        property5.put("property.identifier", "vcmsName");
        property5.put("property.name", "vcmsName");
        property5.put("property.type", "string");
        property5.put("property.index", "@index(term)");
        property5.put("property.status", "1");

        Map<String, String> property6 = new HashMap<>();
        property6.put("instance.identifier", "relationType");
        property6.put("instance.isa", propertyIsa);
        property6.put("property.identifier", "relationType");
        property6.put("property.name", "relationType");
        property6.put("property.type", "int");
        property6.put("property.index", "");
        property6.put("property.status", "1");
        properties2.add(property3);
        properties2.add(property4);
        properties2.add(property5);
        properties2.add(property6);
        // 创建数据
        Map<String, String> dataMap2 = new HashMap<>();
        dataMap2.put("instance.identifier", "Excel转化模型");
        dataMap2.put("instance.isa", JSONObject.toJSONString(new String[]{"type"}));
        dataMap2.put("type.identifier", "ExcelConvertType");
        dataMap2.put("type.property", JSONObject.toJSONString(properties2));
        dataMap2.put("type.status", "1");
        instanceCreateList.add(InstanceInfo.newBuilder()
                .setTypeIdentifier("type")
                .putAllValues(dataMap2)
                .build());
        InstanceCreateRequest.Builder builder = InstanceCreateRequest.newBuilder();
        builder.addAllInstances(instanceCreateList);
        CreateResult createResult = instanceServiceBlockingStub.createInstance(builder.build());
        System.out.println("返回结果：" + createResult);
    }

    @Test
    public void createRelationData() {
        // 创建数据
        Map<String, String> dataMap = new HashMap<>();
        dataMap.put("instance.identifier", "testUnique1.testUnique2");
        dataMap.put("instance.isa", JSONObject.toJSONString(new String[]{"relation"}));
        dataMap.put("relation.identifier", "testUnique1.testUnique2");
        dataMap.put("relation.sourceType", "testUnique1");
        dataMap.put("relation.targetType", "testUnique2");
        dataMap.put("relation.level", "aggregation");
        dataMap.put("relation.status", "1");
        InstanceInfo instanceCreate = InstanceInfo.newBuilder()
                .setTypeIdentifier("relation")
                .putAllValues(dataMap)
                .build();
        InstanceCreateRequest.Builder builder = InstanceCreateRequest.newBuilder();
        List<InstanceInfo> instanceCreateList = new ArrayList<>();
        builder.addInstances(instanceCreate);
        InstanceCreateRequest instanceCreateRequest = builder.addAllInstances(instanceCreateList).build();
        CreateResult createResult = instanceServiceBlockingStub.createInstance(instanceCreateRequest);
        System.out.println("返回结果：" + createResult);
    }

    @Test
    public void createRelationModel() {
        // options
        Map<String, Object> options = new HashMap<>();
        options.put("from_type", "constant");
        List<Map<String, String>> from = new ArrayList<>();
        Map<String, String> content1 = new HashMap<>();
        content1.put("text", "组合(整体部分)");
        content1.put("value", "composition");
        from.add(content1);
        Map<String, String> content2 = new HashMap<>();
        content2.put("text", "聚合(整体个体)");
        content2.put("value", "aggregation");
        from.add(content2);
        Map<String, String> content3 = new HashMap<>();
        content3.put("text", "继承");
        content3.put("value", "isa");
        from.add(content3);
        Map<String, String> content4 = new HashMap<>();
        content4.put("text", "依赖");
        content4.put("value", "dependence");
        from.add(content4);
        options.put("from", from);
        // properties
        String propertyIsa = JSONObject.toJSONString(new String[]{"property"});
        List<Map<String, String>> properties = new ArrayList<>();
        Map<String, String> property1 = new HashMap<>();
        property1.put("instance.identifier", "关系标识");
        property1.put("instance.isa", propertyIsa);
        property1.put("property.identifier", "identifier");
        property1.put("property.name", "关系标识");
        property1.put("property.type", "string");
        property1.put("property.index", "@index(term)");
        property1.put("property.status", "1");
        properties.add(property1);
        Map<String, String> property2 = new HashMap<>();
        property2.put("instance.identifier", "源类型");
        property2.put("instance.isa", propertyIsa);
        property2.put("property.identifier", "sourceType");
        property1.put("property.name", "关系标识");
        property2.put("property.type", "string");
        property2.put("property.index", "@index(term)");
        property2.put("property.status", "1");
        properties.add(property2);
        Map<String, String> property3 = new HashMap<>();
        property3.put("instance.identifier", "目标类型");
        property3.put("instance.isa", propertyIsa);
        property3.put("property.identifier", "targetType");
        property1.put("property.name", "目标类型");
        property3.put("property.type", "string");
        property3.put("property.index", "@index(term)");
        property3.put("property.status", "1");
        properties.add(property3);
        Map<String, String> property4 = new HashMap<>();
        property4.put("instance.identifier", "关系类型");
        property4.put("instance.isa", propertyIsa);
        property4.put("property.identifier", "level");
        property1.put("property.name", "关系类型");
        property4.put("property.type", "string");
        property4.put("property.index", "@index(term)");
        property4.put("property.options", JSONObject.toJSONString(options));
        property4.put("property.status", "1");
        properties.add(property4);
        Map<String, String> property5 = new HashMap<>();
        property5.put("instance.identifier", "状态");
        property5.put("instance.isa", propertyIsa);
        property5.put("property.identifier", "status");
        property1.put("property.name", "状态");
        property5.put("property.type", "string");
        property5.put("property.status", "1");
        properties.add(property5);
        // 创建数据
        Map<String, String> dataMap = new HashMap<>();
        dataMap.put("instance.identifier", "关系模型");
        dataMap.put("instance.isa", JSONObject.toJSONString(new String[]{"type"}));
        dataMap.put("type.identifier", "relation");
        dataMap.put("type.property", JSONObject.toJSONString(properties));
        dataMap.put("type.status", "1");
        List<InstanceInfo> mapList = new ArrayList<>();
        mapList.add(InstanceInfo.newBuilder()
                .setTypeIdentifier("type")
                .putAllValues(dataMap)
                .build());
        InstanceCreateRequest instanceCreateRequest = InstanceCreateRequest.newBuilder().addAllInstances(mapList).build();
        CreateResult createResult = instanceServiceBlockingStub.createInstance(instanceCreateRequest);
        System.out.println("返回结果：" + createResult);
    }

    @Test
    public void createRelationModel2() {
        // properties
        String propertyIsa = JSONObject.toJSONString(new String[]{"property"});
        List<Map<String, String>> properties = new ArrayList<>();
        Map<String, String> property1 = new HashMap<>();
        property1.put("instance.identifier", "关系标识");
        property1.put("instance.isa", propertyIsa);
        property1.put("property.identifier", "identifier");
        property1.put("property.name", "关系标识");
        property1.put("property.type", "string");
        property1.put("property.index", "@index(term)");
        properties.add(property1);
        Map<String, String> property2 = new HashMap<>();
        property2.put("instance.identifier", "数量");
        property2.put("instance.isa", propertyIsa);
        property2.put("property.identifier", "count");
        property1.put("property.name", "数量");
        property2.put("property.type", "int");
        property2.put("property.index", "@index(int)");
        properties.add(property2);
        Map<String, String> property3 = new HashMap<>();
        property3.put("instance.identifier", "uidList");
        property3.put("instance.isa", propertyIsa);
        property3.put("property.identifier", "uidList");
        property1.put("property.name", "目标类型");
        property3.put("property.type", "[uid]");
        property3.put("property.index", "@count @reverse");
        properties.add(property3);
        // 创建数据
        Map<String, String> dataMap = new HashMap<>();
        dataMap.put("instance.isa", JSONObject.toJSONString(new String[]{"type"}));
        dataMap.put("type.identifier", "testAlter");
        dataMap.put("type.property", JSONObject.toJSONString(properties));
        List<InstanceInfo> mapList = new ArrayList<>();
        mapList.add(InstanceInfo.newBuilder()
                .setTypeIdentifier("type")
                .putAllValues(dataMap)
                .build());
        InstanceCreateRequest instanceCreateRequest = InstanceCreateRequest.newBuilder().addAllInstances(mapList).build();
        CreateResult createResult = instanceServiceBlockingStub.createInstance(instanceCreateRequest);
        System.out.println("返回结果：" + createResult);
    }

    public SearchCondition getCondition(String identifier, String property, String value) {
        List<PropertyExpression> propertyExpressionList = new ArrayList<>();
        propertyExpressionList.add(PropertyExpression.newBuilder()
                .setProperty(property)
                .setOperator("eq")
                .setValue(value)
                .build());
        return SearchCondition.newBuilder()
                .setTypeIdentifier(identifier)
                .addAllPropertyExpression(propertyExpressionList)
                .build();
    }

    @Test
    public void formatPropertyRule() throws IOException {
        String query = "{instances(func:anyofterms(instance.isa,property))@filter(eq(property.status, 1)){uid property.action property.default property.options property.categorys property.changeRule property.checkBoxType property.display property.editCmpType property.errorMessage property.inputRequired property.inputType property.inputd property.orderField property.placehoder property.readOnly property.regularexpr property.relation property.searchEnable property.showInTable property.showIntable property.viewCmpType}}";
        Transaction transaction = dgraphClient.newTransaction();
        DgraphProto.Response response = transaction.query(query);
        String js = response.getJson().toStringUtf8();
        Map<String, List<Map<String, Object>>> res = JSONObject.parseObject(js, new TypeReference<>() {
        });
        List<Map<String, Object>> mapList = res.get("instances");
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> map : mapList) {
            Map<String, Object> property = new HashMap<>();
            property.put("uid", map.getOrDefault("uid", ""));
            Map<String, Object> propertyRule = new HashMap<>();
            Object property_action = map.getOrDefault("property.action", "");
            propertyRule.put("PropertyRule.action", property_action);
            Object property_default = map.getOrDefault("property.default", "");
            propertyRule.put("PropertyRule.default", property_default);
            Object property_options = map.getOrDefault("property.options", "");
            propertyRule.put("PropertyRule.options", property_options);
            Object property_categorys = map.getOrDefault("property.categorys", "");
            propertyRule.put("PropertyRule.categorys", property_categorys);
            Object property_changeRule = map.getOrDefault("property.changeRule", "");
            propertyRule.put("PropertyRule.changeRule", property_changeRule);
            Object property_checkBoxType = map.getOrDefault("property.checkBoxType", false);
            propertyRule.put("PropertyRule.checkBoxType", property_checkBoxType);
            Object property_display = map.getOrDefault("property.display", false);
            propertyRule.put("PropertyRule.display", property_display);
            Object property_editCmpType = map.getOrDefault("property.editCmpType", "");
            propertyRule.put("PropertyRule.editCmpType", property_editCmpType);
            Object property_errorMessage = map.getOrDefault("property.errorMessage", "");
            propertyRule.put("PropertyRule.errorMessage", property_errorMessage);
            Object property_inputRequired = map.getOrDefault("property.inputRequired", false);
            propertyRule.put("PropertyRule.inputRequired", property_inputRequired);
            Object property_inputType = map.getOrDefault("property.inputType", "");
            propertyRule.put("PropertyRule.inputType", property_inputType);
            Object property_inputd = map.getOrDefault("property.inputd", "");
            propertyRule.put("PropertyRule.inputd", property_inputd);
            Object property_orderField = map.getOrDefault("property.orderField", "");
            propertyRule.put("PropertyRule.orderField", property_orderField);
            Object property_placehoder = map.getOrDefault("property.placehoder", "");
            propertyRule.put("PropertyRule.placehoder", property_placehoder);
            Object property_readOnly = map.getOrDefault("property.readOnly", false);
            propertyRule.put("PropertyRule.readOnly", property_readOnly);
            Object property_regularexpr = map.getOrDefault("property.regularexpr", "");
            propertyRule.put("PropertyRule.regularexpr", property_regularexpr);
            Object property_relation = map.getOrDefault("property.relation", "");
            propertyRule.put("PropertyRule.relation", property_relation);
            Object property_searchEnable = map.getOrDefault("property.searchEnable", false);
            propertyRule.put("PropertyRule.searchEnable", property_searchEnable);
            Object property_showInTable = map.getOrDefault("property.showInTable", false);
            propertyRule.put("PropertyRule.showInTable", property_showInTable);
            Object property_showIntable = map.getOrDefault("property.showIntable", false);
            propertyRule.put("PropertyRule.showIntable", property_showIntable);
            Object property_viewCmpType = map.getOrDefault("property.viewCmpType", "");
            propertyRule.put("PropertyRule.viewCmpType", property_viewCmpType);
            if (propertyRule.size() > 0) {
                propertyRule.put("PropertyRule.status", 1);
                propertyRule.put("instance.isa", Collections.singletonList("PropertyRule"));
                property.put("property.PropertyRule", Collections.singletonList(propertyRule));
                result.add(property);
            }
        }
        try {
            DgraphProto.Mutation mutation = DgraphProto.Mutation.newBuilder().setSetJson(ByteString.copyFromUtf8(JSONObject.toJSONString(result))).build();
            DgraphProto.Response responseMuate = transaction.mutate(mutation);
            responseMuate.getJson().toStringUtf8();
            transaction.commit();
        } catch (Exception e) {
            System.out.println(e.toString());
            transaction.discard();
        }
    }
}
