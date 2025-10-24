package com.visionvera.vnos.vcms.utils;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.burt.jmespath.Expression;
import io.burt.jmespath.JmesPath;
import io.burt.jmespath.jackson.JacksonRuntime;
import io.dgraph.DgraphClient;
import io.dgraph.DgraphProto;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.lib.jse.JsePlatform;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @name com.visionvera.vnos.vcms.utils
 * @author tanxianchen
 * @date 2022/8/2
 */
@Component
@Slf4j(topic = "convertLog")
public class ConvertUtil {
    @Resource
    DgraphClient dgraphClient;

    /**
     *
     * @desc
     * @author tanxianchen
     * @date 2022/8/6
     * @param   scriptInfo  -
     * @return
     */
    public String formatJson(Map<String, String> scriptInfo, String data, boolean preScript) {
        String useScript = preScript ? scriptInfo.getOrDefault("ConvertScript.usePreScript", "") : scriptInfo.getOrDefault("ConvertScript.useSufScript", "");
        String dql = preScript ? scriptInfo.getOrDefault("ConvertScript.dqlScript", "") : data;
        String script = preScript ? scriptInfo.getOrDefault("ConvertScript.preScript", "") : scriptInfo.getOrDefault("ConvertScript.sufScript", "");
        String language = preScript ? scriptInfo.getOrDefault("ConvertScript.preLanguage", "") : scriptInfo.getOrDefault("ConvertScript.sufLanguage", "");
        if ("1".equals(useScript) && StringUtils.isNotBlank(script)) {
            switch (language) {
                case "jmesPath":
                    dql = runJmesPathScript(script, dql, data);
                    break;
                case "lua":
                    dql = runLuaScript(script, dql, data);
                    break;
                case "json":
                    dql = jsonScript(data);
                    break;
                default:
                    break;
            }
        }
        return dql;
    }

    /**
     *
     * @desc
     * @author tanxianchen
     * @date 2022/8/5
     * @param   scriptName  -
     * @return
     */
    public List<Map<String, String>> getConvertScript(String scriptName) {
        List<Map<String, String>> mapList = Collections.emptyList();
        String query = "{instances(func: anyofterms(instance.isa,\"ConvertScript\")) @filter(eq(ConvertScript.status,1) and eq(ConvertScript.name, \"" + scriptName + "\")) { uid instance.identifier instance.isa instance.status ConvertScript.name ConvertScript.description ConvertScript.dqlScript ConvertScript.usePreScript ConvertScript.preLanguage ConvertScript.perScript ConvertScript.useSufScript ConvertScript.sufLanguage ConvertScript.sufScript ConvertScript.status }}";
        DgraphProto.Response response = dgraphClient.newReadOnlyTransaction().query(query);
        Pair<Boolean, String> resultPair = DgraphUtil.getQueryResult(response.getJson().toStringUtf8());
        if (resultPair.getKey()) {
            mapList = JSONObject.parseObject(resultPair.getValue(), new TypeReference<>() {
            });
            if (mapList.size() > 1) {
                log.info("ConvertScript 查询结果大于1: {}", mapList);
            }
        }
        return mapList;
    }

    /**
     *
     * @desc
     * @author tanxianchen
     * @date 2022/8/6
     * @param   script  -
     * @param   dql  -
     * @param   data  -
     * @return
     */
    public String runJmesPathScript(String script, String dql, String data) {
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            JmesPath<JsonNode> jmespath = new JacksonRuntime();
            Expression<JsonNode> expression = jmespath.compile(script);
            JsonNode input = objectMapper.readTree(dql);
            JsonNode result = expression.search(input);
            dql = result.toString();
        } catch (Exception e) {
            log.error("JmesPaht调用失败: {}", e.getMessage());
            return "";
        }
        return dql;
    }

    /**
     *
     * @desc
     * @author tanxianchen
     * @date 2022/8/7
     * @param   script  -
     * @param   dql  -
     * @param   data  -
     * @return
     */
    public String runLuaScript(String script, String dql, String data) {
        try {
            Globals globals = JsePlatform.standardGlobals();
            LuaValue loadfile = globals.load(script);
            LuaValue luaValue = loadfile.call(LuaValue.valueOf(dql));
            dql = luaValue.checkjstring();
        } catch (Exception e) {
            log.error("Lua调用失败: {}", e.getMessage());
            return "";
        }
        return dql;
    }

    public String jsonScript(String data) {
        Map<String, Object> map = new HashMap<>();
        Map<String, String> mapData = JSONObject.parseObject(data, Map.class);
        map.put("set", JSONObject.parseObject(mapData.getOrDefault("set", JSONObject.toJSONString(Collections.emptyList())), List.class));
        map.put("delete", JSONObject.parseObject(mapData.getOrDefault("delete", JSONObject.toJSONString(Collections.emptyList())), List.class));
        return JSONObject.toJSONString(map);
    }
}
