package com.mall.item.es;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.item.domain.po.Item;
import com.mall.item.domain.po.ItemDoc;
import com.mall.item.service.IItemService;
import org.apache.http.HttpHost;
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.delete.DeleteRequest;
import org.elasticsearch.action.get.GetRequest;
import org.elasticsearch.action.get.GetResponse;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.update.UpdateRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.xcontent.XContentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.util.List;

/**
 * 商品Elasticsearch文档操作测试类
 * 用于测试商品文档在Elasticsearch中的新增、查询、更新和删除操作
 */
@SpringBootTest(properties = "spring.profiles.active=local")
public class ItemElasticDocTest {

    // Elasticsearch高级客户端
    private RestHighLevelClient esClient;

    // 商品服务接口，用于获取商品数据
    @Autowired
    private IItemService itemService;

    /**
     * 测试新增或全量更新商品文档到Elasticsearch
     * 若文档ID已存在则执行全量更新，否则执行新增
     */
    @Test
    void testIndexDocument() throws IOException {
        // 测试用商品ID
        long itemId = 2147532L;

        // 从数据库获取商品原始数据
        Item item = itemService.getById(itemId);

        // 转换为Elasticsearch文档对象
        ItemDoc itemDoc = BeanUtil.copyProperties(item, ItemDoc.class);

        // 构建索引请求（指定索引名称和文档ID）
        IndexRequest indexRequest = new IndexRequest("item").id(String.valueOf(itemId));

        // 测试：修改价格字段（模拟全量更新场景）
        itemDoc.setPrice(30000);

        // 设置文档内容（JSON格式）并发送请求
        indexRequest.source(JSONUtil.toJsonStr(itemDoc), XContentType.JSON);
        esClient.index(indexRequest, RequestOptions.DEFAULT);
    }


    @Test
    void testBulkDocument() throws IOException {
        // 测试用商品ID
        int pageNo = 1, pageSize = 500;
        String index = "item";
        while (true) {
            BulkRequest bulkRequest = new BulkRequest();
            Page<Item> itemPage = itemService.lambdaQuery()
                    .eq(Item::getStatus, 1)
                    .page(Page.of(pageNo, pageSize));

            List<Item> items = itemPage.getRecords();
            if (CollUtil.isEmpty(items)) {
                return;
            }

            items.forEach(
                    item -> {
                        IndexRequest indexRequest = new IndexRequest(index).id(String.valueOf(item.getId()))
                                .source(JSONUtil.toJsonStr(BeanUtil.copyProperties(item, ItemDoc.class)), XContentType.JSON);
                        bulkRequest.add(indexRequest);
                    }
            );
            esClient.bulk(bulkRequest, RequestOptions.DEFAULT);
            pageNo++;
        }
    }

    @Test
    void testBulkDeleteDocument() throws IOException {
        // 测试用商品ID
        int pageNo = 1, pageSize = 500;
        String index = "item";
        while (true) {
            BulkRequest bulkRequest = new BulkRequest();
            Page<Item> itemPage = itemService.lambdaQuery()
                    .eq(Item::getStatus, 1)
                    // Page<Item>里的每个Item对象只有id字段会有值，其他字段不会被查询（通常为null），减少了数据传输量。
                    .select(Item::getId)
                    .page(Page.of(pageNo, pageSize));

            List<Item> items = itemPage.getRecords();
            if (CollUtil.isEmpty(items)) {
                return;
            }

            System.out.println(items);
            items.forEach(
                    item -> {
                        DeleteRequest deleteRequest = new DeleteRequest(index).id(String.valueOf(item.getId()));
                        bulkRequest.add(deleteRequest);
                    }
            );

            esClient.bulk(bulkRequest, RequestOptions.DEFAULT);
            pageNo++;
        }
    }

    /**
     * 测试从Elasticsearch删除商品文档
     */
    @Test
    void testDeleteDocument() throws IOException {
        // 要删除的商品文档ID
        long itemId = 2147532L;

        // 构建删除请求
        DeleteRequest deleteRequest = new DeleteRequest("item").id(String.valueOf(itemId));

        // 执行删除操作
        esClient.delete(deleteRequest, RequestOptions.DEFAULT);
    }

    /**
     * 测试从Elasticsearch查询商品文档
     */
    @Test
    void testGetDocument() throws IOException {
        // 要查询的商品文档ID
        long itemId = 2147532L;

        // 构建查询请求
        GetRequest getRequest = new GetRequest("item").id(String.valueOf(itemId));

        // 执行查询操作
        GetResponse response = esClient.get(getRequest, RequestOptions.DEFAULT);

        // 解析查询结果并转换为ItemDoc对象
        String jsonData = response.getSourceAsString();
        ItemDoc itemDoc = JSONUtil.toBean(jsonData, ItemDoc.class);

        // 打印查询结果
        System.out.println("查询到的商品文档: " + itemDoc);
    }

    /**
     * 测试局部更新Elasticsearch中的商品文档
     * 仅更新指定字段，不影响其他字段
     */
    @Test
    void testUpdateDocument() throws IOException {
        // 要更新的商品文档ID
        long itemId = 2147532L;

        // 构建更新请求
        UpdateRequest updateRequest = new UpdateRequest("item", String.valueOf(itemId));

        // 设置要更新的字段（价格和销量）
        updateRequest.doc("price", 40000, "sold", 10);

        // 执行更新操作
        esClient.update(updateRequest, RequestOptions.DEFAULT);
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