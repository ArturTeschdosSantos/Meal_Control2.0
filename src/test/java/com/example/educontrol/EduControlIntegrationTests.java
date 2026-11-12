package com.example.educontrol;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class EduControlIntegrationTests {
    @Autowired MockMvc mvc;

    @ParameterizedTest
    @ValueSource(strings = {"admin", "professor", "merendeira"})
    void demoUsersCanLogInAndOpenDashboard(String username) throws Exception {
        MockHttpSession session = login(username);
        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value(username));
        mvc.perform(get("/api/dashboard").session(session)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/alunos", "/presenca", "/alimentacao", "/refeicao-rapida",
            "/relatorios", "/exportar", "/admin/usuarios", "/configuracoes"})
    void pageRoutesSupportDirectAccessAndRefresh(String route) throws Exception {
        mvc.perform(get(route)).andExpect(status().isOk()).andExpect(forwardedUrl("/index.html"));
    }

    @Test
    void attendanceCanBeSavedAgainAndUsedForMeals() throws Exception {
        MockHttpSession session = login("admin");
        String date = "2026-11-10";
        String studentId = "40000000-0000-0000-0000-000000000001";
        String body = """
                {"classroom":"A1","date":"%s","records":[
                  {"studentId":"%s","status":"AUSENTE","observation":""}]}
                """.formatted(date, studentId);
        mvc.perform(put("/api/attendance").session(session)
                .header("X-CSRF-TOKEN", session.getAttribute("csrfToken"))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
        mvc.perform(put("/api/attendance").session(session)
                .header("X-CSRF-TOKEN", session.getAttribute("csrfToken"))
                .contentType(MediaType.APPLICATION_JSON).content(body.replace("AUSENTE", "PRESENTE")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/attendance").session(session).param("classroom", "A1").param("date", date))
                .andExpect(status().isOk()).andExpect(jsonPath("$.students[0].status").value("PRESENTE"));
        mvc.perform(post("/api/meals").session(session)
                .header("X-CSRF-TOKEN", session.getAttribute("csrfToken"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"studentId":"%s","date":"%s","type":"ALMOCO"}
                        """.formatted(studentId, date)))
                .andExpect(status().isCreated());
    }

    @Test
    void studentFormCanCreateAndUpdateWithoutAnActiveField() throws Exception {
        MockHttpSession session = login("admin");
        String body = """
                {"name":"Aluno de teste","registration":"TEST-API","classroom":"B1",
                 "turn":"MORNING","birthDate":"","guardian":"","contactPhone":"","foodRestrictions":""}
                """;
        String response = mvc.perform(post("/api/students").session(session)
                .header("X-CSRF-TOKEN", session.getAttribute("csrfToken"))
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.active").value(true))
                .andReturn().getResponse().getContentAsString();
        String id = tools.jackson.databind.json.JsonMapper.builder().build().readTree(response).get("id").asString();
        mvc.perform(put("/api/students/{id}", id).session(session)
                .header("X-CSRF-TOKEN", session.getAttribute("csrfToken"))
                .contentType(MediaType.APPLICATION_JSON).content(body.replace("MORNING", "AFTERNOON")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.turn").value("AFTERNOON"));
    }

    @Test
    void apiStillRequiresAuthenticationAndCsrf() throws Exception {
        mvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/students").session(login("admin"))
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    private MockHttpSession login(String username) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"username":"%s","password":"EduControl@2026"}
                        """.formatted(username)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.csrfToken").isNotEmpty())
                .andReturn().getRequest().getSession(false);
    }
}
