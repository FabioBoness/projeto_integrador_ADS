package com.unoesc.analisecredito.repository;

import com.unoesc.analisecredito.domain.entity.FaixaDecisao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FaixaDecisaoRepository extends JpaRepository<FaixaDecisao, Long> {
    List<FaixaDecisao> findByParametroIdOrderByPontuacaoMinimaDesc(Long parametroId);
    Optional<FaixaDecisao> findByParametroIdAndClassificacao(Long parametroId, String classificacao);
}
