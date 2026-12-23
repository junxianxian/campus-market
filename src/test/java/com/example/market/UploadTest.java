package com.example.market;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UploadTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private TokenStore tokenStore;
    @Value("${app.upload-dir}") private String uploadDir;

    @Test
    @DisplayName("上传 png：返回 /uploads/xxx.png，磁盘有文件，不带令牌也能看")
    void 上传成功且能访问() throws Exception {
        String token = tokenStore.issue(1);
        MockMultipartFile file = new MockMultipartFile(
                "file", "my photo.PNG", "image/png", new byte[]{1, 2, 3});

        MvcResult result = mockMvc.perform(multipart("/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").isNotEmpty())
                .andReturn();

        String url = new ObjectMapper()
                .readTree(result.getResponse().getContentAsString())
                .get("url").asText();

        assertTrue(url.startsWith("/uploads/"));
        assertTrue(url.endsWith(".png"));
        assertFalse(url.contains("my photo"));

        String fileName = url.substring("/uploads/".length());
        Path saved = Path.of(uploadDir, fileName);
        try {
            assertTrue(Files.exists(saved));
            mockMvc.perform(get(url)).andExpect(status().isOk());
        } finally {
            Files.deleteIfExists(saved);
        }
    }

    @Test
    @DisplayName("上传 .exe：400 拒绝")
    void 非图片被拒绝() throws Exception {
        String token = tokenStore.issue(1);
        MockMultipartFile file = new MockMultipartFile(
                "file", "virus.exe", "application/octet-stream", new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("空文件：400 拒绝")
    void 空文件被拒绝() throws Exception {
        String token = tokenStore.issue(1);
        MockMultipartFile file = new MockMultipartFile(
                "file", "empty.png", "image/png", new byte[0]);

        mockMvc.perform(multipart("/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("不带令牌上传：401")
    void 上传需要令牌() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "a.png", "image/png", new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/upload").file(file))
                .andExpect(status().isUnauthorized());
    }
}