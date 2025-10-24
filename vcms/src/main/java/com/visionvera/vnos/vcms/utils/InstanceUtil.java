package com.visionvera.vnos.vcms.utils;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.JSONPath;
import com.alibaba.fastjson.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.protobuf.ByteString;
import com.visionvera.vnos.newvcms.Newvcms;
import com.visionvera.vnos.vcms.common.Constant;
import com.visionvera.vnos.vcms.common.Convert;
import com.visionvera.vnos.vcms.common.Result;
import com.visionvera.vnos.vcms.entities.PropertyStruct;
import io.burt.jmespath.Expression;
import io.burt.jmespath.JmesPath;
import io.burt.jmespath.jackson.JacksonRuntime;
import io.dgraph.DgraphClient;
import io.dgraph.DgraphProto;
import io.dgraph.Transaction;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Triple;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
public class InstanceUtil {

    @Resource
    private DgraphClient dgraphClient;

    @Resource
    private Convert convert;

    /**
     * 查询支持关键字
     *
     * @return String[]
     */
    public static String[] operatorList() {
        return new String[]{"", "eq", "not eq", "ge", "gt", "le", "lt", "has", "uid", "match", "regexp", "allofterms", "anyofterms", "alloftext"};
    }

    /**
     * @param typeIdentifier -
     * @return
     * @desc 查询字段过滤
     * @author tanxianchen
     * @date 2022/11/16
     */
    public static String[] exceptList(String typeIdentifier) {
        return new String[]{"uid", "instance.identifier", typeIdentifier + ".createTime", typeIdentifier + ".updateTime"};
    }

    /**
     * 获取关系模型
     * @param identifier       current model
     * @param sourceIdentifier source model
     * @param targetIdentifier target model
     * @return Triple<Boolean, String, Integer>
     */
    public Triple<Boolean, String, Integer> checkRelation(String identifier, String sourceIdentifier, String targetIdentifier) {
        if (StringUtils.isBlank(identifier) || StringUtils.isBlank(sourceIdentifier) || StringUtils.isBlank(targetIdentifier)) {
            return Triple.of(false, Result.IDENDITIFIER_NOT_FOUND.getMessage(), Result.IDENDITIFIER_NOT_FOUND.getCode());
        }
        String query = "{ instances(func: eq(relation.identifier, \"%s\")) @filter(eq(relation.status,1) and eq(relation.sourceType, \"%s\") and eq(relation.targetType, \"%s\")) { %s } }";
        query = String.format(query, identifier, sourceIdentifier, targetIdentifier, "uid relation.sourceType relation.targetType");

        DgraphProto.Response response;
        try {
            try (Transaction transaction = dgraphClient.newReadOnlyTransaction()) {
                response = transaction.query(query);
            }
        } catch (Exception e) {
            return Triple.of(false, Result.RELATION_NOT_FOUND.getMessage(), Result.RELATION_NOT_FOUND.getCode());
        }
        Map<String, List<Map<String, String>>> relationFilterResponse = JSONObject.parseObject(response.getJson().toStringUtf8(), new TypeReference<>() {
        });
        if (relationFilterResponse.get("instances").isEmpty()) {
            return Triple.of(false, Result.RELATION_NOT_FOUND.getMessage(), Result.RELATION_NOT_FOUND.getCode());
        }
        return Triple.of(true, JSONObject.toJSONString(relationFilterResponse.get("instances").get(0)), null);
    }

