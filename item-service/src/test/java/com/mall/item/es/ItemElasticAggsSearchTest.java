package com.mall.item.es;

import org.apache.http.HttpHost;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.aggregations.metrics.Stats;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

public class ItemElasticAggsSearchTest {

    // Elasticsearch高级客户端
    private RestHighLevelClient esClient;

    @Test
    void testProductStatistics() throws IOException {
        // 定义Elasticsearch索引名称
        String indexName = "item";

        // 创建搜索请求，指定操作的索引
        SearchRequest searchRequest = new SearchRequest(indexName);

        // 定义各聚合操作的名称（用于后续获取聚合结果）
        String brandAggregationName = "brand_agg";       // 品牌聚合名称
        String categoryAggregationName = "category_agg"; // 分类聚合名称
        String priceStatsAggregationName = "price_stats";// 价格统计聚合名称

        // 构建搜索源，配置聚合条件
        searchRequest.source()
                // 可选：添加过滤条件，例如只统计"手机"分类的数据
                // .query(QueryBuilders.boolQuery()
                //     .filter(QueryBuilders.termQuery("category", "手机")))

                // 1. 品牌聚合：按brand字段分组，取前20个品牌
                .aggregation(AggregationBuilders.terms(brandAggregationName)
                        .field("brand")
                        .size(20))

                // 2. 分类聚合：按category字段分组，取前20个分类
                .aggregation(AggregationBuilders.terms(categoryAggregationName)
                        .field("category")
                        .size(20))

                // 3. 价格统计聚合：计算price字段的统计数据（计数、最大/小值等）
                .aggregation(AggregationBuilders.stats(priceStatsAggregationName)
                        .field("price"))

                // 设置返回文档数量为0（只需要聚合结果，不需要原始数据）
                .size(0);

        // 执行搜索请求，获取响应结果
        SearchResponse searchResponse = esClient.search(searchRequest, RequestOptions.DEFAULT);

        // 处理品牌聚合结果
        System.out.println("=== 品牌统计结果 ===");
        Terms brandAggregation = searchResponse.getAggregations().get(brandAggregationName);
        List<? extends Terms.Bucket> brandBuckets = brandAggregation.getBuckets();
        brandBuckets.forEach(bucket -> {
            System.out.println("品牌名称: " + bucket.getKeyAsString());
            System.out.println("商品数量: " + bucket.getDocCount() + "\n");
        });

        // 处理分类聚合结果
        System.out.println("=== 分类统计结果 ===");
        Terms categoryAggregation = searchResponse.getAggregations().get(categoryAggregationName);
        List<? extends Terms.Bucket> categoryBuckets = categoryAggregation.getBuckets();
        categoryBuckets.forEach(bucket -> {
            System.out.println("分类名称: " + bucket.getKeyAsString());
            System.out.println("商品数量: " + bucket.getDocCount() + "\n");
        });

        // 处理价格统计结果
        System.out.println("=== 价格统计结果 ===");
        Stats priceStats = searchResponse.getAggregations().get(priceStatsAggregationName);
        System.out.println("统计商品总数: " + priceStats.getCount());
        System.out.println("最低价格: " + priceStats.getMin());
        System.out.println("最高价格: " + priceStats.getMax());
        System.out.println("平均价格: " + priceStats.getAvg());
        System.out.println("价格总和: " + priceStats.getSum());
    }

    @Test
    void testProductPriceStatistics() throws IOException {
        // 目标索引：商品信息索引
        String targetIndex = "item";
        // 过滤条件：仅统计"手机"品类
        String targetCategory = "手机";
        // 价格字段名
        String priceField = "price";

        // 1. 构建搜索请求（针对商品索引）
        SearchRequest searchRequest = new SearchRequest(targetIndex);

        // 2. 定义聚合名称（用于后续结果提取）
        String brandAggName = "brand_agg";                  // 品牌分组聚合
        String brandPriceStatsAggName = "brand_price_stats";// 品牌内价格统计子聚合
        String totalPriceStatsAggName = "price_stats";      // 整体价格统计聚合

        // 3. 配置搜索源（查询条件+聚合规则）
        searchRequest.source()
                // 查询条件：过滤出手机品类商品
                .query(QueryBuilders.boolQuery()
                        .filter(QueryBuilders.termQuery("category", targetCategory)))
                // 聚合1：按品牌分组，并统计每组价格信息
                .aggregation(AggregationBuilders.terms(brandAggName)
                        .field("brand")    // 按品牌字段分组
                        .size(20)          // 最多返回20个品牌
                        // 子聚合：计算该品牌下的价格统计（ min/max/avg/sum ）
                        .subAggregation(AggregationBuilders.stats(brandPriceStatsAggName)
                                .field(priceField)))
                // 聚合2：统计所有手机商品的整体价格信息
                .aggregation(AggregationBuilders.stats(totalPriceStatsAggName)
                        .field(priceField))
                .size(0); // 无需返回原始文档，仅需聚合结果

        // 4. 执行搜索请求
        SearchResponse searchResponse = esClient.search(searchRequest, RequestOptions.DEFAULT);

        // 5. 解析并打印聚合结果
        // 5.1 品牌分组价格统计
        System.out.println("=== 各品牌手机价格统计 ===");
        Terms brandAggregation = searchResponse.getAggregations().get(brandAggName);

        for (Terms.Bucket brandBucket : brandAggregation.getBuckets()) {
            String brandName = brandBucket.getKeyAsString(); // 品牌名称
            long productCount = brandBucket.getDocCount();   // 该品牌商品数量

            // 获取该品牌的价格统计数据
            Stats brandPriceStats = brandBucket.getAggregations().get(brandPriceStatsAggName);

            // 打印品牌级统计信息
            System.out.println("品牌: " + brandName);
            System.out.println("商品数量: " + productCount);
            System.out.println("价格详情:");
            System.out.println("  最低价: " + brandPriceStats.getMin());
            System.out.println("  最高价: " + brandPriceStats.getMax());
            System.out.println("  平均价: " + String.format("%.2f", brandPriceStats.getAvg()));
            System.out.println("  总价和: " + brandPriceStats.getSum());
            System.out.println("------------------------");
        }

        // 5.2 整体价格统计
        System.out.println("=== 全品类手机价格总统计 ===");
        Stats totalPriceStats = searchResponse.getAggregations().get(totalPriceStatsAggName);
        System.out.println("统计商品总数: " + totalPriceStats.getCount());
        System.out.println("最低价: " + totalPriceStats.getMin());
        System.out.println("最高价: " + totalPriceStats.getMax());
        System.out.println("平均价: " + totalPriceStats.getAvg());
        System.out.println("总价和: " + totalPriceStats.getSum());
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
