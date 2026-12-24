package br.com.oficinatrack.cliente.adapter.in.web;

import br.com.oficinatrack.cliente.adapter.in.web.dto.AtualizarClienteRequest;
import br.com.oficinatrack.cliente.adapter.in.web.dto.CadastrarClienteRequest;
import br.com.oficinatrack.cliente.adapter.in.web.dto.ClienteResponse;
import br.com.oficinatrack.cliente.application.port.in.AtualizarClienteCommand;
import br.com.oficinatrack.cliente.application.port.in.CadastrarClienteCommand;
import br.com.oficinatrack.cliente.application.port.in.ClienteResult;
import org.mapstruct.Mapper;

import java.util.List;

/**
 * Converte o contrato HTTP de clientes nos comandos e resultados dos casos de uso.
 */
@Mapper(componentModel = "spring")
interface ClienteWebMapper {

    CadastrarClienteCommand paraComando(CadastrarClienteRequest request);

    AtualizarClienteCommand paraComando(AtualizarClienteRequest request);

    ClienteResponse paraResposta(ClienteResult cliente);

    List<ClienteResponse> paraRespostas(List<ClienteResult> clientes);
}
