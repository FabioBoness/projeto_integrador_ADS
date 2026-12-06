import com.unoesc.analisecredito.service.FormatUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Teste unitário 1: valida formatação brasileira (BRL, porcentagens, datas)
 * e conversão de valores monetários informados nos formulários do sistema.
 */
class FormatUtilsUnitTest {

    private final FormatUtils fmt = new FormatUtils();

    @Test
    @DisplayName("Deve formatar valores monetários e decimais no padrão brasileiro (pt-BR)")
    void deveFormatarMoedaEDecimalPtBr() {
        assertThat(fmt.moeda(new BigDecimal("125000.50"))).isEqualTo("125.000,50");
        assertThat(fmt.moeda(null)).isEqualTo("0,00");
        assertThat(fmt.num(new BigDecimal("13.15"), 2)).isEqualTo("13,15");
        assertThat(fmt.data(LocalDate.of(2026, 12, 6))).isEqualTo("06/12/2026");
    }

    @Test
    @DisplayName("Deve converter corretamente strings monetárias com R$, pontos e vírgulas em BigDecimal")
    void deveFazerParseDeMoedaEPercentual() {
        assertThat(FormatUtils.parseDecimal("R$ 100.000,75", BigDecimal.ZERO))
            .isEqualByComparingTo("100000.75");
        assertThat(FormatUtils.parseDecimal("1,85%", BigDecimal.ZERO))
            .isEqualByComparingTo("1.85");
        assertThat(FormatUtils.parseDecimal("valor-invalido", new BigDecimal("10.00")))
            .isEqualByComparingTo("10.00");
        assertThat(FormatUtils.parseInt("36", 12)).isEqualTo(36);
        assertThat(FormatUtils.parseInt("abc", 12)).isEqualTo(12);
    }
}
