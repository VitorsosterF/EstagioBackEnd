package com.backendestagio.Obras.service;

import com.backendestagio.Obras.dto.ObraRequest;
import com.backendestagio.Obras.model.Obra;
import com.backendestagio.Obras.model.Usuario;
import com.backendestagio.Obras.repository.ObraRepository;
import com.backendestagio.Obras.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Regras de negócio da obra, sem banco: status nasce "Não iniciada", transições
// seguem o diagrama de estados e o responsável precisa ter perfil Cliente.
class ObraServiceTest {

    private ObraRepository obraRepository;
    private UsuarioRepository usuarioRepository;
    private NotificacaoService notificacaoService;
    private ObraService obraService;

    @BeforeEach
    void configurar() {
        obraRepository = mock(ObraRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        notificacaoService = mock(NotificacaoService.class);
        obraService = new ObraService(obraRepository, usuarioRepository,
                mock(FileStorageService.class), notificacaoService);

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario(1L, "Cliente")));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(usuario(2L, "Admin")));
        when(obraRepository.save(any(Obra.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void criarSempreComecaEmNaoIniciada() throws Exception {
        Obra criada = obraService.criar(request(1L, "Concluída"), null);
        assertEquals("Não iniciada", criada.getStatus());
    }

    @Test
    void criarRejeitaResponsavelQueNaoEhCliente() {
        assertThrows(IllegalArgumentException.class, () -> obraService.criar(request(2L, null), null));
    }

    @ParameterizedTest
    @CsvSource({
            "Não iniciada, Em andamento",
            "Em andamento, Pausada",
            "Pausada, Em andamento",
            "Em andamento, Concluída",
            "Pausada, Pausada"
    })
    void transicaoPermitidaSalvaENotificaQuandoMuda(String atual, String novo) throws Exception {
        when(obraRepository.findById(10L)).thenReturn(Optional.of(obra(atual)));

        Obra salva = obraService.atualizar(10L, request(1L, novo), null).orElseThrow();

        assertEquals(novo, salva.getStatus());
        verify(notificacaoService, times(atual.equals(novo) ? 0 : 1)).criarNotificacaoAutomatica(salva);
    }

    @ParameterizedTest
    @CsvSource({
            "Não iniciada, Pausada",
            "Não iniciada, Concluída",
            "Pausada, Concluída",
            "Em andamento, Não iniciada",
            "Concluída, Em andamento",
            "Concluída, Pausada"
    })
    void transicaoNaoPermitidaEhRejeitada(String atual, String novo) {
        when(obraRepository.findById(10L)).thenReturn(Optional.of(obra(atual)));

        assertThrows(IllegalStateException.class, () -> obraService.atualizar(10L, request(1L, novo), null));
        verify(obraRepository, never()).save(any());
        verifyNoInteractions(notificacaoService);
    }

    @Test
    void obraPodeAlternarEntreAndamentoEPausadaVariasVezes() throws Exception {
        Obra obra = obra("Em andamento");
        when(obraRepository.findById(10L)).thenReturn(Optional.of(obra));

        for (String status : new String[]{"Pausada", "Em andamento", "Pausada", "Em andamento", "Concluída"}) {
            obraService.atualizar(10L, request(1L, status), null);
        }

        assertEquals("Concluída", obra.getStatus());
        verify(notificacaoService, times(5)).criarNotificacaoAutomatica(obra);
    }

    @Test
    void statusDesconhecidoEhDadoInvalido() {
        when(obraRepository.findById(10L)).thenReturn(Optional.of(obra("Em andamento")));
        assertThrows(IllegalArgumentException.class, () -> obraService.atualizar(10L, request(1L, "Cancelada"), null));
    }

    private static Usuario usuario(Long id, String perfil) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setNome("Fulano");
        usuario.setSobrenome("Teste");
        usuario.setPerfil(perfil);
        return usuario;
    }

    private static Obra obra(String status) {
        Obra obra = new Obra();
        obra.setId(10L);
        obra.setNome("Obra teste");
        obra.setRua("Rua A");
        obra.setNumero("1");
        obra.setStatus(status);
        return obra;
    }

    private static ObraRequest request(Long clienteId, String status) {
        ObraRequest request = new ObraRequest();
        request.setNome("Obra teste");
        request.setRua("Rua A");
        request.setNumero("1");
        request.setClienteId(clienteId);
        request.setStatus(status);
        return request;
    }
}
