/**
 * Frontend SPA modular do Sistema de Análise e Risco de Crédito.
 * Consome diretamente os endpoints REST CRUD em Spring Boot (/api/clientes, /api/linhas-credito, /api/propostas).
 */
const state = {
    clientes: [],
    linhas: [],
    propostas: [],
    charts: {
        status: null,
        linhas: null
    }
};

const VIEW_META = {
    dashboard: {
        title: 'Dashboard Executivo',
        subtitle: 'Visão consolidada da carteira de crédito, risco e aprovações em tempo real'
    },
    propostas: {
        title: 'Propostas & Análise de Crédito',
        subtitle: 'Cadastro, edição, motor de decisão de risco, cronograma financeiro e deliberação'
    },
    simulador: {
        title: 'Simulador Financeiro (Price / SAC)',
        subtitle: 'Simule parcelas, juros, CET anual estimado e amortização em tempo real'
    },
    clientes: {
        title: 'Clientes Proponentes',
        subtitle: 'Gerenciamento completo (CRUD) de clientes Pessoa Física e Jurídica'
    },
    linhas: {
        title: 'Linhas de Crédito e Parâmetros',
        subtitle: 'Configuração de taxas, prazos, limites operacionais e políticas de risco'
    }
};

const fmtCurrency = (v) =>
    new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(Number(v || 0));

const fmtNumber = (v, digits = 2) =>
    Number(v || 0).toLocaleString('pt-BR', { minimumFractionDigits: digits, maximumFractionDigits: digits });

const fmtDate = (iso) => {
    if (!iso) return '-';
    const parts = String(iso).split('T')[0].split('-');
    return parts.length === 3 ? `${parts[2]}/${parts[1]}/${parts[0]}` : iso;
};

function showToast(message, type = 'success') {
    const container = document.getElementById('toast-container');
    const toast = document.createElement('div');
    toast.className = `toast ${type}`;
    toast.textContent = message;
    container.appendChild(toast);
    setTimeout(() => toast.remove(), 4000);
}

async function apiFetch(url, options = {}) {
    const res = await fetch(url, {
        headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
        ...options
    });

    if (res.status === 204) return null;

    const text = await res.text();
    const data = text ? JSON.parse(text) : null;

    if (!res.ok) {
        const details = data?.details?.length ? ` (${data.details.join('; ')})` : '';
        throw new Error((data?.message || `Erro HTTP ${res.status}`) + details);
    }
    return data;
}

function badgeStatus(status) {
    const map = {
        EM_ANALISE: ['Em Análise', 'badge-info'],
        APROVADO: ['Aprovado', 'badge-success'],
        APROVADO_COM_RESSALVA: ['Com Ressalva', 'badge-warning'],
        REPROVADO: ['Reprovado', 'badge-danger'],
        CANCELADA: ['Cancelada', 'badge-neutral']
    };
    const [label, cls] = map[status] || [status || '-', 'badge-neutral'];
    return `<span class="badge ${cls}">${label}</span>`;
}

function badgeRisco(risco, nota) {
    const clsMap = { A: 'badge-success', B: 'badge-info', C: 'badge-warning', D: 'badge-danger' };
    const cls = clsMap[risco] || 'badge-neutral';
    const notaTxt = nota != null ? ` (${fmtNumber(nota, 1)})` : '';
    return `<span class="badge ${cls}">Risco ${risco || '-'}${notaTxt}</span>`;
}

function switchView(viewName) {
    document.querySelectorAll('.view').forEach((el) => el.classList.remove('active'));
    document.querySelectorAll('.nav-item[data-view]').forEach((el) => el.classList.remove('active'));

    document.getElementById(`view-${viewName}`)?.classList.add('active');
    document.querySelector(`.nav-item[data-view="${viewName}"]`)?.classList.add('active');

    const meta = VIEW_META[viewName] || VIEW_META.dashboard;
    document.getElementById('page-title').textContent = meta.title;
    document.getElementById('page-subtitle').textContent = meta.subtitle;
}

function openModal(id) {
    document.getElementById(id)?.classList.add('open');
}

function closeModal(id) {
    document.getElementById(id)?.classList.remove('open');
}

