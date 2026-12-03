package si.podjetje.potninalogi.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ZavrnitevPovracilaDto(
        @NotBlank(message = "Razlog vračila je obvezen.")
        @Size(max = 1000, message = "Razlog vračila je lahko dolg največ 1000 znakov.")
        String razlog
) {
}
