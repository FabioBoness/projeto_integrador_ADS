package com.unoesc.analisecredito.service;

import com.unoesc.analisecredito.domain.entity.PropostaCredito;
import com.unoesc.analisecredito.domain.entity.Usuario;
import com.unoesc.analisecredito.domain.entity.VotoAnalise;
import com.unoesc.analisecredito.domain.enums.StatusProposta;
import com.unoesc.analisecredito.exception.BusinessRuleException;
import com.unoesc.analisecredito.repository.PropostaCreditoRepository;
import com.unoesc.analisecredito.repository.VotoAnaliseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Serviço de governança de votação sequencial por alçada (Níveis 1 a 4)
 * seguindo a regra Melhor de 3 (mínimo de 2 votos favoráveis de usuários distintos
 * para avançar de nível, ou 2 votos contrários para reprovação imediata).
 */
@Service
public class VotacaoService {

    private final VotoAnaliseRepository votoRepository;
    private final PropostaCreditoRepository propostaRepository;

    public VotacaoService(VotoAnaliseRepository votoRepository, PropostaCreditoRepository propostaRepository) {
        this.votoRepository = votoRepository;
        this.propostaRepository = propostaRepository;
    }

    public record NivelVotacaoInfo(
        int nivel,
        int aprovados,
        int ressalvas,
        int favoraveis,
        int reprovados,
        int totalVotos,
        String status,
        List<VotoAnalise> votos
    ) {}

    public record EstadoVotacaoDTO(
        List<NivelVotacaoInfo> niveis,
        Integer nivelAtual,
        NivelVotacaoInfo nivelAtualInfo,
        StatusProposta statusFinal,
        boolean concluida,
        int niveisAprovados,
        int totalNiveis,
        int totalVotos,
        String resumoCurto
    ) {}

    public EstadoVotacaoDTO avaliarEstadoVotacao(PropostaCredito proposta) {
        List<VotoAnalise> todosVotos = votoRepository.findByPropostaIdOrderByNivelVotacaoAscDataVotoAsc(proposta.getId());
        Map<Integer, List<VotoAnalise>> porNivel = new HashMap<>();
        for (VotoAnalise v : todosVotos) {
            porNivel.computeIfAbsent(v.getNivelVotacao(), k -> new ArrayList<>()).add(v);
        }

        List<NivelVotacaoInfo> niveisInfo = new ArrayList<>();
        Integer nivelAtual = null;
        NivelVotacaoInfo nivelAtualInfo = null;
        StatusProposta statusFinal = StatusProposta.EM_ANALISE;
        boolean teveRessalvaAprovada = false;
        int niveisAprovados = 0;
        boolean encerradaPorReprovacao = false;

        int totalNiveis = Math.max(1, proposta.getNivelVotacaoExigido());

        for (int n = 1; n <= totalNiveis; n++) {
            List<VotoAnalise> votosN = porNivel.getOrDefault(n, List.of());
            int aprovados = (int) votosN.stream().filter(v -> "APROVADO".equals(v.getVoto())).count();
            int ressalvas = (int) votosN.stream().filter(v -> "APROVADO_COM_RESSALVA".equals(v.getVoto())).count();
            int favoraveis = aprovados + ressalvas;
            int reprovados = (int) votosN.stream().filter(v -> "REPROVADO".equals(v.getVoto())).count();
            int totalVotos = votosN.size();

            String statusN;
            if (encerradaPorReprovacao) {
                statusN = "CANCELADO";
            } else if (reprovados >= 2) {
                statusN = "REPROVADO";
                encerradaPorReprovacao = true;
                statusFinal = StatusProposta.REPROVADO;
            } else if (favoraveis >= 2) {
                if (ressalvas > 0) {
                    statusN = "APROVADO_COM_RESSALVA";
                    teveRessalvaAprovada = true;
                } else {
                    statusN = "APROVADO";
                }
                niveisAprovados++;
            } else if (nivelAtual == null) {
                statusN = "EM_ANDAMENTO";
                nivelAtual = n;
            } else {
                statusN = "AGUARDANDO";
            }

            NivelVotacaoInfo info = new NivelVotacaoInfo(n, aprovados, ressalvas, favoraveis, reprovados, totalVotos, statusN, votosN);
            niveisInfo.add(info);
            if (nivelAtual != null && nivelAtual == n) {
                nivelAtualInfo = info;
            }
        }

        if (!encerradaPorReprovacao && niveisAprovados >= totalNiveis) {
            statusFinal = teveRessalvaAprovada ? StatusProposta.APROVADO_COM_RESSALVA : StatusProposta.APROVADO;
        }
        if (proposta.getStatus() == StatusProposta.CANCELADA) {
            statusFinal = StatusProposta.CANCELADA;
        }

        boolean concluida = statusFinal != StatusProposta.EM_ANALISE
            || proposta.getStatus() != StatusProposta.EM_ANALISE;

        String resumoCurto;
        if (concluida) {
            resumoCurto = proposta.getStatus().getDescricao();
        } else if (nivelAtualInfo != null) {
            resumoCurto = "Nível " + nivelAtual + ": " + nivelAtualInfo.favoraveis() + "/2 fav. · " + nivelAtualInfo.reprovados() + "/2 cont.";
        } else {
            resumoCurto = "Nível 1: 0/2 fav.";
        }

        return new EstadoVotacaoDTO(
            niveisInfo, nivelAtual, nivelAtualInfo, statusFinal, concluida,
            niveisAprovados, totalNiveis, todosVotos.size(), resumoCurto
        );
    }

