package com.example.market;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProductPageTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ProductMapper productMapper;
    @Autowired private TokenStore tokenStore;

    private String token;

    @BeforeEach
    void setUp() {
        token = tokenStore.issue(1);
        for (int i = 1; i <= 15; i++) {
            Product p = new Product();
            p.setTitle("分页测试商品" + i);
            p.setDescription("测试用");
            p.setMoney(new BigDecimal("1.00"));
            p.setPhotos("test.jpg");
            p.setCategoryId(1);
            p.setStatus(1);
            p.setSellerId(1);
            productMapper.insert(p);
        }
    }

    @Test
    @DisplayName("默认参数：第 1 页、每页 10 条，total 等于库里上架商品总数")
    void 默认参数() throws Exception {
        mockMvc.perform(get("/products").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.items.length()").value(10))
                .andExpect(jsonPath("$.total").value((int) productMapper.countAll()));
    }

    @Test
    @DisplayName("第 1 页和第 2 页拿到的商品不重复")
    void 两页不重复() throws Exception {
        MvcResult r1 = mockMvc.perform(get("/products?page=1&size=5")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();
        MvcResult r2 = mockMvc.perform(get("/products?page=2&size=5")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();

        ObjectMapper mapper = new ObjectMapper();
        JsonNode items1 = mapper.readTree(r1.getResponse().getContentAsString()).get("items");
        JsonNode items2 = mapper.readTree(r2.getResponse().getContentAsString()).get("items");

        assertEquals(5, items1.size());
        assertEquals(5, items2.size());
        assertNotEquals(items1.get(0).get("id").asInt(), items2.get(0).get("id").asInt());
        assertTrue(items1.get(4).get("id").asInt() > items2.get(0).get("id").asInt());
    }

    @Test
    @DisplayName("size=9999 被压到上限 100")
    void size超大被压到100() throws Exception {
        mockMvc.perform(get("/products?size=9999").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    @DisplayName("page=0 被纠正成第 1 页")
    void page过小被纠正成1() throws Exception {
        mockMvc.perform(get("/products?page=0").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1));
    }

    @Test
    @DisplayName("超出最后一页：items 为空但 total 不变")
    void 超出最后一页返回空列表() throws Exception {
        mockMvc.perform(get("/products?page=999").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(999))
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.total").value((int) productMapper.countAll()));
    }
}