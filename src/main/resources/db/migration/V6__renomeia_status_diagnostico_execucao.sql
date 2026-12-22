-- HU-12.2: os status passam a usar os nomes do requisito da Fase 2 (Diagnóstico e Execução).
UPDATE ordens_servico SET status = 'DIAGNOSTICO' WHERE status = 'EM_DIAGNOSTICO';
UPDATE ordens_servico SET status = 'EXECUCAO' WHERE status = 'EM_EXECUCAO';

UPDATE historico_status_ordem_servico SET status_anterior = 'DIAGNOSTICO' WHERE status_anterior = 'EM_DIAGNOSTICO';
UPDATE historico_status_ordem_servico SET status_anterior = 'EXECUCAO' WHERE status_anterior = 'EM_EXECUCAO';
UPDATE historico_status_ordem_servico SET status_novo = 'DIAGNOSTICO' WHERE status_novo = 'EM_DIAGNOSTICO';
UPDATE historico_status_ordem_servico SET status_novo = 'EXECUCAO' WHERE status_novo = 'EM_EXECUCAO';
