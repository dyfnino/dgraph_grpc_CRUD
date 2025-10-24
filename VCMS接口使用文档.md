# VCMS接口使用文档

## 查询请求FindInstance

### 请求调用端口： 

调用端口：9090 

### 请求方法：

调用grpc

### 请求参数：

| 属性                                                 | 类型           | 说明               |
| ---------------------------------------------------- | -------------- | ------------------ |
| condition-type_identifier                            | string         | 当前请求的模型表示 |
| condition-properties                                 | string[]       | 数据列             |
| condition-page                                       | int32          | 当前页数           |
| condition-page_size                                  | int32          | 当前页数数据量     |
| condition-Sorter-OrderEnum                           | enum           | 排序方式           |
| condition-Sorter-propertyIdentifier                  | string         | 排序字段           |
| condition-expression                                 | string         | 条件组织占位符     |
| condition-PropertyExpression-property                | string         | 关系属性           |
| condition-PropertyExpression-operator                | string         | 操作符             |
| condition-PropertyExpression-value                   | string         | 属性值             |
| condition-is_groupby                                 | bool           | 分组排序（置空）   |
| condition-groupby_property                           | string         | 分组排序字段       |
| condition-RelationFilter-relation_filters            | RelationFilter | 关系过滤器标识符   |
| condition-RelationFilter-expression                  | string         | 条件组织展位       |
| condition-RelationFilter-PropertyExpression-property | string         | 关系属性           |
| condition-RelationFilter-PropertyExpression-operator | string         | 操作符             |
| condition-RelationFilter-PropertyExpression-value    | string         | 属性值             |
| condition-RelationFilter-source_identifier           | string         | 源节点条件         |
| condition-RelationFilter-target_identifier           | string         | 目标节点条件       |

### 返回值：

| 属性             | 类型   | 说明             |
| ---------------- | ------ | ---------------- |
| code             | int32  | 请求结果标识     |
| message          | string | 请求结果反馈信息 |
| result-page      | int32  | 返回数据页数     |
| result-page_size | int32  | 返回数据数量     |
| result-total     | string | 返回数据总量     |
| result-data      | string | 返回数据内容     |

### 请求数据：

```json
{
	"condition": [{
		"type_identifier": "userlisttype",
		"values": {
			"userlisttype.age": "16"
		},
		"page": 1,
		"page_size": 10,
		"relation_info": [{
			"relation_identifier": "ConnectType.GatewayType",
			"source_identifier": "ConnectType",
			"target_identifier": "GatewayType"
		}]
	}]
}
```



### 返回数据

