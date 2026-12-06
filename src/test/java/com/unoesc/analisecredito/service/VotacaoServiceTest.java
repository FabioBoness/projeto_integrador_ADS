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
 * Testes unitários da governança de votação sequencial Melhor de 3 ({@link VotacaoService}):
 * - 2 votos favoráveis de usuários distintos aprovam o nível e avançam ao próximo;
 * - Empate 1x1 exige 3º voto (desempate) de outro usuário;
 * - 2 votos contrários reprovam imediatamente a proposta e cancelam níveis seguintes;
 * - Ressalva em qualquer nível propaga {@code APROVADO_COM_RESSALVA} à deliberação final;
 * - Bloqueio de voto duplicado pelo mesmo usuário no mesmo nível e de nível acima da alçada.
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
    private Usuario gerente1;
    private Usuario gerente2;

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
        gerente1 = criarUsuario(3L, "gerente1", 2, false);
        gerente2 = criarUsuario(4L, "gerente2", 2, false);
    }

    @Test
    @DisplayName("Melhor de 3 (2x0): deve avançar do Nível 1 para Nível 2 e aprovar após 2 votos favoráveis no Nível 2")
    void deveAprovarPropostaAposDoisFavoraveisEmCadaNivel() {
        List<VotoAnalise> votos = configurarMockListaVotos();

        // Nível 1: 1º voto -> ainda EM_ANALISE no Nível 1
        votacaoService.registrarVoto(proposta, analista1, "APROVADO", "Favorável N1 (1).", 1);
        assertThat(proposta.getStatus()).isEqualTo(StatusProposta.EM_ANALISE);
        assertThat(votacaoService.avaliarEstadoVotacao(proposta).nivelAtual()).isEqualTo(1);

        // Nível 1: 2º voto -> fecha Nível 1 (2x0) e libera Nível 2
        votacaoService.registrarVoto(proposta, analista2, "APROVADO", "Favorável N1 (2).", 1);
        assertThat(proposta.getStatus()).isEqualTo(StatusProposta.EM_ANALISE);
        assertThat(votacaoService.avaliarEstadoVotacao(proposta).nivelAtual()).isEqualTo(2);
        assertThat(votacaoService.avaliarEstadoVotacao(proposta).niveisAprovados()).isEqualTo(1);

        // Nível 2: 1º voto -> ainda EM_ANALISE no Nível 2
        votacaoService.registrarVoto(proposta, gerente1, "APROVADO", "Favorável N2 (1).", 2);
        assertThat(proposta.getStatus()).isEqualTo(StatusProposta.EM_ANALISE);

        // Nível 2: 2º voto -> conclui proposta como APROVADO
        votacaoService.registrarVoto(proposta, gerente2, "APROVADO", "Favorável N2 (2).", 2);
        assertThat(proposta.getStatus()).isEqualTo(StatusProposta.APROVADO);
        assertThat(proposta.getValorAprovado()).isEqualByComparingTo("120000.00");
        assertThat(proposta.getDataConclusao()).isNotNull();
        assertThat(votos).hasSize(4);
    }

    @Test
    @DisplayName("Melhor de 3 (Desempate 2x1 com ressalva): empate 1x1 aguarda 3º voto e aprova nível no 2º favorável")
    void deveResolverEmpateComTerceiroVotoEPropagarRessalva() {
        configurarMockListaVotos();

        // Empate 1x1 no Nível 1
        votacaoService.registrarVoto(proposta, analista1, "APROVADO", "Favorável.", 1);
        votacaoService.registrarVoto(proposta, analista2, "REPROVADO", "Contrário.", 1);

        VotacaoService.EstadoVotacaoDTO aposEmpate = votacaoService.avaliarEstadoVotacao(proposta);
        assertThat(aposEmpate.nivelAtual()).isEqualTo(1);
        assertThat(aposEmpate.concluida()).isFalse();
        assertThat(aposEmpate.nivelAtualInfo().favoraveis()).isEqualTo(1);
        assertThat(aposEmpate.nivelAtualInfo().reprovados()).isEqualTo(1);

        // 3º voto (desempate) favorável com ressalva -> 2x1, avança para Nível 2
        votacaoService.registrarVoto(proposta, gerente1, "APROVADO_COM_RESSALVA", "Desempate favorável com ressalva.", 1);
        VotacaoService.EstadoVotacaoDTO aposDesempate = votacaoService.avaliarEstadoVotacao(proposta);
        assertThat(aposDesempate.nivelAtual()).isEqualTo(2);
        assertThat(aposDesempate.niveis().get(0).status()).isEqualTo("APROVADO_COM_RESSALVA");

        // Nível 2 aprovado 2x0 -> proposta final herda APROVADO_COM_RESSALVA
        votacaoService.registrarVoto(proposta, gerente1, "APROVADO", "De acordo N2.", 2);
        votacaoService.registrarVoto(proposta, gerente2, "APROVADO", "De acordo N2.", 2);
        assertThat(proposta.getStatus()).isEqualTo(StatusProposta.APROVADO_COM_RESSALVA);
    }

    @Test
    @DisplayName("Melhor de 3 (1x2 ou 0x2): 2 votos contrários reprovam imediatamente e cancelam níveis seguintes")
    void deveReprovarImediatamenteComDoisVotosContrariosECancelarNiveisPosteriores() {
        configurarMockListaVotos();

        votacaoService.registrarVoto(proposta, analista1, "APROVADO", "Favorável.", 1);
        votacaoService.registrarVoto(proposta, analista2, "REPROVADO", "Contrário 1.", 1);
        votacaoService.registrarVoto(proposta, gerente1, "REPROVADO", "Desempate contrário.", 1);

        assertThat(proposta.getStatus()).isEqualTo(StatusProposta.REPROVADO);
        assertThat(proposta.getValorAprovado()).isNull();
        assertThat(proposta.getDataConclusao()).isNotNull();

        VotacaoService.EstadoVotacaoDTO estado = votacaoService.avaliarEstadoVotacao(proposta);
        assertThat(estado.concluida()).isTrue();
        assertThat(estado.niveis().get(0).status()).isEqualTo("REPROVADO");
        assertThat(estado.niveis().get(1).status()).isEqualTo("CANCELADO");
    }

    @Test
    @DisplayName("Deve impedir que o mesmo usuário vote duas vezes no mesmo nível")
    void deveImpedirVotoDuplicadoNoMesmoNivel() {
        configurarMockListaVotos();

        votacaoService.registrarVoto(proposta, analista1, "APROVADO", "Primeiro voto.", 1);

        assertThatThrownBy(() -> votacaoService.registrarVoto(proposta, analista1, "APROVADO", "Tentativa duplicada.", 1))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("já registrou seu voto no Nível 1");
    }

    @Test
    @DisplayName("Deve bloquear voto quando o usuário não possui nível de alçada suficiente")
    void deveBloquearUsuarioSemNivelAutorizado() {
        configurarMockListaVotos();

        votacaoService.registrarVoto(proposta, analista1, "APROVADO", "N1 voto 1.", 1);
        votacaoService.registrarVoto(proposta, analista2, "APROVADO", "N1 voto 2.", 1);

        assertThatThrownBy(() -> votacaoService.registrarVoto(proposta, analista1, "APROVADO", "Tentativa indevida N2", 2))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("não tem permissão para votar no nível 2");
    }

    private List<VotoAnalise> configurarMockListaVotos() {
        List<VotoAnalise> votos = new ArrayList<>();
        when(votoRepository.findByPropostaIdOrderByNivelVotacaoAscDataVotoAsc(10L))
            .thenAnswer(inv -> List.copyOf(votos));
        when(votoRepository.existsByPropostaIdAndNivelVotacaoAndUsuarioId(any(), any(), any()))
            .thenAnswer(inv -> {
                Integer nivel = inv.getArgument(1);
                Long uid = inv.getArgument(2);
                return votos.stream().anyMatch(v -> nivel.equals(v.getNivelVotacao()) && uid.equals(v.getUsuario().getId()));
            });
        when(votoRepository.save(any(VotoAnalise.class))).thenAnswer(inv -> {
            VotoAnalise v = inv.getArgument(0);
            votos.add(v);
            return v;
        });
        when(propostaRepository.save(any(PropostaCredito.class))).thenAnswer(inv -> inv.getArgument(0));
        return votos;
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
