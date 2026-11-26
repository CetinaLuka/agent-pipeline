package si.podjetje.potninalogi.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record NapakaDto(String sporocilo, Map<String, String> napake) {
}
