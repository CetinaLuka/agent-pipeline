package si.podjetje.potninalogi.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PorociloDto(
        @NotNull(message = "Dejanski čas odhoda je obvezen.")
        LocalDateTime dejanskiOdhod,

        @NotNull(message = "Dejanski čas vrnitve je obvezen.")
        LocalDateTime dejanskaVrnitev,

        @NotNull(message = "Znesek stroškov je obvezen.")
        @DecimalMin(value = "0", inclusive = false, message = "Znesek stroškov mora biti večji od 0 EUR.")
        @Digits(integer = 10, fraction = 2, message = "Znesek stroškov ima lahko največ 2 decimalki.")
        BigDecimal znesekStroskov,

        @NotBlank(message = "Poročilo je obvezno.")
        @Size(max = 5000, message = "Poročilo je lahko dolgo največ 5000 znakov.")
        String porocilo
) {
    @AssertTrue(message = "Dejanski čas vrnitve ne sme biti pred dejanskim časom odhoda.")
    public boolean isDejanskaVrnitevVeljavna() {
        return dejanskiOdhod == null || dejanskaVrnitev == null || !dejanskaVrnitev.isBefore(dejanskiOdhod);
    }
}
