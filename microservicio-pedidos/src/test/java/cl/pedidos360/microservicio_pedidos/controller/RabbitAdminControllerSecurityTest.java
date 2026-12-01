package cl.pedidos360.microservicio_pedidos.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import cl.pedidos360.microservicio_pedidos.service.RabbitAdminService;

/**
 * Verifica que la administración de RabbitMQ esté restringida a ADMIN
 * y que se puedan eliminar colas y exchanges.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RabbitAdminControllerSecurityTest.TestSecurityConfig.class)
class RabbitAdminControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RabbitAdminService rabbitAdminService;

    @TestConfiguration
    static class TestSecurityConfig {
        @Bean
        @org.springframework.context.annotation.Primary
        public JwtDecoder jwtDecoder() {
            return token -> null;
        }
    }

    @Test
    @DisplayName("Sin token: 401 al crear una cola")
    void crearCola_SinToken_Retorna401() throws Exception {
        mockMvc.perform(post("/api/rabbitmq/admin/queues")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"cola.test\",\"durable\":true}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Rol USER: 403 al crear una cola")
    void crearCola_ComoUser_Retorna403() throws Exception {
        mockMvc.perform(post("/api/rabbitmq/admin/queues")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"cola.test\",\"durable\":true}"))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Rol USER: 403 al eliminar un exchange")
    void eliminarExchange_ComoUser_Retorna403() throws Exception {
        mockMvc.perform(delete("/api/rabbitmq/admin/exchanges/ex.test")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Rol ADMIN: 200 al eliminar un exchange existente")
    void eliminarExchange_ComoAdmin_Retorna200() throws Exception {
        when(rabbitAdminService.deleteExchange("ex.test")).thenReturn(true);

        mockMvc.perform(delete("/api/rabbitmq/admin/exchanges/ex.test")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.exchange").value("ex.test"));

        verify(rabbitAdminService).deleteExchange("ex.test");
    }

    @Test
    @DisplayName("Rol ADMIN: 404 al eliminar un exchange inexistente")
    void eliminarExchange_Inexistente_Retorna404() throws Exception {
        when(rabbitAdminService.deleteExchange("no.existe")).thenReturn(false);

        mockMvc.perform(delete("/api/rabbitmq/admin/exchanges/no.existe")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Rol ADMIN: 400 al intentar eliminar un exchange interno amq.*")
    void eliminarExchange_Interno_Retorna400() throws Exception {
        mockMvc.perform(delete("/api/rabbitmq/admin/exchanges/amq.direct")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
            .andExpect(status().isBadRequest());
    }
}
