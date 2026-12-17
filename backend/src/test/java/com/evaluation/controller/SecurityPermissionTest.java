package com.evaluation.controller;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.evaluation.entity.User;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.UserMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Permission tests through the REAL security chain (JwtAuthFilter +
 * @PreAuthorize + GlobalExceptionHandler) - only the mappers are mocked,
 * so no database is needed. Proves the engineering rule "check permissions
 * on the backend for every endpoint; hiding a button is not security".
 */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityPermissionTest {

    private static final String SEED_HASH =
            "$2a$10$qzY9PIVEXv5yqN0PKfdfROWbpdFL3VdBk5yxmR8VvF5xLpbt.0OW.";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserMapper userMapper;

    @MockitoBean
    private ClassMapper classMapper;

    private User user(String username, String role) {
        User u = new User();
        u.setId(1L);
        u.setUsername(username);
        u.setPasswordHash(SEED_HASH);
        u.setRealName("Test User");
        u.setRole(role);
        u.setEnabled(true);
        u.setClassId(1L);
        return u;
    }

    /** Real login through AuthService (mocked mapper only). */
    private String login(String username, String role) throws Exception {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(username, role));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("token").asText();
    }

    @Test
    void admin_canListUsers() throws Exception {
        String token = login("admin", "ADMIN");
        when(userMapper.selectList(any(Wrapper.class))).thenReturn(List.of());

        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    @Test
    void student_cannotListUsers() throws Exception {
        String token = login("stu1", "STUDENT");

        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void student_cannotCreateMajor() throws Exception {
        String token = login("stu1", "STUDENT");

        mockMvc.perform(post("/api/majors")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hack\",\"code\":\"HK\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void classRep_cannotSeeSecondReviewQueue() throws Exception {
        String token = login("rep1", "CLASS_REP");

        mockMvc.perform(get("/api/reviews/second").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void anonymous_gets401Envelope() throws Exception {
        mockMvc.perform(get("/api/majors"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }
}