```json
{
	"result": [
		{
			"page": 1,
			"page_size": 10,
			"total": "{\"userlisttype\":[{\"count\":59}]}",
			"data": "{\"instances\":[{\"uid\":\"0x11426\",\"instance.identifier\":\"b86d774bcbf94b9c\",\"instance.isa\":[\"userlisttype\"],\"userlisttype.username\":\"vvoe测试别动\",\"userlisttype.userStatus\":\"离线\",\"userlisttype.LockedState\":\"0\",\"userlisttype.loginPassword\":\"e10adc3949ba59abbe56e057f20f883e\",\"userlisttype.Mac\":\"\",\"userlisttype.phone\":\"15838656836\",\"userlisttype.menuauth\":\"[\\\"0xc438\\\"]\",\"userlisttype.loginAccount\":\"vvoe1\",\"userlisttype.status\":1},{\"uid\":\"0x11435\",\"instance.identifier\":\"7e1290c116774978\",\"instance.isa\":[\"userlisttype\"],\"userlisttype.username\":\"毕波\",\"userlisttype.userStatus\":\"0\",\"userlisttype.LockedState\":\"0\",\"userlisttype.loginPassword\":\"e10adc3949ba59abbe56e057f20f883e\",\"userlisttype.Mac\":\"\",\"userlisttype.phone\":\"13415836914\",\"userlisttype.menuauth\":\"[\\\"0xc438\\\"]\",\"userlisttype.loginAccount\":\"bibo\",\"userlisttype.status\":1,\"userlisttype.updateTime\":1668168970018},{\"uid\":\"0x1144f\",\"instance.identifier\":\"ccad5eb9f12e460e\",\"instance.isa\":[\"userlisttype\"],\"userlisttype.username\":\"主流程测试用户\",\"userlisttype.LockedState\":\"0\",\"userlisttype.loginPassword\":\"e10adc3949ba59abbe56e057f20f883e\",\"userlisttype.phone\":\"18822222222\",\"userlisttype.menuauth\":\"[\\\"0xc438\\\"]\",\"userlisttype.loginAccount\":\"zlccs\",\"userlisttype.region\":\"\",\"userlisttype.status\":1},{\"uid\":\"0x11451\",\"instance.identifier\":\"222a5957d7bc4fac\",\"instance.isa\":[\"userlisttype\"],\"userlisttype.username\":\"主流程测试用户2\",\"userlisttype.LockedState\":\"0\",\"userlisttype.phone\":\"18833333333\",\"userlisttype.menuauth\":\"[\\\"0xc438\\\"]\",\"userlisttype.loginAccount\":\"zlccs2\",\"userlisttype.status\":1},{\"uid\":\"0x11457\",\"instance.identifier\":\"eb12a3bdb9a04ce8\",\"instance.isa\":[\"userlisttype\"],\"userlisttype.username\":\"密码测试5\",\"userlisttype.LockedState\":\"1\",\"userlisttype.phone\":\"18820394874\",\"userlisttype.menuauth\":\"[\\\"0xc438\\\"]\",\"userlisttype.loginAccount\":\"mmcs5\",\"userlisttype.status\":1},{\"uid\":\"0x1145b\",\"instance.identifier\":\"aad26956a6c54d3f\",\"instance.isa\":[\"userlisttype\"],\"userlisttype.username\":\"主流程测试3\",\"userlisttype.LockedState\":\"1\",\"userlisttype.loginPassword\":\"e10adc3949ba59abbe56e057f20f883e\",\"userlisttype.phone\":\"13928475643\",\"userlisttype.menuauth\":\"[\\\"0x1145a\\\",\\\"0x113c4\\\"]\",\"userlisttype.loginAccount\":\"zlccs3\",\"userlisttype.region\":\"\",\"userlisttype.status\":1,\"userlisttype.updateTime\":1663294126778},{\"uid\":\"0x11462\",\"instance.identifier\":\"8fa775735dcc41b7\",\"instance.isa\":[\"userlisttype\"],\"userlisttype.username\":\"LZC\",\"userlisttype.LockedState\":\"0\",\"userlisttype.loginPassword\":\"e10adc3949ba59abbe56e057f20f883e\",\"userlisttype.phone\":\"15535538651\",\"userlisttype.menuauth\":\"[\\\"0xc438\\\",\\\"0x113c4\\\"]\",\"userlisttype.loginAccount\":\"luzhichao\",\"userlisttype.region\":\"\",\"userlisttype.status\":1,\"userlisttype.updateTime\":1663294257809},{\"uid\":\"0x1148f\",\"instance.identifier\":\"495c6b51e40c4d8a\",\"instance.isa\":[\"userlisttype\"],\"userlisttype.LockedState\":\"1\",\"userlisttype.loginPassword\":\"e10adc3949ba59abbe56e057f20f883e\",\"userlisttype.loginAccount\":\"ukey_11:43:11:11\",\"userlisttype.status\":1},{\"uid\":\"0x11492\",\"instance.identifier\":\"2ee26e8438014a92\",\"instance.isa\":[\"userlisttype\"],\"userlisttype.LockedState\":\"0\",\"userlisttype.loginPassword\":\"e10adc3949ba59abbe56e057f20f883e\",\"userlisttype.loginAccount\":\"ukey_60:f2:ef:f7:05:17\",\"userlisttype.status\":1},{\"uid\":\"0x1158a\",\"instance.identifier\":\"06affbeac8624c60\",\"instance.isa\":[\"userlisttype\"],\"userlisttype.userStatus\":\"0\",\"userlisttype.LockedState\":\"0\",\"userlisttype.loginPassword\":\"e10adc3949ba59abbe56e057f20f883e\",\"userlisttype.Mac\":\"\",\"userlisttype.loginAccount\":\"ldap_bEAB0FGFQgY=\",\"userlisttype.status\":1,\"userlisttype.updateTime\":1663225510435}]}"
		}
	],
	"code": 200,
	"message": "ok"
}
```



## 添加请求CreateInstance

### 请求调用端口：

9090

### 请求方式：

grpc调用

### 请求参数：

| 属性                                        | 类型               | 说明         |
| ------------------------------------------- | ------------------ | ------------ |
| instances-type_identifier                   | string             | 当前模型标识 |
| instances-values                            | map<string,string> |              |
| instances-uid                               | string             | 当前模型uid  |
| instances-relation_info-relation_identifier | string             | 关系标识     |
| instances-relation_info-source_identifier   | string             | 源节点条件   |
| instances-relation_info-target_identifier   | string             | 目标节点条件 |

### 返回值:

| 属性             | 类型   | 说明           |
| ---------------- | ------ | -------------- |
| code             | int32  | 状态码         |
| message          | string | 返回消息       |
| result-page      | int32  | 返回页码       |
| result-page_size | int32  | 返回页面数据量 |
| result-total     | string | 返回数据总量   |
| result-data      | string | 返回数据内容   |

### 请求数据：

 ```json
{
	"instances": [{
		"type_identifier": "userlisttype",
		"values": {
			"userlisttype.age": "16"
		},
		"relation_info": [{
			"relation_identifier": "ConnectType.GatewayType",
			"source_identifier": "ConnectType",
			"target_identifier": "GatewayType"
		}]
	}]
}
 ```







### 返回结果:

```json
{
	"uid": [
		"0x57eac"
	],
	"code": 200,
	"message": "ok"
}
```