    public boolean propostaPendenteVotoUsuario(PropostaCredito proposta, Usuario usuario, EstadoVotacaoDTO estadoOpt) {
        if (usuario == null || proposta.getStatus() != StatusProposta.EM_ANALISE) {
            return false;
        }
        EstadoVotacaoDTO estado = estadoOpt != null ? estadoOpt : avaliarEstadoVotacao(proposta);
        if (estado.concluida() || estado.nivelAtual() == null) {
            return false;
        }
        int nivelAtual = estado.nivelAtual();
        int nivelAutorizado = usuario.getNivelVotacaoAutorizado() != null ? usuario.getNivelVotacaoAutorizado() : 1;
        if (nivelAtual > nivelAutorizado && !Boolean.TRUE.equals(usuario.getSuperuser())) {
            return false;
        }
        List<VotoAnalise> votosNivel = estado.nivelAtualInfo() != null ? estado.nivelAtualInfo().votos() : List.of();
        return votosNivel.stream().noneMatch(v -> v.getUsuario().getId().equals(usuario.getId()));
    }

    public boolean usuarioPodeVisualizarProposta(PropostaCredito proposta, Usuario usuario, EstadoVotacaoDTO estadoOpt) {
        if (usuario == null) return false;
        if (usuario.temVisaoGeral()) return true;
        if (propostaPendenteVotoUsuario(proposta, usuario, estadoOpt)) return true;
        return votoRepository.existsByPropostaIdAndUsuarioId(proposta.getId(), usuario.getId());
    }

    @Transactional
    public VotoAnalise registrarVoto(PropostaCredito proposta, Usuario usuario, String voto, String parecer, Integer nivelInformado) {
        if (!Set.of("APROVADO", "APROVADO_COM_RESSALVA", "REPROVADO").contains(voto)) {
            throw new BusinessRuleException("Decisão de voto inválida.");
        }
        if (parecer == null || parecer.isBlank()) {
            throw new BusinessRuleException("A justificativa técnica do voto é obrigatória.");
        }

        EstadoVotacaoDTO estadoAntes = avaliarEstadoVotacao(proposta);
        if (estadoAntes.concluida() || proposta.getStatus() != StatusProposta.EM_ANALISE) {
            throw new BusinessRuleException("Esta proposta já foi concluída com status '" + proposta.getStatus().getDescricao() + "' e não aceita novos votos.");
        }

        Integer nivelPendente = estadoAntes.nivelAtual();
        int nivelVotacao = nivelInformado != null ? nivelInformado : nivelPendente;
        if (!Objects.equals(nivelVotacao, nivelPendente)) {
            throw new BusinessRuleException("A proposta encontra-se atualmente em votação no Nível " + nivelPendente + ".");
        }

        int nivelAutorizado = usuario.getNivelVotacaoAutorizado() != null ? usuario.getNivelVotacaoAutorizado() : 1;
        if (nivelVotacao > nivelAutorizado && !Boolean.TRUE.equals(usuario.getSuperuser())) {
            throw new BusinessRuleException("Usuário não tem permissão para votar no nível " + nivelVotacao + ". Nível autorizado: " + nivelAutorizado + ".");
        }

        if (votoRepository.existsByPropostaIdAndNivelVotacaoAndUsuarioId(proposta.getId(), nivelVotacao, usuario.getId())) {
            throw new BusinessRuleException("Você já registrou seu voto no Nível " + nivelVotacao + ". Aguarde os demais votantes deste nível.");
        }

        VotoAnalise novoVoto = new VotoAnalise();
        novoVoto.setProposta(proposta);
        novoVoto.setUsuario(usuario);
        novoVoto.setNivelVotacao(nivelVotacao);
        novoVoto.setVoto(voto);
        novoVoto.setParecer(parecer.trim());
        novoVoto.setDataVoto(LocalDateTime.now());
        votoRepository.save(novoVoto);

        EstadoVotacaoDTO estadoDepois = avaliarEstadoVotacao(proposta);
        proposta.setStatus(estadoDepois.statusFinal());
        if (estadoDepois.statusFinal() == StatusProposta.REPROVADO) {
            proposta.setDataConclusao(LocalDateTime.now());
            proposta.setValorAprovado(null);
        } else if (estadoDepois.statusFinal() == StatusProposta.APROVADO
                || estadoDepois.statusFinal() == StatusProposta.APROVADO_COM_RESSALVA) {
            proposta.setValorAprovado(proposta.getValorSolicitado());
            proposta.setDataConclusao(LocalDateTime.now());
        } else {
            proposta.setDataConclusao(null);
        }
        propostaRepository.save(proposta);
        return novoVoto;
    }
}
