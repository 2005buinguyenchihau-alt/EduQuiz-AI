package com.exam.aiquiz;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import javax.sql.DataSource;
import java.sql.Connection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AiQuizApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DataSource dataSource;

    @Test
    @DisplayName("Kiểm tra nạp ApplicationContext thành công")
    void contextLoads() {
        assertThat(mockMvc).isNotNull();
        assertThat(dataSource).isNotNull();
    }

    @Autowired
    private org.springframework.core.env.Environment environment;

    @Test
    @DisplayName("Kiểm tra kết nối DataSource theo profile đang kích hoạt (H2 hoặc MySQL)")
    void testDatabaseConnection() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            assertThat(connection).isNotNull();
            assertThat(connection.isValid(2)).isTrue();
            String productName = connection.getMetaData().getDatabaseProductName();
            boolean isMysqlProfile = java.util.Arrays.asList(environment.getActiveProfiles()).contains("mysql");
            if (isMysqlProfile) {
                assertThat(productName).containsIgnoringCase("MySQL");
                assertThat(connection.getCatalog()).isEqualTo("aiquiz_db");
            } else {
                assertThat(productName).containsIgnoringCase("H2");
            }
        }
    }

    @Test
    @DisplayName("Kiểm tra truy cập trang chủ / trả về HTTP 200 và chứa thông tin hệ thống")
    void testHomePageLoads() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(model().attributeExists("appName"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("EduQuiz AI")));
    }
}
