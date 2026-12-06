import com.unoesc.analisecredito.domain.entity.Agencia;
import com.unoesc.analisecredito.domain.entity.Usuario;
import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Teste unitário 3: valida permissões por módulo, visão geral, vínculo de agências
 * em {@link Usuario} e exigência de indexador em {@link SistemaAmortizacao}.
 */
class UsuarioPermissoesUnitTest {

    @Test
    @DisplayName("Deve respeitar permissões individuais por módulo e conceder acesso total ao superusuário")
    void deveValidarPermissoesPorModuloEVisaoGeral() {
        Usuario analista = new Usuario();
        analista.setUsername("joao.silva");
        analista.setFirstName("João");
        analista.setLastName("Silva");
        analista.setSuperuser(false);
        analista.setPodeCadastrarProposta(true);
        analista.setPodeAnalisarProposta(true);
        analista.setPodeConsultarHistorico(true);
        analista.setPodeGerenciarParametros(false);
        analista.setPodeGerenciarInstituicao(false);
        analista.setPodeGerenciarUsuarios(false);

        assertThat(analista.getFullName()).isEqualTo("João Silva");
        assertThat(analista.getIniciais()).isEqualTo("JS");
        assertThat(analista.temVisaoGeral()).isFalse();
        assertThat(analista.possuiPermissao("pode_analisar_proposta")).isTrue();
        assertThat(analista.possuiPermissao("pode_gerenciar_parametros")).isFalse();
        assertThat(analista.possuiPermissao("pode_gerenciar_usuarios")).isFalse();

        Usuario admin = new Usuario();
        admin.setUsername("admin");
        admin.setSuperuser(true);
        assertThat(admin.temVisaoGeral()).isTrue();
        assertThat(admin.possuiPermissao("pode_gerenciar_usuarios")).isTrue();
    }

    @Test
    @DisplayName("Deve verificar vínculo de agências do usuário e exigência de indexador nos sistemas pós-fixados")
    void deveValidarAgenciasVinculadasEIndexadorPorSistema() {
        Agencia agCentro = new Agencia("0002", "Centro", "Chapecó", "SC");
        agCentro.setId(6L);

        Usuario gerente = new Usuario();
        gerente.setAgencias(Set.of(agCentro));

        assertThat(gerente.temAgencia(6L)).isTrue();
        assertThat(gerente.temAgencia(99L)).isFalse();

        assertThat(SistemaAmortizacao.SAC_POS.exigeIndexador()).isTrue();
        assertThat(SistemaAmortizacao.SPV.exigeIndexador()).isTrue();
        assertThat(SistemaAmortizacao.PRICE.exigeIndexador()).isFalse();
        assertThat(SistemaAmortizacao.SAC_PRE.exigeIndexador()).isFalse();
    }
}
