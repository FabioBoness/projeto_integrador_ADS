package com.unoesc.analisecredito.service;

import com.unoesc.analisecredito.domain.entity.PropostaCredito;
import com.unoesc.analisecredito.domain.entity.Usuario;
import com.unoesc.analisecredito.domain.entity.VotoAnalise;
import com.unoesc.analisecredito.domain.enums.StatusProposta;
import com.unoesc.analisecredito.exception.BusinessRuleException;
import com.unoesc.analisecredito.repository.PropostaCreditoRepository;
import com.unoesc.analisecredito.repository.VotoAnaliseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Testes unitários da governança de votação sequencial Melhor de 3 ({@link VotacaoService}).
 */
@ExtendWith(MockitoExtension.class)
class VotacaoServiceTest {

    @Mock
    private VotoAnaliseRepository votoRepository;

    @Mock
    private PropostaCreditoRepository propostaRepository;

    private VotacaoService votacaoService;
    private PropostaCredito proposta;
    private Usuario analista1;
    private Usuario analista2;
    private Usuario gerente;

    @BeforeEach
    void setUp() {
        votacaoService = new VotacaoService(votoRepository, propostaRepository);

        proposta = new PropostaCredito();
        proposta.setId(10L);
        proposta.setNumeroProposta("PROP-0099");
        proposta.setValorSolicitado(new BigDecimal("120000.00"));
        proposta.setNivelVotacaoExigido(2);
        proposta.setStatus(StatusProposta.EM_ANALISE);

        analista1 = criarUsuario(1L, "analista1", 1, false);
        analista2 = criarUsuario(2L, "analista2", 1, false);
        gerente = criarUsuario(3L, "gerente", 2, false);
    }

    @Test
    @DisplayName("Deve avançar do Nível 1 para o Nível 2 após 2 votos favoráveis de usuários distintos")
    void deveAvancarParaNivel2AposDoisVotosFavoraveis() {
        List<VotoAnalise> votos = new ArrayList<>();
        when(votoRepository.findByPropostaIdOrderByNivelVotacaoAscDataVotoAsc(10L)).thenAnswer(inv -> List.copyOf(votos));
        when(votoRepository.existsByPropostaIdAndNivelVotacaoAndUsuarioId(any(), any(), any())).thenReturn(false);
        when(votoRepository.save(any(VotoAnalise.class))).thenAnswer(inv -> {
            VotoAnalise v = inv.getArgument(0);
            votos.add(v);
            return v;
        });
        when(propostaRepository.save(any(PropostaCredito.class))).thenAnswer(inv -> inv.getArgument(0));

        votacaoService.registrarVoto(proposta, analista1, "APROVADO", "Primeiro voto favorável N1.", 1);
        assertThat(proposta.getStatus()).isEqualTo(StatusProposta.EM_ANALISE);

        votacaoService.registrarVoto(proposta, analista2, "APROVADO", "Segundo voto favorável N1.", 1);
        assertThat(proposta.getStatus()).isEqualTo(StatusProposta.EM_ANALISE);

        VotacaoService.EstadoVotacaoDTO estado = votacaoService.avaliarEstadoVotacao(proposta);
        assertThat(estado.nivelAtual()).isEqualTo(2);
        assertThat(estado.niveisAprovados()).isEqualTo(1);
    }

    @Test
    @DisplayName("Deve reprovar imediatamente ao atingir 2 votos contrários no mesmo nível")
    void deveReprovarImediatamenteComDoisVotosContrarios() {
        List<VotoAnalise> votos = new ArrayList<>();
        when(votoRepository.findByPropostaIdOrderByNivelVotacaoAscDataVotoAsc(10L)).thenAnswer(inv -> List.copyOf(votos));
        when(votoRepository.existsByPropostaIdAndNivelVotacaoAndUsuarioId(any(), any(), any())).thenReturn(false);
        when(votoRepository.save(any(VotoAnalise.class))).thenAnswer(inv -> {
            VotoAnalise v = inv.getArgument(0);
            votos.add(v);
            return v;
        });
        when(propostaRepository.save(any(PropostaCredito.class))).thenAnswer(inv -> inv.getArgument(0));

        votacaoService.registrarVoto(proposta, analista1, "REPROVADO", "Endividamento acima do limite.", 1);
        votacaoService.registrarVoto(proposta, gerente, "REPROVADO", "Confirmo reprovação técnica.", 1);

        assertThat(proposta.getStatus()).isEqualTo(StatusProposta.REPROVADO);
        assertThat(proposta.getValorAprovado()).isNull();
        assertThat(proposta.getDataConclusao()).isNotNull();
    }

    @Test
    @DisplayName("Deve bloquear voto quando o usuário não possui nível de alçada suficiente")
    void deveBloquearUsuarioSemNivelAutorizado() {
        VotoAnalise v1 = new VotoAnalise();
        v1.setNivelVotacao(1);
        v1.setVoto("APROVADO");
        v1.setUsuario(analista1);
        VotoAnalise v2 = new VotoAnalise();
        v2.setNivelVotacao(1);
        v2.setVoto("APROVADO");
        v2.setUsuario(analista2);

        when(votoRepository.findByPropostaIdOrderByNivelVotacaoAscDataVotoAsc(10L)).thenReturn(List.of(v1, v2));

        assertThatThrownBy(() -> votacaoService.registrarVoto(proposta, analista1, "APROVADO", "Tentativa indevida N2", 2))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("não tem permissão para votar no nível 2");
    }

    private Usuario criarUsuario(Long id, String username, int nivel, boolean superuser) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setUsername(username);
        u.setNivelVotacaoAutorizado(nivel);
        u.setSuperuser(superuser);
        u.setActive(true);
        return u;
    }
}