## 修改请求UpdateInstences

### 请求调用端口：

9090

### 请求方式：

grpc

### 请求参数：

| 属性                                       | 类型               | 说明          |
| ------------------------------------------ | ------------------ | ------------- |
| instence-type_identifier                   | string             | 当前模型标识  |
| instence-values                            | map<string,string> |               |
| instence-uid                               | string             | 插入的模型uid |
| instence-relation_info-relation_identifier | string             | 关系标识      |
| instence-relation_info-source_identifier   | string             | 源节点条件    |
| instence-relation_info-target_identifier   | string             | 目标节点条件  |

### 返回值：

| 属性    | 类型   | 说明     |
| ------- | ------ | -------- |
| code    | string | 状态码   |
| message | string | 返回消息 |



### 请求数据：

```json
{
	"instances": [
		{
			"type_identifier": "userlisttype",
			"values": {
				"userlisttype.age": "16"
			},
			"uid": "0x57eac",
			"relation_info": [
				{
					"relation_identifier": "ConnectType.GatewayType",
					"source_identifier": "ConnectType",
					"target_identifier": "GatewayType"
				}
			]
		}
	]
}
```



### 返回结果：

```json
{
	"code": 200,
	"message": "ok"
}
```



## 删除请求DeleteInstences

### 请求调用端口：

9090

### 请求方式：

grpc

### 请求参数：

| 属性                                    | 类型          | 说明         |
| --------------------------------------- | ------------- | ------------ |
| operation                               | OperationEnum | 判断边操作   |
| deleteInfo-identifier                   | string        | 模型的标识   |
| deleteInfo-uid                          | string        | 数据唯一标识 |
| relationdeleteInfo-relatioon_identifier | string        | 关系模型标识 |
| relaitondeleteInfo-source_identifier    | string        | 源节点条件   |
| relationdeleteInfo-target_identifier    | string        | 目标节点条件 |
| relationdeleteInfo-relation_uid         | string        | 关联uid列表  |

### 返回值:

| 属性    | 类型   | 说明           |
| ------- | ------ | -------------- |
| code    | int32  | 结果状态码     |
| message | string | 返回信息       |
| num     | int32  | 删除成功数量   |
| date    | string | 删除数据的内容 |

### 请求数据：

```json
{
	"operation": 0,
	"deleteInfo": [
		{
			"identifier": "userlisttype",
			"uid": "0x57eac",
			"relation_delete_info": [
				{
					"relation_identifier": "ConnectType.GatewayType",
					"source_identifier": "ConnectType",
					"target_identifier": "GatewayType",
					"relation_uid": [
						"6f77999a-cf02-42c9-8084-ccc38353bb47"
					]
				}
			]
		}
	]
}
```



### 返回结果：

```json
{
	"code": 200,
	"message": "ok",
	"num": 1,
	"data": ""
}
```



## 批量导入请求BatchImportInstanceStream

### 请求调用端口：

9090

### 请求方式：

grpc

### 请求参数：

| 属性     | 类型   | 说明          |
| -------- | ------ | ------------- |
| file_url | string | 文件的url地址 |

### 返回值:

| 属性             | 类型   | 说明         |
| ---------------- | ------ | ------------ |
| code             | int32  | 状态码       |
| message          | string | 返回消息     |
| success          | string | 返回成功状态 |
| failed           | string | 返回失败状态 |
| rate_of_progress | string | 结果完成度   |

### 



## 查询请求FindByScript

### 请求调用端口：

9090

### 请求方式：

grpc

### 请求参数：

| 属性       | 类型               | 说明     |
| ---------- | ------------------ | -------- |
| scriptName | string             | 脚本名称 |
| args       | map<string,string> | ——       |

### 返回值：

| 属性    | 类型   | 说明         |
| ------- | ------ | ------------ |
| code    | int32  | 状态码       |
| message | string | 返回信息内容 |
| data    | string | 返回数据内容 |



### 

## 保存请求SaveByScript

### 请求调用端口：

9090

### 请求方式:

grpc

### 请求参数：

| 参数       | 类型               | 说明 |
| ---------- | ------------------ | ---- |
| scriptName | string             |      |
| args       | map<string,string> |      |

### 返回值：

| 参数    | 类型   | 说明     |
| ------- | ------ | -------- |
| code    | int32  | 状态码   |
| message | string | 返回信息 |
| data    | string | 返回数据 |



### 



## 查询符号表

| 输入       | 解析                               |
| ---------- | ---------------------------------- |
| eq         | =                                  |
| ge         | &amp;amp;gt=                       |
| gt         | &amp;amp;gt=                       |
| le         | amp;lt=                            |
| lt         | &lt                                |
| has        | 含有某个指定属性                   |
| uid        | 查询包含uid                        |
| match      | 字符串Levenshtein distance算法匹配 |
| regexp     | 正则匹配                           |
| anyofterms | 分词匹配                           |
| allofterms | 多分词匹配                         |
| alloftext  | 全文索引                           |