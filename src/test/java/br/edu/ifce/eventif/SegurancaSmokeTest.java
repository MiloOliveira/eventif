package br.edu.ifce.eventif;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SegurancaSmokeTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void homeEhPublica() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk());
    }

    @Test
    void adminSemAutenticacaoRedirecionaParaLogin() throws Exception {
        mockMvc.perform(get("/admin/x"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void organizadorSemAutenticacaoRedirecionaParaLogin() throws Exception {
        mockMvc.perform(get("/organizador/x"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "admin@eventif.local", roles = "ADMIN")
    void adminComRoleAdminPassaPelaAutorizacao() throws Exception {
        mockMvc.perform(get("/admin/x"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "p@x", roles = "PARTICIPANTE")
    void adminComRoleParticipanteRecebe403() throws Exception {
        mockMvc.perform(get("/admin/x"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "a@x", roles = "ADMIN")
    void organizadorComRoleAdminRecebe403() throws Exception {
        mockMvc.perform(get("/organizador/x"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "o@x", roles = "ORGANIZADOR")
    void organizadorComRoleOrganizadorPassaPelaAutorizacao() throws Exception {
        mockMvc.perform(get("/organizador/x"))
                .andExpect(status().isNotFound());
    }
}