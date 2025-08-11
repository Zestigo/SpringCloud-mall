package com.mall.item.es;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.mall.item.domain.po.ItemDoc;
import org.apache.http.HttpHost;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.common.text.Text;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.SearchHits;
import org.elasticsearch.search.fetch.subphase.highlight.HighlightBuilder;
import org.elasticsearch.search.fetch.subphase.highlight.HighlightField;
import org.elasticsearch.search.sort.SortOrder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Map;

public class ItemElasticSearchTest {

    // Elasticsearch高级客户端
    private RestHighLevelClient esClient;

    @Test
    void testSearchIndex() throws IOException {
        String index = "item";
        SearchRequest searchRequest = new SearchRequest(index);
        searchRequest.source().query(QueryBuilders.matchAllQuery());
        SearchResponse response = esClient.search(searchRequest, RequestOptions.DEFAULT);
        SearchHits hits = response.getHits();
        Assertions.assertNotNull(hits.getTotalHits());
        long value = hits.getTotalHits().value;
        System.out.println("value = " + value);
        SearchHit[] hitsHits = hits.getHits();
        for (SearchHit hitsHit : hitsHits) {
            String json = hitsHit.getSourceAsString();
            ItemDoc itemDoc = JSONUtil.toBean(json, ItemDoc.class);
            System.out.println("itemDoc = " + itemDoc);
        }

        System.out.println("response = " + response);
    }


    @Test
    void testBooleanSearchIndex() throws IOException {
        String index = "item";
        SearchRequest searchRequest = new SearchRequest(index);

        BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery()
                .must(QueryBuilders.matchQuery("name", "脱脂牛奶"))
                .filter(QueryBuilders.termQuery("brand", "德亚"))
                .filter(QueryBuilders.rangeQuery("price").lt(30000));

        searchRequest.source().query(boolQueryBuilder).sort("price", SortOrder.ASC);

        SearchResponse response = esClient.search(searchRequest, RequestOptions.DEFAULT);
        SearchHits hits = response.getHits();
        Assertions.assertNotNull(hits.getTotalHits());
        long value = hits.getTotalHits().value;
        System.out.println("value = " + value);
        SearchHit[] hitsHits = hits.getHits();
        for (SearchHit hitsHit : hitsHits) {
            String json = hitsHit.getSourceAsString();
            ItemDoc itemDoc = JSONUtil.toBean(json, ItemDoc.class);
            System.out.println("itemDoc = " + itemDoc);
        }

        System.out.println("response = " + response);
    }


    @Test
    void testPageSearchIndex() throws IOException {
        int pageNo = 1, pageSize = 3;
        int from = (pageNo - 1) * pageSize;
        String index = "item";
        SearchRequest searchRequest = new SearchRequest(index);
        searchRequest.source().from(from).size(pageSize)
                .query(QueryBuilders.matchAllQuery())
                .sort("sold", SortOrder.DESC)
                .sort("price", SortOrder.ASC);

        SearchResponse response = esClient.search(searchRequest, RequestOptions.DEFAULT);
        SearchHits hits = response.getHits();
        Assertions.assertNotNull(hits.getTotalHits());
        long value = hits.getTotalHits().value;
        System.out.println("value = " + value);
        SearchHit[] hitsHits = hits.getHits();
        for (SearchHit hitsHit : hitsHits) {
            String json = hitsHit.getSourceAsString();
            ItemDoc itemDoc = JSONUtil.toBean(json, ItemDoc.class);
            System.out.println("itemDoc = " + itemDoc);
        }

        System.out.println("response = " + response);
    }


    @Test
    void testHighlightSearchIndex() throws IOException {

        String index = "item";
        SearchRequest searchRequest = new SearchRequest(index);
        searchRequest.source()
                .query(QueryBuilders.matchQuery("name", "诺基亚手机"))
                .highlighter(new HighlightBuilder().field("name"));

        SearchResponse response = esClient.search(searchRequest, RequestOptions.DEFAULT);
        SearchHits hits = response.getHits();

        Assertions.assertNotNull(hits.getTotalHits());
        long value = hits.getTotalHits().value;
        System.out.println("value = " + value);

        SearchHit[] hitsHits = hits.getHits();
        for (SearchHit hitsHit : hitsHits) {

            String json = hitsHit.getSourceAsString();
            ItemDoc itemDoc = JSONUtil.toBean(json, ItemDoc.class);

            Map<String, HighlightField> highlightFields = hitsHit.getHighlightFields();
            if (CollUtil.isNotEmpty(highlightFields)) {
                HighlightField name = highlightFields.get("name");
                StringBuilder stringBuilder = new StringBuilder();
                if (name != null) {
                    Text[] fragments = name.getFragments();
                    for (Text fragment : fragments) {
                        stringBuilder.append(fragment);
                    }
                    itemDoc.setName(stringBuilder.toString());
                }
            }
            System.out.println("itemDoc = " + itemDoc);
        }
        System.out.println("response = " + response);
    }


    /**
     * 测试前初始化：创建Elasticsearch客户端连接
     */
    @BeforeEach
    void initEsClient() {
        // 连接本地Elasticsearch服务（IP和端口根据实际环境调整）
        esClient = new RestHighLevelClient(
                RestClient.builder(HttpHost.create("http://192.168.21.100:9200"))
        );
    }

    /**
     * 测试后清理：关闭Elasticsearch客户端连接
     */
    @AfterEach
    void closeEsClient() throws IOException {
        if (esClient != null) {
            esClient.close();
        }
    }
}