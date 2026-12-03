package com.backendestagio.Obras.service;

import com.backendestagio.Obras.dto.ObraRequest;
import com.backendestagio.Obras.model.Obra;
import com.backendestagio.Obras.model.Usuario;
import com.backendestagio.Obras.repository.ObraRepository;
import com.backendestagio.Obras.repository.UsuarioRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class ObraService
{
    public static final String STATUS_INICIAL = "Não iniciada";

    // Regra do diagrama de estados: toda obra nasce "Não iniciada", passa para
    // "Em andamento", pode alternar com "Pausada" quantas vezes precisar e, uma
    // vez "Concluída", não muda mais de status.
    private static final Map<String, Set<String>> TRANSICOES_PERMITIDAS = Map.of(
            "Não iniciada", Set.of("Em andamento"),
            "Em andamento", Set.of("Pausada", "Concluída"),
            "Pausada", Set.of("Em andamento"),
            "Concluída", Set.of()
    );

    private final ObraRepository obraRepository;
    private final UsuarioRepository usuarioRepository;
    private final FileStorageService fileStorageService;
    private final NotificacaoService notificacaoService;

    public ObraService(ObraRepository obraRepository,
                        UsuarioRepository usuarioRepository,
                        FileStorageService fileStorageService,
                        NotificacaoService notificacaoService)
    {
        this.obraRepository = obraRepository;
        this.usuarioRepository = usuarioRepository;
        this.fileStorageService = fileStorageService;
        this.notificacaoService = notificacaoService;
    }

    public List<Obra> listarTodas()
    {
        return obraRepository.findAll();
    }

    public List<Obra> listarPorCliente(Long clienteId)
    {
        return obraRepository.findByClienteId(clienteId);
    }

    public Optional<Obra> buscarPorId(Long id)
    {
        return obraRepository.findById(id);
    }

    public Obra criar(ObraRequest request, MultipartFile imagem) throws IOException
    {
        Usuario cliente = buscarCliente(request.getClienteId());

        Obra obra = new Obra();
        obra.setNome(request.getNome());
        obra.setRua(request.getRua());
        obra.setNumero(request.getNumero());
        obra.setComplemento(request.getComplemento());
        obra.setCliente(cliente);
        // Status informado na criação é ignorado: toda obra nasce "Não iniciada".
        obra.setStatus(STATUS_INICIAL);
        obra.setDescricao(request.getDescricao());

        if (imagem != null && !imagem.isEmpty()) {
            obra.setImagemUrl(fileStorageService.salvar(imagem));
        }
        return obraRepository.save(obra);
    }

    public Optional<Obra> atualizar(Long id, ObraRequest request, MultipartFile imagem) throws IOException
    {
        return obraRepository.findById(id).map(obra -> {
            Usuario cliente = buscarCliente(request.getClienteId());
            String statusAnterior = obra.getStatus();
            validarTransicao(statusAnterior, request.getStatus());

            obra.setNome(request.getNome());
            obra.setRua(request.getRua());
            obra.setNumero(request.getNumero());
            obra.setComplemento(request.getComplemento());
            obra.setCliente(cliente);
            obra.setStatus(request.getStatus());
            obra.setDescricao(request.getDescricao());

            if (imagem != null && !imagem.isEmpty()) {
                fileStorageService.deletar(obra.getImagemUrl());
                try {
                    obra.setImagemUrl(fileStorageService.salvar(imagem));
                } catch (IOException e) {
                    throw new RuntimeException("Erro ao salvar imagem.", e);
                }
            }

            Obra obraSalva = obraRepository.save(obra);

            if (!statusAnterior.equals(obraSalva.getStatus())) {
                notificacaoService.criarNotificacaoAutomatica(obraSalva);
            }

            return obraSalva;
        });
    }

    public boolean deletar(Long id)
    {
        return obraRepository.findById(id).map(obra -> {
            try {
                obraRepository.delete(obra);
                obraRepository.flush();
            } catch (DataIntegrityViolationException e) {
                throw new IllegalStateException("Obra possui notificações associadas e não pode ser excluída.");
            }
            fileStorageService.deletar(obra.getImagemUrl());
            return true;
        }).orElse(false);
    }

    // Status desconhecido é erro de dado (400); transição fora da regra é
    // conflito com o estado atual da obra (409). Manter o status é sempre válido.
    private void validarTransicao(String statusAnterior, String novoStatus)
    {
        if (!TRANSICOES_PERMITIDAS.containsKey(novoStatus)) {
            throw new IllegalArgumentException("Status inválido: " + novoStatus + ".");
        }
        if (novoStatus.equals(statusAnterior)) {
            return;
        }
        Set<String> permitidos = TRANSICOES_PERMITIDAS.getOrDefault(statusAnterior, Set.of());
        if (!permitidos.contains(novoStatus)) {
            throw new IllegalStateException("Transição de status não permitida: de \"" + statusAnterior +
                    "\" para \"" + novoStatus + "\".");
        }
    }

    private Usuario buscarCliente(Long clienteId)
    {
        Usuario usuario = usuarioRepository.findById(clienteId)
                .orElseThrow(() -> new IllegalArgumentException("Cliente informado não existe."));
        if (!"Cliente".equalsIgnoreCase(usuario.getPerfil())) {
            throw new IllegalArgumentException("O usuário informado não tem perfil Cliente.");
        }
        return usuario;
    }
}
