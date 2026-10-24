package com.backendestagio.Obras.controller;

import com.backendestagio.Obras.config.AutenticacaoHelper;
import com.backendestagio.Obras.dto.UsuarioRequest;
import com.backendestagio.Obras.model.Usuario;
import com.backendestagio.Obras.service.UsuarioService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

// Gestão de usuários é exclusiva do admin — nenhuma ação aqui é liberada ao cliente.
@RestController
@RequestMapping("/usuarios")
@CrossOrigin(origins = "http://localhost:5173")
public class UsuarioController
{
    private final UsuarioService usuarioService;
    private final AutenticacaoHelper autenticacaoHelper;

    public UsuarioController(UsuarioService usuarioService, AutenticacaoHelper autenticacaoHelper)
    {
        this.usuarioService = usuarioService;
        this.autenticacaoHelper = autenticacaoHelper;
    }

    @GetMapping
    public ResponseEntity<?> listar(Authentication authentication)
    {
        ResponseEntity<String> negado = autenticacaoHelper.exigirAdmin(authentication);
        if (negado != null) return negado;
        return ResponseEntity.ok(usuarioService.listarTodos());
    }

    @PostMapping
    public ResponseEntity<?> criar(Authentication authentication, @RequestBody UsuarioRequest request) {
        ResponseEntity<String> negado = autenticacaoHelper.exigirAdmin(authentication);
        if (negado != null) return negado;

        if (request.getNome() == null || request.getNome().isBlank() ||
                request.getSobrenome() == null || request.getSobrenome().isBlank() ||
                request.getEmail() == null || request.getEmail().isBlank() ||
                request.getSenha() == null || request.getSenha().isBlank() ||
                request.getPerfil() == null || request.getPerfil().isBlank()) {
            return ResponseEntity.badRequest().body("Campos obrigatórios não preenchidos.");
        }
        if ("Cliente".equalsIgnoreCase(request.getPerfil()) &&
                (request.getTelefone() == null || request.getTelefone().isBlank())) {
            return ResponseEntity.badRequest().body("Telefone é obrigatório para clientes (envio de WhatsApp).");
        }

        return usuarioService.criarUsuario(request)
                .map(erro -> ResponseEntity.status(409).body(erro))
                .orElse(ResponseEntity.ok().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> atualizar(Authentication authentication, @PathVariable Long id, @RequestBody UsuarioRequest request) {
        ResponseEntity<String> negado = autenticacaoHelper.exigirAdmin(authentication);
        if (negado != null) return negado;

        if ("Cliente".equalsIgnoreCase(request.getPerfil()) &&
                (request.getTelefone() == null || request.getTelefone().isBlank())) {
            return ResponseEntity.badRequest().body("Telefone é obrigatório para clientes (envio de WhatsApp).");
        }

        return usuarioService.atualizarUsuario(id, request)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletar(Authentication authentication, @PathVariable Long id) {
        ResponseEntity<String> negado = autenticacaoHelper.exigirAdmin(authentication);
        if (negado != null) return negado;

        try {
            if (usuarioService.deletarUsuario(id)) {
                return ResponseEntity.ok().build();
            }
            return ResponseEntity.notFound().build();
        } catch (RuntimeException e) {
            return ResponseEntity.status(409).body(e.getMessage());
        }
    }
}