    /**
     * 验证建立关系的uid是否和模型是关联的关系
     *
     * @param uidList    List<String>
     * @param identifier String
     * @return boolean
     */
    public boolean checkType(List<String> uidList, String identifier) {
        if (uidList.isEmpty()) {
            return false;
        }
        String query = "{ instances(func: anyofterms(instance.isa, \"%s\"))@filter(uid(%s)){ count(uid) } }";
        StringBuilder uidStringList = new StringBuilder();
        for (String uid : uidList) {
            if (uid.matches("_:(.*)")) {
                continue;
            }
            uidStringList.append(uid).append(",");
        }
        if (uidStringList.length() == 0) {
            return true;
        }
        String uidString = uidStringList.substring(0, uidStringList.length() - 1);
        String querySource = String.format(query, identifier, uidString, identifier);
        DgraphProto.Response responseSource;
        try {
            try (Transaction transaction = dgraphClient.newReadOnlyTransaction()) {
                responseSource = transaction.query(querySource);
            }
        } catch (Exception e) {
            return false;
        }
        Map<String, List<Map<String, String>>> formatResponse = JSONObject.parseObject(responseSource.getJson().toStringUtf8(), new TypeReference<>() {
        });
        String countSource = formatResponse.get("instances").get(0).get("count");
        return Integer.parseInt(countSource) > 0 && Integer.parseInt(countSource) == uidList.size();
    }

    /**
     * 获取关系模型查询query
     *
     * @param identifier     current model
     * @param relationFilter relation info
     * @return Triple<Boolean, String, Integer>
     */
    public Triple<Boolean, String, Integer> getRelationCondition(String identifier, Newvcms.RelationFilter relationFilter, Boolean selectCount) {
        if (StringUtils.isBlank(relationFilter.getRelationIdentifier())) {
            return Triple.of(true, "", null);
        }
        // 关系条件确认
        Triple<Boolean, String, Integer> hasRelation = checkRelation(relationFilter.getRelationIdentifier(), relationFilter.getSourceIdentifier(), relationFilter.getTargetIdentifier());
        if (!hasRelation.getLeft()) {
            return Triple.of(hasRelation.getLeft(), hasRelation.getMiddle(), hasRelation.getRight());
        }
        Triple<Boolean, String, Integer> expressionCondition = getExpressionCondition(relationFilter.getPropertyExpressionList(), relationFilter.getExpression(), identifier);
        if (!expressionCondition.getLeft()) {
            return Triple.of(expressionCondition.getLeft(), expressionCondition.getMiddle(), expressionCondition.getRight());
        }
        Map<String, String> relationMap = JSONObject.parseObject(hasRelation.getMiddle(), new TypeReference<>() {
        });
        String sourceType = relationMap.get("relation.sourceType");
        String targetType = relationMap.get("relation.targetType");
        StringBuilder relationCondition = new StringBuilder();
        // 获取关系数据
        Integer typeIdentifier = sourceType.equals(identifier) ? Constant.TARGET_TYPE.getCode() : Constant.SOURCE_TYPE.getCode();
        if (targetType.equals(identifier) || sourceType.equals(identifier)) {
            Triple<Boolean, String, Integer> condition = getFilterCondition(relationFilter.getCondition(), selectCount);
            if (!condition.getLeft()) {
                return Triple.of(false, condition.getMiddle(), condition.getRight());
            }
            relationCondition.append(condition.getMiddle());
        }
        return Triple.of(true, relationCondition.toString(), typeIdentifier);
    }

