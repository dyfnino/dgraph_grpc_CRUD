package com.visionvera.vnos.vcms.extUtils;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import io.dgraph.DgraphClient;
import io.dgraph.DgraphProto;
import io.dgraph.Transaction;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * @name com.visionvera.vnos.vcms.extUtils
 * @author tanxianchen
 * @date 2022/7/28
 */
@Component
public class DeviceCheck {
    @Resource
    private DgraphClient dgraphClient;

    /**
     *
     * @desc 设备服务基础验证
     * @author tanxianchen
     * @date 2022/7/28
     * @param   createContextMap  -
     * @return
     */
    public Pair<Boolean, String> run(Map<String, String> createContextMap) {
        boolean flag = true;
        String message = "";
        Transaction transaction = dgraphClient.newReadOnlyTransaction();

        String mac = createContextMap.getOrDefault("devicetype.mac", "");
        String type = createContextMap.getOrDefault("devicetype.type", "");
        if (!"VVoE".equals(type)) {
            flag = false;
            message = "设备类型无效";
        }
        if (flag && !mac.matches("([A-Fa-f0-9]{2}:){5}[A-Fa-f0-9]{2}")) {
            flag = false;
            message = "MAC地址无效";
        }
        if (flag) {
            String querySql = "{instances(func: eq(devicetype.mac, \"" + mac + "\")) @filter(eq(devicetype.status, 1)) { count(uid)}}";
            DgraphProto.Response response = transaction.query(querySql);
            Map<String, List<Map<String, String>>> res = JSONObject.parseObject(response.getJson().toStringUtf8(), new TypeReference<>() {
            });
            if (!"0".equals(res.get("instances").get(0).get("count"))) {
                flag = false;
                message = "设备数据已经存在";
            }
        }
        transaction.close();
        return Pair.of(flag, message);
    }
}
