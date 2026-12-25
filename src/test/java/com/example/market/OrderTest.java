package com.example.market;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderTest {

    private static final int SELLER_ID = 1;
    private static final int BUYER_ID = 2;
    private static final int OTHER_BUYER_ID = 3;

    @Autowired private MockMvc mockMvc;
    @Autowired private ProductMapper productMapper;
    @Autowired private OrderMapper orderMapper;
    @Autowired private TokenStore tokenStore;
    @Autowired private JdbcTemplate jdbcTemplate;

    private Integer productId;
    private String buyerToken;

    @BeforeEach
    void setUp() {
        Product p = new Product();
        p.setTitle("订单测试商品");
        p.setDescription("测试用");
        p.setMoney(new BigDecimal("88.50"));
        p.setPhotos("test.jpg");
        p.setCategoryId(1);
        p.setStatus(1);
        p.setSellerId(SELLER_ID);
        productMapper.insert(p);
        productId = p.getId();
        buyerToken = tokenStore.issue(BUYER_ID);
    }

    @Test
    @DisplayName("下单成功：金额按商品价、买家按令牌，商品变已售")
    void 下单成功() throws Exception {
        MvcResult result = mockMvc.perform(post("/orders")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + productId
                                + ",\"money\":0.01,\"buyerId\":" + SELLER_ID + "}"))
                .andExpect(status().isOk())
                .andReturn();

        Integer orderId = Integer.valueOf(result.getResponse().getContentAsString().trim());

        assertEquals(0, productMapper.findById(productId).getStatus());

        OrderDetail detail = orderMapper.findDetailById(orderId, BUYER_ID);
        assertNotNull(detail);
        assertEquals(new BigDecimal("88.50"), detail.getMoney());
        assertEquals("订单测试商品", detail.getTitle());
    }

    @Test
    @DisplayName("已售出再买：400 商品已售出，订单表只有一条")
    void 已售出再买被拒() throws Exception {
        mockMvc.perform(post("/orders")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + productId + "}"))
                .andExpect(status().isOk());

        String otherToken = tokenStore.issue(OTHER_BUYER_ID);
        mockMvc.perform(post("/orders")
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + productId + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("商品已售出"));

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM t_order WHERE product_id = ?", Integer.class, productId);
        assertEquals(1, count);
    }

    @Test
    @DisplayName("买不存在的商品：400 商品不存在")
    void 商品不存在被拒() throws Exception {
        mockMvc.perform(post("/orders")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":999999}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("商品不存在"));
    }

    @Test
    @DisplayName("缺 productId：400 商品不能为空")
    void 缺productId被拒() throws Exception {
        mockMvc.perform(post("/orders")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("商品不能为空"));
    }

    @Test
    @DisplayName("我的订单列表：刚下的单排在最前面")
    void 订单列表能看到新订单() throws Exception {
        MvcResult result = mockMvc.perform(post("/orders")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + productId + "}"))
                .andExpect(status().isOk())
                .andReturn();
        Integer orderId = Integer.valueOf(result.getResponse().getContentAsString().trim());

        Integer expectedCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM t_order WHERE buyer_id = ?", Integer.class, BUYER_ID);

        mockMvc.perform(get("/orders").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(expectedCount))
                .andExpect(jsonPath("$[0].orderId").value(orderId));
    }
}