    /**
     * 获取查询query
     *
     * @param searchCondition search condition
     * @param selectStart     mean first called
     * @param selectCount     use for count
     * @return Triple<Boolean, String, Integer>
     */
    public Triple<Boolean, String, Integer> getSearchCondition(Newvcms.SearchCondition searchCondition, Boolean selectStart, Boolean selectCount) {
        if (StringUtils.isBlank(searchCondition.getTypeIdentifier())) {
            return Triple.of(true, Result.CONDITION_NOT_FOUND.getMessage(), Result.CONDITION_NOT_FOUND.getCode());
        }
        String identifier = searchCondition.getTypeIdentifier();
        // 解析自身条件
        Triple<Boolean, String, Integer> expressionCondition = getExpressionCondition(searchCondition.getPropertyExpressionList(), searchCondition.getExpression(), identifier);
        if (!expressionCondition.getLeft()) {
            return Triple.of(expressionCondition.getLeft(), expressionCondition.getMiddle(), expressionCondition.getRight());
        }
        // filter 条件
        StringBuilder relationCondition = new StringBuilder();
        StringBuilder relationConditionCount = new StringBuilder();
        List<String> relationList = new ArrayList<>();
        for (Newvcms.RelationFilter relationFilter : searchCondition.getRelationFiltersList()) {
            relationList.add(relationFilter.getRelationIdentifier());
            Triple<Boolean, String, Integer> queryFilter = getRelationCondition(identifier, relationFilter, selectCount);
            if (!queryFilter.getLeft()) {
                return Triple.of(queryFilter.getLeft(), queryFilter.getMiddle(), queryFilter.getRight());
            }
            String reverse = "";
            if (Objects.equals(queryFilter.getRight(), Constant.SOURCE_TYPE.getCode())) {
                reverse = "~";
            }
            // relationConditionCount.append(" and gt(count(").append(reverse).append(relationFilter.getRelationIdentifier()).append("), 0) ");
            relationCondition.append(reverse).append(relationFilter.getRelationIdentifier()).append(" ").append(queryFilter.getMiddle()).append(" ");
        }
        // 查询字段
        String properties;
        // 分页
        String pageOpt = "";
        if (!selectCount) {
            properties = getProperties(searchCondition.getPropertiesList(), identifier, relationList);
            pageOpt = getPageOpt(searchCondition.getSortersList(), searchCondition.getPageCondition(), searchCondition.getPageSize(), searchCondition.getPage(), selectStart);
        } else {
            properties = " count(uid) ";
        }
        // 替换数据
        String query;
        if (selectStart) {
            query = "{ instances(func: anyofterms(instance.isa, \"%s\") %s ) %s { %s } }";
            // count时返回count
            if (selectCount) {
                query = "{ " + identifier + "(func: anyofterms(instance.isa, \"%s\") %s ) %s { %s } }";
            }
        } else {
            query = "%s %s { %s }";
        }
        String filter = "@filter( eq(" + identifier + ".status, \"1\") and anyofterms(instance.isa, \"" + identifier + "\")) ";
        if (!StringUtils.isBlank(relationConditionCount + expressionCondition.getMiddle())) {
            filter = "@filter( eq(" + identifier + ".status, \"1\") and anyofterms(instance.isa, \"" + identifier + "\") %s ) ";
            filter = String.format(filter, relationConditionCount + expressionCondition.getMiddle());
        }

        String groupBy = "";
        if (searchCondition.getIsGroupby()) {
            groupBy = " @groupby( " + searchCondition.getGroupbyProperty() + " ) ";
        }

        if (selectStart) {
            query = String.format(query, identifier, pageOpt, filter + groupBy, properties + relationCondition);
        } else {
            query = String.format(query, pageOpt, filter + groupBy, properties + relationCondition);
        }
        return Triple.of(true, query, null);
    }

