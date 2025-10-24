package com.visionvera.vnos.vcms.extUtils;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.visionvera.vnos.newvcmsext.Newvcmsext;
import io.dgraph.DgraphClient;
import io.dgraph.DgraphProto;
import io.dgraph.Transaction;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @name com.visionvera.vnos.vcms.extUtils
 * @author tanxianchen
 * @date 2022/7/29
 */
@Component
public class DeviceDeleteCheck {
    @Resource
    private DgraphClient dgraphClient;

    /**
     *
     * @desc
     * @author tanxianchen
     * @date 2022/7/29
     * @param   deleteInfoList  -
     * @return
     */
    public List<Map<String, String>> run(List<Newvcmsext.DeleteInfo> deleteInfoList) {
        if (deleteInfoList.size() == 0) {
            return Collections.emptyList();
        }
        List<Map<String, String>> list = new ArrayList<>();
        List<String> deleteUidList = new ArrayList<>();
        for (Newvcmsext.DeleteInfo deleteInfo : deleteInfoList) {
            deleteUidList.add(deleteInfo.getUid());
        }
        String uids = deleteUidList.stream().map(String::valueOf).collect(Collectors.joining(","));
        String queryString = "{instances(func: anyofterms(instance.isa, \"devicetype\")) @filter (uid(" + uids + ")) { uid devicetype.mac devicetype.deviceModel devicetype.name devicetype.type}}";
        Transaction transaction = dgraphClient.newReadOnlyTransaction();
        DgraphProto.Response response = transaction.query(queryString);
        Map<String, List<Map<String, String>>> res = JSONObject.parseObject(response.getJson().toStringUtf8(), new TypeReference<>() {
        });
        List<Map<String, String>> mapList = res.get("instances");
        for (Map<String, String> map : mapList) {
            Map<String, String> stringMap = new HashMap<>();
            String mac = map.getOrDefault("devicetype.mac", "");
            stringMap.put("devicetype.deviceModel", map.getOrDefault("devicetype.deviceModel", ""));
            stringMap.put("devicetype.name", map.getOrDefault("devicetype.name", ""));
            stringMap.put("devicetype.type", map.getOrDefault("devicetype.type", ""));
            stringMap.put("devicetype.mac", mac);
            if (StringUtils.isNotBlank(mac)) {
                String query = "{instances(func: anyofterms(instance.isa, \"userlisttype\")) @filter(eq(userlisttype.status, 1) and eq(userlisttype.userStatus, \"在线\") and eq(userlisttype.Mac, \"" + mac + "\")) { count(uid) }}";
                DgraphProto.Response responseUser = transaction.query(query);
                Map<String, List<Map<String, String>>> resUser = JSONObject.parseObject(responseUser.getJson().toStringUtf8(), new TypeReference<>() {
                });
                String count = resUser.get("instances").get(0).get("count");
                if (0 < Integer.parseInt(count)) {
                    stringMap.put("reason", "设备在线");
                    stringMap.put("result", "失败");
                    list.add(stringMap);
                } else {
                    stringMap.put("reason", "");
                    stringMap.put("result", "成功");
                }
            } else {
                stringMap.put("reason", "获取mac失败");
                stringMap.put("result", "失败");
                list.add(stringMap);
            }
        }
        transaction.close();
        return list;
    }
}
