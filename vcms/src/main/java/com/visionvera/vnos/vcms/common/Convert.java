package com.visionvera.vnos.vcms.common;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.JSONPath;
import com.alibaba.fastjson.TypeReference;
import com.visionvera.vnos.vcms.entities.PropertyStruct;
import com.visionvera.vnos.vcms.entities.TypeStruct;
import io.dgraph.DgraphClient;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component
public class Convert {

    @Autowired
    private DgraphClient dgraphClient;

    public Map convertPropertyValueToJsonMap(String identifier, PropertyStruct[] propertyStructs, Map<String, String> values) {
        Map<String, Object> newMap = new HashMap<>();
        // 遍历属性元数据
        if ("property".equals(identifier)) {
            newMap.put("instance.isa", new String[]{"property"});
            newMap.put("property.status", "1");
            newMap.putAll(values);
            return newMap;
        }
        Arrays.stream(propertyStructs).forEach(p ->
        {
            String property_type = p.getProperty_type();
            var property_identifier = p.getProperty_identifier();
            StringBuilder key = new StringBuilder(identifier);
            key.append(".").append(property_identifier);
            // 如果实例数据中存在值
            if (!(!isBasicType(property_type) && StringUtils.isBlank(values.get(key.toString())))) {
                if (values.containsKey(key.toString())) {
                    var oldValue = values.get(key.toString());
                    newMap.put(key.toString(), convertValueByType(oldValue, property_type));
                }
            }
        });
        // 添加实例状态   1正常   0 删除
        StringBuilder statusStrb = new StringBuilder();
        statusStrb.append(identifier).append(".status");
        if (!newMap.isEmpty()) {
            if (values.containsKey(statusStrb.toString())) {
                String oldstatus = values.get(statusStrb.toString());
                newMap.put(statusStrb.toString(), oldstatus.equals("1") ? 1 : 0);
            } else {
                newMap.put(statusStrb.toString(), 1);
            }
        }
        return newMap;
    }

    public List<String> convertPropertyJsonMap(String identifier, PropertyStruct[] propertyStructs) {
        List<String> list = new ArrayList<>();
        list.add(" uid instance.identifier instance.isa ");
        // 遍历属性元数据
        Arrays.stream(propertyStructs).forEach(p ->
        {
            var property_identifier = p.getProperty_identifier();
            StringBuilder key = new StringBuilder(identifier);
            key.append(".").append(property_identifier);
            if (!list.contains(key.toString())) {
                list.add(key.toString());
            }
        });
        return list;
    }

    public Map convertToJsonMap(String identifier, PropertyStruct[] propertyStructs, Map<String, String> values) {
        Map<String, Object> newMap = new HashMap<>();
        // 遍历属性元数据
        Arrays.stream(propertyStructs).forEach(p ->
        {
            String property_type = p.getProperty_type();
            var property_identifier = p.getProperty_identifier();
            StringBuilder key = new StringBuilder(identifier);
            key.append(".").append(property_identifier);
            // 如果实例数据中存在值
            if (!(!isBasicType(property_type) && StringUtils.isBlank(values.get(key.toString())))) {
                if (values.containsKey(key.toString())) {
                    var oldValue = values.get(key.toString());
                    newMap.put(key.toString(), convertValueByType(oldValue, property_type));
                }
            }
        });
        return newMap;
    }

    public Object convertValueByType(String value, String type) {
        // 类型包含：基础数据类型， 集合， 复合数据类型（is type）
        Object o = new Object();
        if (isCollection(type)) {
            // 如果是集合类型 先判断是什么类型的集合
            var childType = getChildType(type);
            // 如果是集合类型，那么去掉集合标记[]
            /**
             * "instance.isa": [
             *           "type"
             *         ]
             */
            //var stringList = Arrays.asList(value.substring(1, value.length() - 1).split(","));
            var stringList = JSONObject.parseArray(value);
            List<Object> list = new ArrayList<>();
            stringList.forEach(s->
            {
                if (isBasicType(childType)) {
                    list.add(convertValueByType(s.toString(),childType));
                }else {
                    list.add(convertValueByType(JSONObject.toJSONString(s),childType));
                }
            });
            o = list;
        }else if (isBasicType(type)) {
            // 如果是基础类型
            // "string", "int", "float", "bool", "date", "datetime", "uid", "geo", "json", "text", "html", "file", "markdown",
            switch (type) {
                case "int": o = Integer.parseInt(value); break;
                case "float": o = Float.parseFloat(value); break;
                case "bool": o = Boolean.parseBoolean(value); break;
                default: o = value;
            }
        }else {
            List<Map<String, String>> mapList = new ArrayList<>();
            //  如果是复合类型 就获取元数据 转换值
            var propertyStruct = getPropertyStruct(type);
            if (value.startsWith("[{") && value.endsWith("}]")) {
                List<Map<String, String>> valueList = JSONObject.parseObject(value, new TypeReference<List<Map<String, String>>>() {
                });
                for (Map<String, String> map : valueList) {
                    HashMap newMap = new HashMap();
                    newMap.putAll(convertPropertyValueToJsonMap(type, propertyStruct, map));
                    var instancePropertyStruct = getPropertyStruct("instance");
                    newMap.putAll(convertPropertyValueToJsonMap("instance", instancePropertyStruct, map));
                    if (map.containsKey("uid")) {
                        newMap.put("uid", map.get("uid"));
                    }
                    mapList.add(newMap);
                }
                o = mapList;
            } else {
                Map<String, String> map = JSONObject.parseObject(value, new TypeReference<Map<String, String>>() {
                });
                HashMap newMap = new HashMap();
                newMap.putAll(convertPropertyValueToJsonMap(type, propertyStruct, map));
                var instancePropertyStruct = getPropertyStruct("instance");
                newMap.putAll(convertPropertyValueToJsonMap("instance", instancePropertyStruct, map));
                if (map.containsKey("uid")) {
                    newMap.put("uid", map.get("uid"));
                }
                o = newMap;
            }
        }
        return o;
    }