    /**
     * 自身查询条件解析
     *
     * @param expressionList property expression info
     * @return Triple<Boolean, String, Integer>
     */
    public Triple<Boolean, String, Integer> getExpressionCondition(List<Newvcms.PropertyExpression> expressionList, String expression, String typeIdentifier) {
        List<String> conditionList = new ArrayList<>();
        StringBuilder expressionResult = new StringBuilder();
        PropertyStruct[] propertyStructs = convert.getPropertyStruct(typeIdentifier);
        List<String> propertyList = new ArrayList<>();
        for (PropertyStruct propertyStruct : propertyStructs) {
            propertyList.add(typeIdentifier + "." + propertyStruct.getProperty_identifier());
        }
        if (!expressionList.isEmpty()) {
            for (Newvcms.PropertyExpression property : expressionList) {
                if (!Arrays.asList(exceptList(typeIdentifier)).contains(property.getProperty()) && !propertyList.contains(property.getProperty())) {
                    continue;
                }
                String operator = property.getOperator();
                if (StringUtils.isBlank(operator)) {
                    operator = "";
                }
                if (!Arrays.asList(operatorList()).contains(property.getOperator())) {
                    return Triple.of(false, Result.OPERATOR_NOT_DEFINE.getMessage(), Result.OPERATOR_NOT_DEFINE.getCode());
                }
                // 需要特殊处理的操作符留待扩充
                switch (property.getOperator()) {
                    case "":
                        if (StringUtils.isBlank(expression)) {
                            if ("uid".equals(property.getProperty())) {
                                expressionResult.append(" and uid(").append(property.getValue()).append(") ");
                            }
                        } else {
                            if ("uid".equals(property.getProperty())) {
                                conditionList.add(" uid(" + property.getValue() + ") ");
                            }
                        }
                        break;
                    case "uid":
                        if (StringUtils.isBlank(expression)) {
                            expressionResult.append(" and uid(").append(property.getValue()).append(") ");
                        } else {
                            conditionList.add(" uid(" + property.getValue() + ") ");
                        }
                        break;
                    case "has":
                        if (StringUtils.isBlank(expression)) {
                            expressionResult.append(" and has(").append(property.getValue()).append(") ");
                        } else {
                            conditionList.add(" has(" + property.getValue() + ") ");
                        }
                        break;
                    case "match":
                        if (StringUtils.isBlank(expression)) {
                            expressionResult.append(" and ").append(operator).append("(").append(property.getProperty()).append(", \"").append(property.getValue()).append("\", 3) ");
                        } else {
                            conditionList.add(" " + operator + "(" + property.getProperty() + ", \"" + property.getValue() + "\", 3) ");
                        }
                        break;
                    case "regexp":
                        if (StringUtils.isBlank(expression)) {
                            expressionResult.append(" and ").append(operator).append("(").append(property.getProperty()).append(", /").append(property.getValue()).append("/i) ");
                        } else {
                            conditionList.add(" " + operator + "(" + property.getProperty() + ", /" + property.getValue() + "/i) ");
                        }
                        break;
                    case "not eq":
                        if (StringUtils.isBlank(expression)) {
                            expressionResult.append(" and not eq").append("(").append(property.getProperty()).append(", \"").append(property.getValue()).append("\") ");
                        } else {
                            conditionList.add(" not eq(" + property.getProperty() + ", \"" + property.getValue() + "\") ");
                        }
                        break;
                    default:
                        if (StringUtils.isBlank(expression)) {
                            if ("uid".equals(property.getProperty())) {
                                expressionResult.append(" and uid(").append(property.getValue()).append(") ");
                            } else {
                                expressionResult.append(" and ").append(operator).append("(").append(property.getProperty()).append(", \"").append(property.getValue()).append("\") ");
                            }
                        } else {
                            if ("uid".equals(property.getProperty())) {
                                conditionList.add(" uid(" + property.getValue() + ") ");
                            } else {
                                conditionList.add(" " + operator + "(" + property.getProperty() + ", \"" + property.getValue() + "\") ");
                            }
                        }
                        break;
                }
            }
            if (!StringUtils.isBlank(expression)) {
                expressionResult = new StringBuilder(String.format(" and (" + expression + ") ", conditionList.toArray()));
            }
        }
        return Triple.of(true, expressionResult.toString(), null);
    }