// ============================================================================
// CARREGAMENTO DE DADOS
// ============================================================================
async function carregarTudo() {
    try {
        const [clientes, linhas, propostas] = await Promise.all([
            apiFetch('/api/clientes'),
            apiFetch('/api/linhas-credito'),
            apiFetch('/api/propostas')
        ]);
        state.clientes = clientes;
        state.linhas = linhas;
        state.propostas = propostas;

        renderDashboard();
        renderClientes(clientes);
        renderLinhas(linhas);
        renderPropostas(propostas);
        popularSelects();
    } catch (err) {
        showToast('Erro ao carregar dados: ' + err.message, 'error');
    }
}

function popularSelects() {
    const clienteOpts = state.clientes
        .map((c) => `<option value="${c.id}">${escapeHtml(c.nome)} (${escapeHtml(c.cpfCnpj)})</option>`)
        .join('');

    const filterCliente = document.getElementById('filter-proposta-cliente');
    const selectedFilter = filterCliente.value;
    filterCliente.innerHTML = `<option value="">Todos os Clientes</option>${clienteOpts}`;
    filterCliente.value = selectedFilter;

    document.getElementById('proposta-cliente').innerHTML =
        clienteOpts || '<option value="">Cadastre um cliente primeiro</option>';

    const linhaOpts = state.linhas
        .filter((l) => l.ativa)
        .map((l) => `<option value="${l.id}">${escapeHtml(l.nome)} (${fmtNumber(l.taxaJurosMinima)}% a ${fmtNumber(l.taxaJurosMaxima)}%)</option>`)
        .join('');
    document.getElementById('proposta-linha').innerHTML =
        linhaOpts || '<option value="">Cadastre uma linha ativa primeiro</option>';
}

// ============================================================================
// DASHBOARD & GRÁFICOS
// ============================================================================
function renderDashboard() {
    const totalPropostas = state.propostas.length;
    const emAnalise = state.propostas.filter((p) => p.status === 'EM_ANALISE').length;
    const volumeTotal = state.propostas.reduce((acc, p) => acc + Number(p.valorSolicitado || 0), 0);
    const linhasAtivas = state.linhas.filter((l) => l.ativa).length;
    const scoreMedio = totalPropostas
        ? state.propostas.reduce((acc, p) => acc + Number(p.pontuacaoFinal || 0), 0) / totalPropostas
        : 0;

    document.getElementById('kpi-total-propostas').textContent = totalPropostas;
    document.getElementById('kpi-em-analise').textContent = `${emAnalise} em análise`;
    document.getElementById('kpi-volume-total').textContent = fmtCurrency(volumeTotal);
    document.getElementById('kpi-total-clientes').textContent = state.clientes.length;
    document.getElementById('kpi-linhas-ativas').textContent = `${linhasAtivas} linhas ativas`;
    document.getElementById('kpi-score-medio').textContent = fmtNumber(scoreMedio, 1);

    const tbody = document.getElementById('dashboard-propostas-body');
    if (!state.propostas.length) {
        tbody.innerHTML = '<tr><td colspan="8" class="empty-cell">Nenhuma proposta cadastrada ainda.</td></tr>';
    } else {
        tbody.innerHTML = state.propostas.slice(0, 6).map((p) => `
            <tr>
                <td><strong>${escapeHtml(p.numeroProposta)}</strong></td>
                <td>${escapeHtml(p.clienteNome)}</td>
                <td>${escapeHtml(p.linhaCreditoNome)}</td>
                <td>${fmtCurrency(p.valorSolicitado)}</td>
                <td>${p.sistemaAmortizacao}</td>
                <td>${badgeRisco(p.classificacaoRisco, p.pontuacaoFinal)}</td>
                <td>${badgeStatus(p.status)}</td>
                <td>
                    <button class="btn btn-sm btn-primary" onclick="abrirAnaliseProposta(${p.id})">Analisar</button>
                </td>
            </tr>
        `).join('');
    }

    renderCharts();
}

