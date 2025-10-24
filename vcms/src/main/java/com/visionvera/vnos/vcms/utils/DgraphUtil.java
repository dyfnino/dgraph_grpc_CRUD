package com.visionvera.vnos.vcms.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.burt.jmespath.Expression;
import io.burt.jmespath.JmesPath;
import io.burt.jmespath.jackson.JacksonRuntime;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.tuple.Pair;

import java.util.Arrays;

/**
 * @name com.visionvera.vnos.vcms.utils
 * @author tanxianchen
 * @date 2022/8/2
 */
@Slf4j
public class DgraphUtil {
    /**
     *
     * @desc dgraph 查询结果列表获取
     * @author tanxianchen
     * @date 2022/8/2
     * @param   input  -
     * @return Pair<Boolean, String>
     */
    public static Pair<Boolean, String> getQueryResult(String input) {
        JsonNode result;
        try {
            ObjectMapper oj = new ObjectMapper();
            JmesPath<JsonNode> jmespath = new JacksonRuntime();
            Expression<JsonNode> expression = jmespath.compile("instances[]");
            JsonNode jsonNode = oj.readTree(input);
            result = expression.search(jsonNode);
        } catch (Exception e) {
            log.error("Dgraph 结果解析失败: {}", Arrays.toString(e.getStackTrace()));
            return Pair.of(false, e.getMessage());
        }
        return Pair.of(true, result.toString());
    }

    /**
     *
     * @desc
     * @author tanxianchen
     * @date 2022/8/9
     * @param   input  -
     * @return
     */
    public static Pair<Boolean, String> getAddResult(String input) {
        JsonNode result;
        try {
            ObjectMapper oj = new ObjectMapper();
            JmesPath<JsonNode> jmespath = new JacksonRuntime();
            Expression<JsonNode> expression = jmespath.compile("values(uids)");
            JsonNode jsonNode = oj.readTree(input);
            result = expression.search(jsonNode);
        } catch (Exception e) {
            log.error("Dgraph 结果解析失败: {}", Arrays.toString(e.getStackTrace()));
            return Pair.of(false, e.getMessage());
        }
        return Pair.of(true, result.toString());
    }

    /**
     *
     * @desc
     * @author tanxianchen
     * @date 2022/8/9
     * @param   input  -
     * @return
     */
    public static Pair<Boolean, String> getUpdateResult(String input) {
        JsonNode result;
        try {
            ObjectMapper oj = new ObjectMapper();
            JmesPath<JsonNode> jmespath = new JacksonRuntime();
            Expression<JsonNode> expression = jmespath.compile("code");
            JsonNode jsonNode = oj.readTree(input);
            result = expression.search(jsonNode);
        } catch (Exception e) {
            log.error("Dgraph 结果解析失败: {}", Arrays.toString(e.getStackTrace()));
            return Pair.of(false, e.getMessage());
        }
        return Pair.of(true, result.toString());
    }
}
