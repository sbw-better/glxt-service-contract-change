package com.citics.glxt.contractchange.confirmation.model;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Data;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** 费用明细查询上游响应中本功能使用的字段。 */
@Data
public class DetailFeeApiResponse {
    private Integer code;
    private String message;
    private Boolean success;
    @JsonDeserialize(using = PageDataDeserializer.class)
    private PageData data;

    @Data
    public static class PageData {
        private Long total;
        private Long pageNum;
        private Long pageSize;
        private Long pages;
        private List<Row> list;
    }

    /** 上游无数据时会把 data 返回为字符串 "No Data."，兼容该业务响应。 */
    public static class PageDataDeserializer extends JsonDeserializer<PageData> {
        @Override
        public PageData deserialize(JsonParser parser, DeserializationContext context) throws IOException {
            JsonNode node = parser.getCodec().readTree(parser);
            if (node.isTextual()) {
                if ("No Data.".equalsIgnoreCase(node.asText().trim())) {
                    PageData empty = new PageData();
                    empty.setList(new ArrayList<Row>());
                    return empty;
                }
                throw JsonMappingException.from(parser, "费用明细接口 data 字段不是分页对象或 No Data.");
            }
            if (!node.isObject()) {
                throw JsonMappingException.from(parser, "费用明细接口 data 字段结构无效");
            }

            PageData pageData = new PageData();
            pageData.setTotal(longValue(node.get("total")));
            pageData.setPageNum(longValue(node.get("pageNum")));
            pageData.setPageSize(longValue(node.get("pageSize")));
            pageData.setPages(longValue(node.get("pages")));
            JsonNode listNode = node.get("list");
            if (listNode != null && !listNode.isNull()) {
                if (!listNode.isArray()) {
                    throw JsonMappingException.from(parser, "费用明细接口 data.list 字段结构无效");
                }
                List<Row> rows = new ArrayList<Row>(listNode.size());
                for (JsonNode rowNode : listNode) {
                    rows.add(parser.getCodec().treeToValue(rowNode, Row.class));
                }
                pageData.setList(rows);
            }
            return pageData;
        }

        private Long longValue(JsonNode node) {
            return node == null || node.isNull() ? null : node.longValue();
        }
    }

    @Data
    public static class Row {
        private String fcpdm;
        private String jtglf;
        private String zfglf;
        private String wzfglf;
        private String jtyjbc;
        private String zfyjbc;
        private String wzfyjbc;
        private String jttgf;
        private String zftgf;
        private String wzftgf;
        private String jtxzfwf;
        private String zfxzfwf;
        private String wzfxzfwf;
        private String jtxsfwf;
        private String zfxsfwf;
        private String wzfxsfwf;
    }
}
