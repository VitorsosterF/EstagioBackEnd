package com.backendestagio.Obras.controller;

import com.backendestagio.Obras.config.AutenticacaoHelper;
import com.backendestagio.Obras.dto.UsuarioRequest;
import com.backendestagio.Obras.model.Usuario;
import com.backendestagio.Obras.service.UsuarioService;
import com.backendestagio.Obras.validacao.Validador;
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

        String erro = Validador.validarUsuario(request, true);
        if (erro != null) return ResponseEntity.badRequest().body(erro);

        return usuarioService.criarUsuario(request)
                .map(conflito -> ResponseEntity.status(409).body(conflito))
                .orElse(ResponseEntity.ok().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> atualizar(Authentication authentication, @PathVariable Long id, @RequestBody UsuarioRequest request) {
        ResponseEntity<String> negado = autenticacaoHelper.exigirAdmin(authentication);
        if (negado != null) return negado;

        String erro = Validador.validarUsuario(request, false);
        if (erro != null) return ResponseEntity.badRequest().body(erro);
        if (usuarioService.emailEmUsoPorOutro(request.getEmail(), id)) {
            return ResponseEntity.status(409).body("Email já cadastrado.");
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