    /**
     * 返回查询排序
     * @param sorterList sorter info
     * @param first      first
     * @param offset     offset
     * @return String
     */
    public String getPageOpt(List<Newvcms.Sorter> sorterList, Newvcms.SearchCondition.PageCondition pageCondition, int first, int offset, Boolean selectStart) {
        StringBuilder sort = new StringBuilder();
        if (!sorterList.isEmpty()) {
            if (selectStart) {
                sort.append(", ");
            } else {
                sort.append("(");
            }
            for (Newvcms.Sorter sorter : sorterList) {
                if (sorter.getOrderValue() == Newvcms.Sorter.OrderEnum.ORDERASC_VALUE) {
                    sort.append("orderasc: ").append(sorter.getPropertyIdentifier()).append(", ");
                } else {
                    sort.append("orderdesc: ").append(sorter.getPropertyIdentifier()).append(", ");
                }
            }
            if (first <= 0) {
                sort.deleteCharAt(sort.lastIndexOf(", "));
            }
        }
        if (first > 0) {
            if (offset <= 0) {
                offset = 1;
            }
            if (selectStart && sort.toString().equals("")) {
                sort.append(", ");
            }
            if (!selectStart && sort.toString().equals("")) {
                sort.append("(");
            }
            if (pageCondition.getNumber() == Newvcms.SearchCondition.PageCondition.UID_CONDITION_VALUE) {
                sort.append("first: ").append(first).append(", after: ").append((offset));
            } else {
                sort.append("first: ").append(first).append(", offset: ").append((first * (offset - 1)));
            }
        }
        if (!selectStart && !sort.toString().equals("")) {
            sort.append(") ");
        }
        return sort.toString();
    }

    /**
     * 返回查询字段
     *
     * @param propertiesList properties return
     * @return String
     */
    public String getProperties(List<String> propertiesList, String identifier, List<String> relationList) {
        StringBuilder properties = new StringBuilder();
        if (propertiesList.isEmpty()) {
            PropertyStruct[] propertyStructs = convert.getPropertyStruct(identifier);
            properties = new StringBuilder(appendProperty(identifier, propertyStructs, propertiesList, relationList, 1));
            if (!properties.toString().contains(identifier + ".status")) {
                properties.append(" ").append(identifier).append(".status").append(" ");
            }
            if (!properties.toString().contains(identifier + ".createTime")) {
                properties.append(" ").append(identifier).append(".createTime").append(" ");
            }
            if (!properties.toString().contains(identifier + ".updateTime")) {
                properties.append(" ").append(identifier).append(".updateTime").append(" ");
            }
        } else {
            for (String p : propertiesList) {
                if (relationList.contains(p)) {
                    continue;
                }
                properties.append(" ").append(p).append(" ");
            }
            if (!properties.toString().contains(identifier + ".status")) {
                properties.append(" ").append(identifier).append(".status").append(" ");
            }
            if (!properties.toString().contains(identifier + ".createTime")) {
                properties.append(" ").append(identifier).append(".createTime").append(" ");
            }
            if (!properties.toString().contains(identifier + ".updateTime")) {
                properties.append(" ").append(identifier).append(".updateTime").append(" ");
            }
        }
        String res = " uid instance.identifier instance.isa " + properties;
        if (!relationList.contains("type.property") && !relationList.contains("property.PropertyRule")) {
            res += " type.identifier type.extend type.category type.name type.options type.property@filter(eq(property.status, 1)) {uid instance.identifier instance.isa property.type property.options property.description property.index property.default property.identifier property.name property.placeholder property.status property.PropertyRule @filter(eq(PropertyRule.status, 1)){ " + convert.getPropertyRule() + " } } ";
        }
        return res;
    }