function renderCharts() {
    if (typeof Chart === 'undefined') return;

    const statusOrder = ['EM_ANALISE', 'APROVADO', 'APROVADO_COM_RESSALVA', 'REPROVADO', 'CANCELADA'];
    const statusLabels = ['Em Análise', 'Aprovado', 'Com Ressalva', 'Reprovado', 'Cancelada'];
    const statusColors = ['#0284c7', '#059669', '#d97706', '#dc2626', '#94a3b8'];
    const statusCounts = statusOrder.map((st) => state.propostas.filter((p) => p.status === st).length);

    if (state.charts.status) state.charts.status.destroy();
    state.charts.status = new Chart(document.getElementById('chart-status'), {
        type: 'doughnut',
        data: {
            labels: statusLabels,
            datasets: [{ data: statusCounts, backgroundColor: statusColors, borderWidth: 2, borderColor: '#ffffff' }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            cutout: '64%',
            plugins: { legend: { position: 'bottom' } }
        }
    });

    const volumePorLinha = {};
    state.propostas.forEach((p) => {
        volumePorLinha[p.linhaCreditoNome] = (volumePorLinha[p.linhaCreditoNome] || 0) + Number(p.valorSolicitado || 0);
    });

    if (state.charts.linhas) state.charts.linhas.destroy();
    state.charts.linhas = new Chart(document.getElementById('chart-linhas'), {
        type: 'bar',
        data: {
            labels: Object.keys(volumePorLinha),
            datasets: [{
                label: 'Volume Solicitado (R$)',
                data: Object.values(volumePorLinha),
                backgroundColor: '#2563eb',
                borderRadius: 8
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: { legend: { display: false } },
            scales: { y: { beginAtZero: true } }
        }
    });
}

// ============================================================================
// CRUD CLIENTES
// ============================================================================
function renderClientes(lista) {
    const tbody = document.getElementById('clientes-table-body');
    if (!lista.length) {
        tbody.innerHTML = '<tr><td colspan="9" class="empty-cell">Nenhum cliente encontrado.</td></tr>';
        return;
    }
    tbody.innerHTML = lista.map((c) => {
        const restricao = (c.inadimplenciaInterna || c.inadimplenciaMercado)
            ? '<span class="badge badge-danger">Com Restrição</span>'
            : '<span class="badge badge-success">Regular</span>';
        return `
            <tr>
                <td>#${c.id}</td>
                <td><strong>${escapeHtml(c.nome)}</strong><div class="muted">${escapeHtml(c.email || '')}</div></td>
                <td>${escapeHtml(c.cpfCnpj)}</td>
                <td><span class="badge badge-neutral">${c.tipoPessoa}</span></td>
                <td>${fmtCurrency(c.rendaMensal)}</td>
                <td>${fmtCurrency(c.endividamentoAtual)}</td>
                <td><strong>${c.score}</strong></td>
                <td>${restricao}</td>
                <td class="actions-cell">
                    <button class="btn btn-sm btn-secondary" onclick="editarCliente(${c.id})">Editar</button>
                    <button class="btn btn-sm btn-danger" onclick="excluirCliente(${c.id})">Excluir</button>
                </td>
            </tr>
        `;
    }).join('');
}

function abrirModalNovoCliente() {
    document.getElementById('form-cliente').reset();
    document.getElementById('cliente-id').value = '';
    document.getElementById('cliente-score').value = 700;
    document.getElementById('cliente-endividamento').value = 0;
    document.getElementById('cliente-patrimonio').value = 0;
    document.getElementById('cliente-tempo').value = 24;
    document.getElementById('modal-cliente-title').textContent = 'Novo Cliente';
    openModal('modal-cliente');
}

function editarCliente(id) {
    const c = state.clientes.find((item) => item.id === id);
    if (!c) return;
    document.getElementById('cliente-id').value = c.id;
    document.getElementById('cliente-nome').value = c.nome;
    document.getElementById('cliente-cpf').value = c.cpfCnpj;
    document.getElementById('cliente-tipo').value = c.tipoPessoa;
    document.getElementById('cliente-email').value = c.email || '';
    document.getElementById('cliente-telefone').value = c.telefone || '';
    document.getElementById('cliente-renda').value = c.rendaMensal;
    document.getElementById('cliente-despesa').value = c.despesaMensal;
    document.getElementById('cliente-score').value = c.score;
    document.getElementById('cliente-endividamento').value = c.endividamentoAtual;
    document.getElementById('cliente-patrimonio').value = c.patrimonioTotal;
    document.getElementById('cliente-tempo').value = c.tempoAtividadeMeses;
    document.getElementById('cliente-inad-interna').checked = Boolean(c.inadimplenciaInterna);
    document.getElementById('cliente-inad-mercado').checked = Boolean(c.inadimplenciaMercado);
    document.getElementById('modal-cliente-title').textContent = `Editar Cliente #${c.id}`;
    openModal('modal-cliente');
}

async function salvarCliente(e) {
    e.preventDefault();
    const id = document.getElementById('cliente-id').value;
    const payload = {
        nome: document.getElementById('cliente-nome').value,
        cpfCnpj: document.getElementById('cliente-cpf').value,
        tipoPessoa: document.getElementById('cliente-tipo').value,
        email: document.getElementById('cliente-email').value || null,
        telefone: document.getElementById('cliente-telefone').value || null,
        rendaMensal: Number(document.getElementById('cliente-renda').value),
        despesaMensal: Number(document.getElementById('cliente-despesa').value),
        score: Number(document.getElementById('cliente-score').value),
        endividamentoAtual: Number(document.getElementById('cliente-endividamento').value),
        patrimonioTotal: Number(document.getElementById('cliente-patrimonio').value),
        tempoAtividadeMeses: Number(document.getElementById('cliente-tempo').value),
        inadimplenciaInterna: document.getElementById('cliente-inad-interna').checked,
        inadimplenciaMercado: document.getElementById('cliente-inad-mercado').checked
    };

    try {
        if (id) {
            await apiFetch(`/api/clientes/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
            showToast('Cliente atualizado com sucesso!');
        } else {
            await apiFetch('/api/clientes', { method: 'POST', body: JSON.stringify(payload) });
            showToast('Cliente cadastrado com sucesso!');
        }
        closeModal('modal-cliente');
        await carregarTudo();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function excluirCliente(id) {
    if (!confirm('Deseja realmente excluir este cliente?')) return;
    try {
        await apiFetch(`/api/clientes/${id}`, { method: 'DELETE' });
        showToast('Cliente excluído com sucesso!');
        await carregarTudo();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

// ============================================================================
// CRUD LINHAS DE CRÉDITO
// ============================================================================
function renderLinhas(lista) {
    const tbody = document.getElementById('linhas-table-body');
    if (!lista.length) {
        tbody.innerHTML = '<tr><td colspan="10" class="empty-cell">Nenhuma linha de crédito cadastrada.</td></tr>';
        return;
    }
    tbody.innerHTML = lista.map((l) => `
        <tr>
            <td>#${l.id}</td>
            <td><strong>${escapeHtml(l.nome)}</strong><div class="muted">${escapeHtml(l.descricao || '')}</div></td>
            <td>${escapeHtml(l.categoria)}</td>
            <td>${fmtNumber(l.taxaJurosMinima)}% – ${fmtNumber(l.taxaJurosMaxima)}%</td>
            <td>${l.prazoMinimoMeses} – ${l.prazoMaximoMeses}m</td>
            <td>${fmtCurrency(l.valorMinimoOperacao)} a ${fmtCurrency(l.valorMaximoOperacao)}</td>
            <td>${l.scoreMinimo}</td>
            <td><span class="badge badge-info">${l.sistemaAmortizacaoPadrao}</span></td>
            <td>${l.ativa ? '<span class="badge badge-success">Ativa</span>' : '<span class="badge badge-neutral">Inativa</span>'}</td>
            <td class="actions-cell">
                <button class="btn btn-sm btn-secondary" onclick="editarLinha(${l.id})">Editar</button>
                <button class="btn btn-sm btn-danger" onclick="excluirLinha(${l.id})">Excluir</button>
            </td>
        </tr>
    `).join('');
}

function abrirModalNovaLinha() {
    document.getElementById('form-linha').reset();
    document.getElementById('linha-id').value = '';
    document.getElementById('linha-ativa').checked = true;
    document.getElementById('modal-linha-title').textContent = 'Nova Linha de Crédito';
    openModal('modal-linha');
}

function editarLinha(id) {
    const l = state.linhas.find((item) => item.id === id);
    if (!l) return;
    document.getElementById('linha-id').value = l.id;
    document.getElementById('linha-nome').value = l.nome;
    document.getElementById('linha-categoria').value = l.categoria;
    document.getElementById('linha-descricao').value = l.descricao || '';
    document.getElementById('linha-taxa-min').value = l.taxaJurosMinima;
    document.getElementById('linha-taxa-max').value = l.taxaJurosMaxima;
    document.getElementById('linha-prazo-min').value = l.prazoMinimoMeses;
    document.getElementById('linha-prazo-max').value = l.prazoMaximoMeses;
    document.getElementById('linha-valor-min').value = l.valorMinimoOperacao;
    document.getElementById('linha-valor-max').value = l.valorMaximoOperacao;
    document.getElementById('linha-score-min').value = l.scoreMinimo;
    document.getElementById('linha-endiv-max').value = l.endividamentoMaximoPercentual;
    document.getElementById('linha-sistema').value = l.sistemaAmortizacaoPadrao;
    document.getElementById('linha-ativa').checked = Boolean(l.ativa);
    document.getElementById('modal-linha-title').textContent = `Editar Linha #${l.id}`;
    openModal('modal-linha');
}

async function salvarLinha(e) {
    e.preventDefault();
    const id = document.getElementById('linha-id').value;
    const payload = {
        nome: document.getElementById('linha-nome').value,
        categoria: document.getElementById('linha-categoria').value,
        descricao: document.getElementById('linha-descricao').value || null,
        taxaJurosMinima: Number(document.getElementById('linha-taxa-min').value),
        taxaJurosMaxima: Number(document.getElementById('linha-taxa-max').value),
        prazoMinimoMeses: Number(document.getElementById('linha-prazo-min').value),
        prazoMaximoMeses: Number(document.getElementById('linha-prazo-max').value),
        valorMinimoOperacao: Number(document.getElementById('linha-valor-min').value),
        valorMaximoOperacao: Number(document.getElementById('linha-valor-max').value),
        scoreMinimo: Number(document.getElementById('linha-score-min').value),
        endividamentoMaximoPercentual: Number(document.getElementById('linha-endiv-max').value),
        sistemaAmortizacaoPadrao: document.getElementById('linha-sistema').value,
        ativa: document.getElementById('linha-ativa').checked
    };

    try {
        if (id) {
            await apiFetch(`/api/linhas-credito/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
            showToast('Linha de crédito atualizada!');
        } else {
            await apiFetch('/api/linhas-credito', { method: 'POST', body: JSON.stringify(payload) });
            showToast('Linha de crédito criada!');
        }
        closeModal('modal-linha');
        await carregarTudo();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function excluirLinha(id) {
    if (!confirm('Deseja realmente excluir esta linha de crédito?')) return;
    try {
        await apiFetch(`/api/linhas-credito/${id}`, { method: 'DELETE' });
        showToast('Linha de crédito excluída!');
        await carregarTudo();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

// ============================================================================
// CRUD PROPOSTAS & WORKSPACE DE ANÁLISE
// ============================================================================
function renderPropostas(lista) {
    const tbody = document.getElementById('propostas-table-body');
    if (!lista.length) {
        tbody.innerHTML = '<tr><td colspan="9" class="empty-cell">Nenhuma proposta encontrada.</td></tr>';
        return;
    }
    tbody.innerHTML = lista.map((p) => `
        <tr>
            <td><strong>${escapeHtml(p.numeroProposta)}</strong></td>
            <td>${escapeHtml(p.clienteNome)}<div class="muted">${escapeHtml(p.clienteCpfCnpj)}</div></td>
            <td>${escapeHtml(p.linhaCreditoNome)}</td>
            <td>${fmtCurrency(p.valorSolicitado)}</td>
            <td>${fmtNumber(p.taxaJurosMensal)}% a.m. / ${p.prazoMeses}m<div class="muted">${p.sistemaAmortizacao}</div></td>
            <td>${fmtCurrency(p.prestacaoInicial)}</td>
            <td>${badgeRisco(p.classificacaoRisco, p.pontuacaoFinal)}</td>
            <td>${badgeStatus(p.status)}</td>
            <td class="actions-cell">
                <button class="btn btn-sm btn-primary" onclick="abrirAnaliseProposta(${p.id})">Analisar</button>
                <button class="btn btn-sm btn-secondary" onclick="editarProposta(${p.id})">Editar</button>
                <button class="btn btn-sm btn-danger" onclick="excluirProposta(${p.id})">Excluir</button>
            </td>
        </tr>
    `).join('');
}

function abrirModalNovaProposta() {
    if (!state.clientes.length || !state.linhas.length) {
        showToast('Cadastre ao menos um cliente e uma linha de crédito ativa antes.', 'error');
        return;
    }
    document.getElementById('form-proposta').reset();
    document.getElementById('proposta-id').value = '';
    document.getElementById('proposta-valor').value = 50000;
    document.getElementById('proposta-taxa').value = 1.75;
    document.getElementById('proposta-prazo').value = 24;
    document.getElementById('proposta-garantia-valor').value = 60000;
    document.getElementById('modal-proposta-title').textContent = 'Nova Proposta de Crédito';
    openModal('modal-proposta');
}

function editarProposta(id) {
    const p = state.propostas.find((item) => item.id === id);
    if (!p) return;
    document.getElementById('proposta-id').value = p.id;
    document.getElementById('proposta-cliente').value = p.clienteId;
    document.getElementById('proposta-linha').value = p.linhaCreditoId;
    document.getElementById('proposta-valor').value = p.valorSolicitado;
    document.getElementById('proposta-taxa').value = p.taxaJurosMensal;
    document.getElementById('proposta-prazo').value = p.prazoMeses;
    document.getElementById('proposta-sistema').value = p.sistemaAmortizacao;
    document.getElementById('proposta-garantia-valor').value = p.valorGarantia || 0;
    document.getElementById('proposta-garantia-tipo').value = p.tipoGarantia || '';
    document.getElementById('proposta-finalidade').value = p.finalidade || '';
    document.getElementById('proposta-observacoes').value = p.observacoes || '';
    document.getElementById('modal-proposta-title').textContent = `Editar Proposta ${p.numeroProposta}`;
    openModal('modal-proposta');
}

async function salvarProposta(e) {
    e.preventDefault();
    const id = document.getElementById('proposta-id').value;
    const payload = {
        clienteId: Number(document.getElementById('proposta-cliente').value),
        linhaCreditoId: Number(document.getElementById('proposta-linha').value),
        valorSolicitado: Number(document.getElementById('proposta-valor').value),
        taxaJurosMensal: Number(document.getElementById('proposta-taxa').value),
        prazoMeses: Number(document.getElementById('proposta-prazo').value),
        sistemaAmortizacao: document.getElementById('proposta-sistema').value,
        valorGarantia: Number(document.getElementById('proposta-garantia-valor').value || 0),
        tipoGarantia: document.getElementById('proposta-garantia-tipo').value || null,
        finalidade: document.getElementById('proposta-finalidade').value || null,
        observacoes: document.getElementById('proposta-observacoes').value || null
    };

    try {
        if (id) {
            await apiFetch(`/api/propostas/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
            showToast('Proposta atualizada e recalculada pelo motor de risco!');
        } else {
            await apiFetch('/api/propostas', { method: 'POST', body: JSON.stringify(payload) });
            showToast('Proposta criada e analisada pelo motor de risco!');
        }
        closeModal('modal-proposta');
        await carregarTudo();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function excluirProposta(id) {
    if (!confirm('Deseja realmente excluir esta proposta de crédito?')) return;
    try {
        await apiFetch(`/api/propostas/${id}`, { method: 'DELETE' });
        showToast('Proposta excluída com sucesso!');
        await carregarTudo();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function abrirAnaliseProposta(id) {
    try {
        const [p, cronograma] = await Promise.all([
            apiFetch(`/api/propostas/${id}`),
            apiFetch(`/api/propostas/${id}/cronograma`)
        ]);

        document.getElementById('analise-title').textContent = `Proposta ${p.numeroProposta} — ${p.clienteNome}`;
        document.getElementById('analise-subtitle').textContent =
            `${p.linhaCreditoNome} • ${fmtCurrency(p.valorSolicitado)} em ${p.prazoMeses}x (${p.sistemaAmortizacao})`;

        document.getElementById('analise-kpis').innerHTML = `
            <div class="kpi-card">
                <span class="kpi-label">Classificação / Nota</span>
                <div>${badgeRisco(p.classificacaoRisco, p.pontuacaoFinal)}</div>
                <span class="kpi-meta">Recomendação: ${p.recomendacaoMotor}</span>
            </div>
            <div class="kpi-card">
                <span class="kpi-label">Capacidade Líquida</span>
                <strong class="kpi-value" style="font-size:20px">${fmtCurrency(p.capacidadePagamento)}</strong>
                <span class="kpi-meta">Prestação ini.: ${fmtCurrency(p.prestacaoInicial)}</span>
            </div>
            <div class="kpi-card">
                <span class="kpi-label">Endividamento Projetado</span>
                <strong class="kpi-value" style="font-size:20px">${fmtNumber(p.endividamentoProjetado)}%</strong>
                <span class="kpi-meta">Comprometimento da renda</span>
            </div>
            <div class="kpi-card">
                <span class="kpi-label">Perda Esperada (EL)</span>
                <strong class="kpi-value" style="font-size:20px">${fmtCurrency(p.perdaEsperadaEstimada)}</strong>
                <span class="kpi-meta">Status atual: ${p.status}</span>
            </div>
        `;
        document.getElementById('analise-parecer-texto').textContent = p.parecerTecnico || 'Sem parecer gerado.';

        document.getElementById('analise-financeira-resumo').innerHTML = `
            <div class="summary-item"><span>Prestação Inicial</span><strong>${fmtCurrency(cronograma.prestacaoInicial)}</strong></div>
            <div class="summary-item"><span>Total de Juros</span><strong>${fmtCurrency(cronograma.totalJuros)}</strong></div>
            <div class="summary-item"><span>Valor Total</span><strong>${fmtCurrency(cronograma.valorTotalOperacao)}</strong></div>
            <div class="summary-item"><span>Taxa Anual Eq.</span><strong>${fmtNumber(cronograma.taxaAnualEquivalente)}% a.a.</strong></div>
            <div class="summary-item"><span>CET Estimado</span><strong>${fmtNumber(cronograma.cetAnualEstimado)}% a.a.</strong></div>
        `;

        document.getElementById('analise-cronograma-body').innerHTML = cronograma.parcelas.map((par) => `
            <tr>
                <td>${par.numero}</td>
                <td>${fmtDate(par.dataVencimento)}</td>
                <td>${fmtCurrency(par.saldoDevedor)}</td>
                <td>${fmtCurrency(par.amortizacao)}</td>
                <td>${fmtCurrency(par.juros)}</td>
                <td><strong>${fmtCurrency(par.prestacao)}</strong></td>
                <td>${fmtCurrency(par.saldoRestante)}</td>
            </tr>
        `).join('');

        document.getElementById('delib-proposta-id').value = p.id;
        document.getElementById('delib-status').value = p.status === 'EM_ANALISE' ? p.recomendacaoMotor : p.status;
        document.getElementById('delib-parecer').value = '';

        ativarAba('tab-risco');
        openModal('modal-analise');
    } catch (err) {
        showToast('Erro ao abrir análise: ' + err.message, 'error');
    }
}

async function registrarDeliberacao(e) {
    e.preventDefault();
    const id = document.getElementById('delib-proposta-id').value;
    const payload = {
        status: document.getElementById('delib-status').value,
        parecerAnalista: document.getElementById('delib-parecer').value
    };
    try {
        await apiFetch(`/api/propostas/${id}/status`, { method: 'PATCH', body: JSON.stringify(payload) });
        showToast('Deliberação registrada com sucesso!');
        closeModal('modal-analise');
        await carregarTudo();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

// ============================================================================
// SIMULADOR FINANCEIRO
// ============================================================================
async function executarSimulacao(e) {
    e.preventDefault();
    const payload = {
        valorFinanciado: Number(document.getElementById('sim-valor').value),
        taxaJurosMensal: Number(document.getElementById('sim-taxa').value),
        prazoMeses: Number(document.getElementById('sim-prazo').value),
        sistemaAmortizacao: document.getElementById('sim-sistema').value
    };

    try {
        const res = await apiFetch('/api/propostas/simular', {
            method: 'POST',
            body: JSON.stringify(payload)
        });

        document.getElementById('sim-badge-sistema').textContent = res.sistemaAmortizacao;
        document.getElementById('simulador-resumo').innerHTML = `
            <div class="summary-item"><span>Prestação Inicial</span><strong>${fmtCurrency(res.prestacaoInicial)}</strong></div>
            <div class="summary-item"><span>Total de Juros</span><strong>${fmtCurrency(res.totalJuros)}</strong></div>
            <div class="summary-item"><span>Valor Total Pago</span><strong>${fmtCurrency(res.valorTotalOperacao)}</strong></div>
            <div class="summary-item"><span>Taxa Anual Eq.</span><strong>${fmtNumber(res.taxaAnualEquivalente)}% a.a.</strong></div>
            <div class="summary-item"><span>CET Estimado</span><strong>${fmtNumber(res.cetAnualEstimado)}% a.a.</strong></div>
            <div class="summary-item"><span>IOF + Seguro Est.</span><strong>${fmtCurrency(Number(res.iofEstimado) + Number(res.seguroEstimado))}</strong></div>
        `;

        document.getElementById('simulador-parcelas-body').innerHTML = res.parcelas.map((par) => `
            <tr>
                <td>${par.numero}</td>
                <td>${fmtDate(par.dataVencimento)}</td>
                <td>${fmtCurrency(par.saldoDevedor)}</td>
                <td>${fmtCurrency(par.amortizacao)}</td>
                <td>${fmtCurrency(par.juros)}</td>
                <td><strong>${fmtCurrency(par.prestacao)}</strong></td>
                <td>${fmtCurrency(par.saldoRestante)}</td>
            </tr>
        `).join('');
        document.getElementById('simulador-tabela-card').style.display = 'block';
    } catch (err) {
        showToast(err.message, 'error');
    }
}

function ativarAba(tabId) {
    document.querySelectorAll('.tab-btn').forEach((b) => b.classList.toggle('active', b.dataset.tab === tabId));
    document.querySelectorAll('.tab-pane').forEach((p) => p.classList.toggle('active', p.id === tabId));
}

function escapeHtml(str) {
    return String(str ?? '')
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;');
}

// ============================================================================
// INICIALIZAÇÃO E EVENTOS
// ============================================================================
document.addEventListener('DOMContentLoaded', () => {
    document.querySelectorAll('.nav-item[data-view]').forEach((btn) => {
        btn.addEventListener('click', () => switchView(btn.dataset.view));
    });

    document.querySelectorAll('[data-close]').forEach((btn) => {
        btn.addEventListener('click', () => closeModal(btn.dataset.close));
    });

    document.querySelectorAll('.tab-btn').forEach((btn) => {
        btn.addEventListener('click', () => ativarAba(btn.dataset.tab));
    });

    document.getElementById('btn-refresh').addEventListener('click', carregarTudo);
    document.getElementById('btn-quick-proposta').addEventListener('click', abrirModalNovaProposta);
    document.getElementById('btn-nova-proposta').addEventListener('click', abrirModalNovaProposta);
    document.getElementById('btn-novo-cliente').addEventListener('click', abrirModalNovoCliente);
    document.getElementById('btn-nova-linha').addEventListener('click', abrirModalNovaLinha);

    document.getElementById('form-cliente').addEventListener('submit', salvarCliente);
    document.getElementById('form-linha').addEventListener('submit', salvarLinha);
    document.getElementById('form-proposta').addEventListener('submit', salvarProposta);
    document.getElementById('form-deliberacao').addEventListener('submit', registrarDeliberacao);
    document.getElementById('form-simulador').addEventListener('submit', executarSimulacao);

    document.getElementById('btn-buscar-clientes').addEventListener('click', async () => {
        const nome = document.getElementById('filter-cliente-nome').value.trim();
        const url = nome ? `/api/clientes?nome=${encodeURIComponent(nome)}` : '/api/clientes';
        try {
            renderClientes(await apiFetch(url));
        } catch (err) {
            showToast(err.message, 'error');
        }
    });

    document.getElementById('btn-filtrar-propostas').addEventListener('click', async () => {
        const status = document.getElementById('filter-proposta-status').value;
        const clienteId = document.getElementById('filter-proposta-cliente').value;
        const params = new URLSearchParams();
        if (status) params.append('status', status);
        if (clienteId) params.append('clienteId', clienteId);
        const query = params.toString() ? `?${params.toString()}` : '';
        try {
            renderPropostas(await apiFetch(`/api/propostas${query}`));
        } catch (err) {
            showToast(err.message, 'error');
        }
    });

    carregarTudo();
});
