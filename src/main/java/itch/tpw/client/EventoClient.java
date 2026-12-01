package itch.tpw.client;

import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import itch.tpw.dto.EventoResponseDto;

@Component
public class EventoClient {

    private final WebClient webClient;

    public EventoClient(WebClient.Builder builder) {
        this.webClient = builder.baseUrl("http://ms-eventos").build();
    }

    public EventoResponseDto obtenerEvento(Long eventoId, String token) {
        try {
            System.out.println(">>> Consultando ms-eventos por Eureka para evento ID: " + eventoId);

            var request = webClient.get()
                    .uri("/api/v1/eventos/{id}", eventoId);

            if (token != null && !token.isBlank()) {
                String headerAuth = token.startsWith("Bearer ") ? token : "Bearer " + token;
                request.header("Authorization", headerAuth);
            }

            return request.retrieve()
                    .bodyToMono(EventoResponseDto.class)
                    .block();
        } catch (Exception e) {
            System.err.println(">>> Error al consultar ms-eventos para ID " + eventoId + ": " + e.getMessage());
            return null;
        }
    }
}