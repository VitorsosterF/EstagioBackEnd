package com.backendestagio.Obras.controller;

import com.backendestagio.Obras.config.AutenticacaoHelper;
import com.backendestagio.Obras.dto.ObraRequest;
import com.backendestagio.Obras.model.Obra;
import com.backendestagio.Obras.model.Usuario;
import com.backendestagio.Obras.service.ObraService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@RestController
@RequestMapping("/obras")
@CrossOrigin(origins = "http://localhost:5173") //pq o front ta na porta padrão
public class ObraController {

    private final ObraService obraService;
    private final ObjectMapper objectMapper;
    private final AutenticacaoHelper autenticacaoHelper;

    public ObraController(ObraService obraService, ObjectMapper objectMapper, AutenticacaoHelper autenticacaoHelper)
    {
        this.obraService = obraService;
        this.objectMapper = objectMapper;
        this.autenticacaoHelper = autenticacaoHelper;
    }

    // Admin vê todas as obras; o cliente vê apenas as obras em que ele é o
    // responsável.
    @GetMapping
    public ResponseEntity<?> listar(Authentication authentication)
    {
        Usuario usuario = autenticacaoHelper.usuarioLogado(authentication);
        if (usuario == null) return ResponseEntity.status(401).build();

        if (autenticacaoHelper.ehAdmin(usuario)) {
            return ResponseEntity.ok(obraService.listarTodas());
        }
        return ResponseEntity.ok(obraService.listarPorCliente(usuario.getId()));
    }

    // Cliente só acessa o detalhe de uma obra que seja dele.
    @GetMapping("/{id}")
    public ResponseEntity<?> buscarPorId(Authentication authentication, @PathVariable Long id) {
        Usuario usuario = autenticacaoHelper.usuarioLogado(authentication);
        if (usuario == null) return ResponseEntity.status(401).build();

        return obraService.buscarPorId(id)
                .<ResponseEntity<?>>map(obra -> {
                    if (!autenticacaoHelper.ehAdmin(usuario) &&
                            (obra.getCliente() == null || !obra.getCliente().getId().equals(usuario.getId()))) {
                        return ResponseEntity.status(403).body("Você não tem acesso a esta obra.");
                    }
                    return ResponseEntity.ok(obra);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<?> criar(
            Authentication authentication,
            @RequestPart("obra") String obraJson,
            @RequestPart(value = "imagem", required = false) MultipartFile imagem) throws IOException {

        ResponseEntity<String> negado = autenticacaoHelper.exigirAdmin(authentication);
        if (negado != null) return negado;

        ObraRequest obra = objectMapper.readValue(obraJson, ObraRequest.class);

        // Status não é exigido na criação: o service sempre começa em "Não iniciada".
        if (faltaCampoObrigatorio(obra)) {
            return ResponseEntity.badRequest().body("Campos obrigatórios não preenchidos.");
        }

        try {
            return ResponseEntity.ok(obraService.criar(obra, imagem));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }


    @PutMapping(value = "/{id}", consumes = "multipart/form-data")
    public ResponseEntity<?> atualizar(
            Authentication authentication,
            @PathVariable Long id,
            @RequestPart("obra") String obraJson,
            @RequestPart(value = "imagem", required = false) MultipartFile imagem) throws IOException {

        ResponseEntity<String> negado = autenticacaoHelper.exigirAdmin(authentication);
        if (negado != null) return negado;

        ObraRequest obraAtualizada = objectMapper.readValue(obraJson, ObraRequest.class);

        if (faltaCampoObrigatorio(obraAtualizada) ||
                obraAtualizada.getStatus() == null || obraAtualizada.getStatus().isBlank()) {
            return ResponseEntity.badRequest().body("Campos obrigatórios não preenchidos.");
        }

        try {
            return obraService.atualizar(id, obraAtualizada, imagem)
                    .<ResponseEntity<?>>map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (IllegalStateException e) {
            return ResponseEntity.status(409).body(e.getMessage());
        }
    }

    // Complemento e descrição são opcionais na model, então não entram aqui.
    private boolean faltaCampoObrigatorio(ObraRequest obra)
    {
        return obra.getNome() == null || obra.getNome().isBlank() ||
                obra.getRua() == null || obra.getRua().isBlank() ||
                obra.getNumero() == null || obra.getNumero().isBlank() ||
                obra.getClienteId() == null;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletar(Authentication authentication, @PathVariable Long id) {
        ResponseEntity<String> negado = autenticacaoHelper.exigirAdmin(authentication);
        if (negado != null) return negado;

        try {
            if (obraService.deletar(id)) {
                return ResponseEntity.ok().build();
            }
            return ResponseEntity.notFound().build();
        } catch (IllegalStateException e) {
            return ResponseEntity.status(409).body(e.getMessage());
        }
    }
}
