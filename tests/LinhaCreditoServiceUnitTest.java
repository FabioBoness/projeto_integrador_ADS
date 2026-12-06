import com.unoesc.analisecredito.domain.entity.LinhaCredito;
import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import com.unoesc.analisecredito.dto.LinhaCreditoRequestDTO;
import com.unoesc.analisecredito.exception.BusinessRuleException;
import com.unoesc.analisecredito.repository.LinhaCreditoRepository;
import com.unoesc.analisecredito.repository.PropostaCreditoRepository;
import com.unoesc.analisecredito.service.LinhaCreditoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Teste unitário 2: valida as regras de negócio de cadastro e exclusão
 * de linhas de crédito em {@link LinhaCreditoService}.
 */
@ExtendWith(MockitoExtension.class)
class LinhaCreditoServiceUnitTest {

    @Mock
    private LinhaCreditoRepository linhaCreditoRepository;

    @Mock
    private PropostaCreditoRepository propostaCreditoRepository;

    @InjectMocks
    private LinhaCreditoService linhaCreditoService;

    @Test
    @DisplayName("Deve impedir criação de linha quando a taxa mínima for maior que a taxa máxima")
    void deveImpedirTaxaMinimaMaiorQueMaxima() {
        LinhaCreditoRequestDTO dto = new LinhaCreditoRequestDTO(
            "Crédito Teste",
            "Empresarial",
            "Descrição de teste",
            new BigDecimal("4.50"),
            new BigDecimal("2.00"),
            6,
            48,
            new BigDecimal("5000.00"),
            new BigDecimal("100000.00"),
            500,
            new BigDecimal("35.00"),
            SistemaAmortizacao.PRICE,
            true
        );

        assertThatThrownBy(() -> linhaCreditoService.criar(dto))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("taxa de juros mínima não pode ser maior");
    }

    @Test
    @DisplayName("Deve impedir exclusão de linha de crédito que possua propostas vinculadas")
    void deveImpedirExclusaoDeLinhaComPropostas() {
        LinhaCredito linha = new LinhaCredito();
        linha.setId(5L);
        linha.setNome("Capital de Giro");

        when(linhaCreditoRepository.findById(5L)).thenReturn(Optional.of(linha));
        when(propostaCreditoRepository.existsByLinhaCreditoId(5L)).thenReturn(true);

        assertThatThrownBy(() -> linhaCreditoService.excluir(5L))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("existem propostas vinculadas");
    }
}
