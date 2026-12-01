package itch.tpw.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class EventoResponseDto {
    private Long id;
    
    @JsonProperty("titulo")
    private String titulo;
    
    private String descripcion;
}