    public String appendProperty(String identifier, PropertyStruct[] properties, List<String> propertyList, List<String> relationList, int depth) {
        if (StringUtils.isBlank(identifier) || Objects.isNull(properties) || properties.length < 1) {
            return "";
        }
        StringBuilder propertyString = new StringBuilder();
        for (PropertyStruct p : properties) {
            String key = identifier + "." + p.getProperty_identifier();
            if (!"type.extend".equals(key) && !"type.name".equals(key) && !"type.category".equals(key) && !"type.options".equals(key) && !"type.property".equals(key) && !"type.identifier".equals(key)) {
                log.info("======key=={}==={}",key,p.toString());
                log.info("========{}",p.getProperty_type());
                log.info("========{}",p.getInstance_identifier());
                if (Convert.isBasicType(p.getProperty_type()) || (Convert.isCollection(p.getProperty_type()) && Convert.isBasicType(Convert.getChildType(p.getProperty_type())))) {
                    if (propertyList.size() > 0 && !propertyList.contains(key)) {
                        continue;
                    }
                    propertyString.append(" ").append(key).append(" ");
                } else {
                    if (relationList.contains(key) || (propertyList.size() > 0 && !propertyList.contains(key))) {
                        continue;
                    }
                    StringBuilder stringBuilder = new StringBuilder();
                    stringBuilder.append(" ").append(key);
                    // 复合类型处理
                    stringBuilder.append("@filter(eq(");
                    if (Convert.isCollection(p.getProperty_type())) {
                        stringBuilder.append(Convert.getChildType(p.getProperty_type()));
                    } else {
                        stringBuilder.append(p.getProperty_type());
                    }
                    stringBuilder.append(".status,1)) { uid instance.identifier instance.isa ");
                    String childIdentifier = Convert.getChildType(p.getProperty_type());
                    PropertyStruct[] propertyStruct = convert.getPropertyStruct(childIdentifier);
                    if (Objects.nonNull(propertyStruct) && depth < 5) {
                        stringBuilder.append(appendProperty(childIdentifier, propertyStruct, Collections.emptyList(), relationList, depth + 1));
                    }
                    stringBuilder.append(" } ");
                    propertyString.append(stringBuilder);
                }
            }
        }
        return propertyString.toString();
    }

    /**
     * @param searchCondition condition
     * @param selectCount     use for count
     * @return Triple<Boolean, String, Integer>
     */
    public Triple<Boolean, String, Integer> getFilterCondition(Newvcms.SearchCondition searchCondition, Boolean selectCount) {
        Triple<Boolean, String, Integer> condition = getSearchCondition(searchCondition, false, selectCount);
        if (!condition.getLeft()) {
            return Triple.of(false, condition.getMiddle(), condition.getRight());
        }
        return Triple.of(true, condition.getMiddle(), null);
    }

    /**
     * @param name -
     * @return Map<String, String>
     * @desc
     * @author tanxianchen
     * @date 2022/7/28
     */
    public Map<String, String> convertExcelColumn(String name, String identifier, boolean fromExcel) {
        String querySql = "{instances(func: anyofterms(instance.isa, \"ExcelConvertType\")) @filter(eq(ExcelConvertType.identifier, \"" + identifier + "\") and eq(ExcelConvertType.excelName, \"" + name + "\") and eq(ExcelConvertType.status, 1)) { uid instance.identifier instance.isa ExcelConvertType.identifier ExcelConvertType.excelName ExcelConvertType.vcmsName ExcelConvertType.relationType ExcelConvertType.status ExcelConvertType.index }}";
        if (!fromExcel) {
            querySql = "{instances(func: anyofterms(instance.isa, \"ExcelConvertType\")) @filter(eq(ExcelConvertType.identifier, \"" + identifier + "\") and eq(ExcelConvertType.vcmsName, \"" + name + "\") and eq(ExcelConvertType.status, 1)) { uid instance.identifier instance.isa ExcelConvertType.identifier ExcelConvertType.excelName ExcelConvertType.vcmsName ExcelConvertType.relationType ExcelConvertType.status ExcelConvertType.index }}";
        }
        DgraphProto.Response response;
        try {
            try (Transaction transaction = dgraphClient.newReadOnlyTransaction()) {
                response = transaction.query(querySql);
            }
        } catch (Exception e) {
            return Collections.emptyMap();
        }
        Map<String, List<Map<String, String>>> res = JSONObject.parseObject(response.getJson().toStringUtf8(), new TypeReference<>() {
        });
        if (res.get("instances").isEmpty()) {
            return Collections.emptyMap();
        } else {
            return res.get("instances").get(0);
        }
    }

