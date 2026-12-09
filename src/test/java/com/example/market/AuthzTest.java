package com.example.market;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthzTest {

    private static final int SELLER_ID = 1;
    private static final int BUYER_ID = 2;

    @Autowired private MockMvc mockMvc;
    @Autowired private ProductMapper productMapper;
    @Autowired private OrderMapper orderMapper;
    @Autowired private TokenStore tokenStore;

    private Integer productId;
    private Integer orderId;
    private String sellerToken;
    private String buyerToken;

    @BeforeEach
    void setUp() {
        Product p = new Product();
        p.setTitle("越权测试商品");
        p.setDescription("测试用");
        p.setMoney(new BigDecimal("10.00"));
        p.setPhotos("test.jpg");
        p.setCategoryId(1);
        p.setStatus(1);
        p.setSellerId(SELLER_ID);
        productMapper.insert(p);
        productId = p.getId();

        Order o = new Order();
        o.setBuyerId(BUYER_ID);
        o.setProductId(productId);
        o.setMoney(p.getMoney());
        o.setCreatedAt(LocalDateTime.now());
        orderMapper.insert(o);
        orderId = o.getId();

        sellerToken = tokenStore.issue(SELLER_ID);
        buyerToken = tokenStore.issue(BUYER_ID);
    }

    private String productBody(String title) {
        return "{\"title\":\"" + title + "\",\"description\":\"测试用\",\"money\":20.00,"
                + "\"photos\":\"test.jpg\",\"categoryId\":1}";
    }

    @Test
    @DisplayName("改别人的商品：返回 404，而且商品一个字都没变")
    void 改别人的商品返回404() throws Exception {
        mockMvc.perform(put("/products/" + productId)
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productBody("被篡改")))
                .andExpect(status().isNotFound());

        assertEquals("越权测试商品", productMapper.findById(productId).getTitle());
    }

    @Test
    @DisplayName("删别人的商品：返回 404，而且商品还在")
    void 删别人的商品返回404() throws Exception {
        mockMvc.perform(delete("/products/" + productId)
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isNotFound());

        assertNotNull(productMapper.findById(productId));
    }

    @Test
    @DisplayName("改自己的商品：成功，标题真的变了")
    void 改自己的商品成功() throws Exception {
        mockMvc.perform(put("/products/" + productId)
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productBody("新标题")))
                .andExpect(status().isOk());

        assertEquals("新标题", productMapper.findById(productId).getTitle());
    }

    @Test
    @DisplayName("查别人的订单：返回 404")
    void 查别人的订单返回404() throws Exception {
        mockMvc.perform(get("/orders/" + orderId)
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("查自己的订单：200，拿到的就是这一单")
    void 查自己的订单能拿到() throws Exception {
        mockMvc.perform(get("/orders/" + orderId)
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(orderId));
    }

    @Test
    @DisplayName("买自己的商品：400 不能购买自己的商品")
    void 不能买自己的商品() throws Exception {
        mockMvc.perform(post("/orders")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + productId + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("不能购买自己的商品"));
    }
}