    public static String getChildType(String type) {
        if (type.length() <= 2 || !type.contains("[]")) return type;
        return type.substring(0,type.length()-2);
    }

    /**
     * 根据结尾[] 判断是数组类型
     * @param type
     * @return
     */
    public static boolean isCollection(String type) {
        if (type.contains("[]")) {
            return true;
        }
        return false;
    }

    public static boolean isBasicType(String type) {
        // "string", "int", "float", "boolean", "date", "datetime", "uid", "geo", "json", "text", "html", "file", "markdown",
        var types = new HashSet<>(Arrays.asList("string", "int", "float", "bool", "datetime", "uid", "geo", "json", "[string]", "[int]", "[float]", "[bool]", "[datetime]", "[uid]", "[geo]", "[default]"));
        if (types.contains(type)) {
            return true;
        }
        return false;
    }

    /**
     * @param identifier
     * @return
     */
    public PropertyStruct[] getPropertyStruct(String identifier) {
        StringBuilder propertyQuery = new StringBuilder("{data(func:eq(type.identifier,");
        propertyQuery.append(identifier);
        propertyQuery.append("))@filter(eq(type.status,1))");
        propertyQuery.append("{uid instance_identifier:instance.identifier instance_isa:instance.isa type_identifier:type.identifier type_extend:type.extend type_name:type.name type_category:type.category type_options:type.options type_property:type.property @filter(eq(property.status,1)){ uid instance_isa:instance.isa instance_identifier:instance.identifier property_identifier: property.identifier property_index:property.index property_type:property.type property_options:property.options property_default:property.default property_description:property.description property_name:property.name property_placeholder:property.placeholder property_status:property.status  property_PropertyRule:property.PropertyRule @filter(eq(PropertyRule.status, 1)){ uid instance_isa:instance.isa PropertyRule_action:PropertyRule.action PropertyRule_default:PropertyRule.default PropertyRule_options:PropertyRule.options PropertyRule_categorys:PropertyRule.categorys PropertyRule_changeRule:PropertyRule.changeRule PropertyRule_checkBoxType:PropertyRule.checkBoxType PropertyRule_display:PropertyRule.display PropertyRule_editCmpType:PropertyRule.editCmpType PropertyRule_errorMessage:PropertyRule.errorMessage PropertyRule_inputRequired:PropertyRule.inputRequired PropertyRule_inputType:PropertyRule.inputType PropertyRule_inputd:PropertyRule.inputd PropertyRule_orderField:PropertyRule.orderField PropertyRule_placehoder:PropertyRule.placehoder PropertyRule_readOnly:PropertyRule.readOnly PropertyRule_regularexpr:PropertyRule.regularexpr PropertyRule_relation:PropertyRule.relation PropertyRule_searchEnable:PropertyRule.searchEnable PropertyRule_showInTable:PropertyRule.showInTable PropertyRule_showIntable:PropertyRule.showIntable PropertyRule_viewCmpType:PropertyRule.viewCmpType PropertyRule_status:PropertyRule.status }}}}");
        var queryResponse = dgraphClient.newReadOnlyTransaction().query(propertyQuery.toString());
        // 查一下没数据的是否正确
        String s = Optional.ofNullable(queryResponse).map(r -> r.getJson().toStringUtf8()).get();
        TypeStruct typeStruct = JSONPath.read(s, "$['data'][0]", TypeStruct.class);
        if (Objects.nonNull(typeStruct)) return typeStruct.getType_property();
        return null;
    }

    public String getPropertyRule() {
        StringBuilder propertyRule = new StringBuilder();
        propertyRule.append(" uid instance.isa ");
        PropertyStruct[] propertyStructs = getPropertyStruct("PropertyRule");
        for (PropertyStruct propertyStruct : propertyStructs) {
            propertyRule.append("property.").append(propertyStruct.getProperty_identifier()).append(":PropertyRule.").append(propertyStruct.getProperty_identifier()).append(" ");
        }
        return propertyRule.toString();
    }

    public String getPropertyRuleAsALias() {
        StringBuilder propertyRule = new StringBuilder();
        propertyRule.append(" uid instance.isa ");
        PropertyStruct[] propertyStructs = getPropertyStruct("PropertyRule");
        for (PropertyStruct propertyStruct : propertyStructs) {
            propertyRule.append("property_").append(propertyStruct.getProperty_identifier()).append(":PropertyRule.").append(propertyStruct.getProperty_identifier()).append(" ");
        }
        return propertyRule.toString();
    }
}