    public String getPredicateType(String type) {
        String result;
        List<String> types = new ArrayList<>((Arrays.asList("[string]", "[int]", "[float]", "[bool]", "[datetime]", "[uid]", "[geo]", "[default]")));
        if (types.contains(type)) {
            result = type;
        } else if ("json".equals(type)) {
            result = "string";
        } else if (type.contains("[]")) {
            result = "[uid]";
        } else {
            result = type;
        }
        return result;
    }


    /**
     * @param excelIdentifier -
     * @return -
     * @desc 获取用户导入表头
     * @author tanxianchen
     * @date 2022/9/11
     */
    public String getHeadIdentifier(String excelIdentifier) {
        String querySql = "{instances(func: anyofterms(instance.isa, \"ImportCovertType\")) @filter(eq(ImportCovertType.excelHeadName, \"" + excelIdentifier + "\") and eq(ImportCovertType.status, 1)) { uid instance.identifier instance.isa ImportCovertType.excelHeadName ImportCovertType.typeIdentifier ImportCovertType.status }}";
        DgraphProto.Response response;
        try {
            try (Transaction transaction = dgraphClient.newReadOnlyTransaction()) {
                response = transaction.query(querySql);
            }
        } catch (Exception e) {
            log.error("查询excel表头失败: {}", e.getMessage());
            return "";
        }
        Map<String, List<Map<String, String>>> res = JSONObject.parseObject(response.getJson().toStringUtf8(), new TypeReference<>() {
        });
        if (res.get("instances").isEmpty()) {
            return "";
        } else {
            return res.get("instances").get(0).getOrDefault("ImportCovertType.typeIdentifier", "");
        }
    }

    /**
     * @param beforeOrAfter    -
     * @param methodIdentifier -
     * @return -
     * @desc 查询前后置服务
     * @author tanxianchen
     * @date 2022/9/12
     */
    public List<Map<String, String>> getExtPluginHost(String beforeOrAfter, String methodIdentifier) {
        String query = "{\n" +
                "\tinstances(func: anyofterms(instance.isa, \"extendtype\"), orderasc:instance.identifier) @filter(eq(extendtype.status, 1) and eq(extendtype.runStatus, 1) and anyofterms(extendtype.beforeOrAfter, \"" + beforeOrAfter + "\") and anyofterms(extendtype.methodIdentifier, \"" + methodIdentifier + "\")) {\n" +
                "\t\tuid\n" +
                "\t\textendtype.beforeOrAfter\n" +
                "\t\textendtype.codeIdentifier\n" +
                "\t\textendtype.host\n" +
                "\t\textendtype.methodIdentifier\n" +
                "\t\textendtype.runStatus\n" +
                "\t\textendtype.status\n" +
                "\t}\n" +
                "}";
        List<Map<String, String>> list = new ArrayList<>();
        try {
            Transaction transaction = dgraphClient.newReadOnlyTransaction();
            DgraphProto.Response queryResponse = transaction.query(query);
            String s = Optional.ofNullable(queryResponse).map(q -> q.getJson().toStringUtf8()).get();
            list = (List<Map<String, String>>) JSONPath.read(s, "$['instances']");
        } catch (Exception e) {
            log.error("获取ExtPluginHost失败: {}", e.getMessage());
        }
        return list;
    }

    public Map<String, String> findRoleMap() {
        String query = "{\n" +
                "\tdata(func: eq(instance.isa,\"RoleType\")){\n" +
                "    uid\n" +
                "    RoleType.rolename\n" +
                "}\n" +
                "}";
        DgraphProto.Response response;
        Map<String, String> roleMap = null;
        try {
            Transaction transaction = dgraphClient.newReadOnlyTransaction();
            response = transaction.query(query);
            Map<String, List<Map<String, String>>> result = JSONObject.parseObject(response.getJson().toStringUtf8(), new TypeReference<>() {
            });
            roleMap = result.get("data").stream().collect(Collectors.toMap(v -> v.get("RoleType.rolename"), v -> v.get("uid"), (v1, v2) -> v1));
        } catch (Exception e) {
            log.info("InstanceUtil.findRoleMap 查询结果异常");
        }
        return roleMap;
    }

    public boolean importUsers(String data) {
        Transaction transaction = dgraphClient.newTransaction();
        try {
            DgraphProto.Mutation mutation = DgraphProto.Mutation.newBuilder().setSetJson(ByteString.copyFromUtf8(data)).build();
            DgraphProto.Response response = transaction.mutate(mutation);
            transaction.commit();
            ArrayList<String> strings = Optional.ofNullable(response).map(m -> new ArrayList<>(m.getUidsMap().values())).get();
            if (strings.size() > 0) {
                log.info("createInstances importUsers: 导入用户成功,userlist:{}", data);
                return true;
            }
        } catch (Exception e) {
            log.info("InstanceUtil.importUsers 导入用户失败,dql:{}", data);
        } finally {
            if (transaction != null) {
                transaction.discard();
            }
        }
        return false;
    }

    /**
     * @param uid                -
     * @param targetIdentifier   -
     * @param relationIdentifier -
     * @param edgeEnum           -
     * @param transaction        -
     * @return
     * @desc 修改数据时处理边关系
     * @author tanxianchen
     * @date 2023/2/8
     */
    public Boolean EdgeManage(String uid, String targetIdentifier, String relationIdentifier, Newvcms.RelationInfo.EdgeEnum edgeEnum, Transaction transaction) {
        try {
            if (Newvcms.RelationInfo.EdgeEnum.SECTION.getNumber() < edgeEnum.getNumber()) {
                String query = "{instances(func: uid(\"%s\")) { uid %s @filter(eq(%s.status, 1)){ uid } }}";
                query = String.format(query, uid, relationIdentifier, targetIdentifier);
                DgraphProto.Response response = transaction.query(query);
                String result = Optional.ofNullable(response).map(q -> q.getJson().toStringUtf8()).get();
                ObjectMapper objectMapper = new ObjectMapper();
                JmesPath<JsonNode> jmespath = new JacksonRuntime();
                Expression<JsonNode> expression;
                if (Newvcms.RelationInfo.EdgeEnum.OVERALLANDDELETE.getNumber() == edgeEnum.getNumber()) {
                    // 删除边数据
                    expression = jmespath.compile("instances[*].{uid: uid, \"" + relationIdentifier + "\": \"" + relationIdentifier + "\"[*].{uid: uid, \"" + targetIdentifier + ".status\": `0`}}");
                } else {
                    // 删除边关系
                    expression = jmespath.compile("instances[*].{uid: uid, \"" + relationIdentifier + "\": \"" + relationIdentifier + "\"[*].{uid: uid}}");
                }
                JsonNode jsonNode = objectMapper.readTree(result);
                JsonNode res = expression.search(jsonNode);
                String queryResult = res.toString();
                DgraphProto.Response delResponse;
                if (Newvcms.RelationInfo.EdgeEnum.OVERALLANDDELETE.getNumber() == edgeEnum.getNumber()) {
                    delResponse = transaction.mutate(DgraphProto.Mutation.newBuilder().setSetJson(ByteString.copyFromUtf8(queryResult)).build());
                } else {
                    delResponse = transaction.mutate(DgraphProto.Mutation.newBuilder().setDeleteJson(ByteString.copyFromUtf8(queryResult)).build());
                }
                return delResponse.hasMetrics();
            }
        } catch (Exception e) {
            log.error("EdgeManage: UID: {}, relationIdentifier: {}, error: {}", uid, relationIdentifier, e.getMessage());
            return false;
        }
        return true;
    }
}
