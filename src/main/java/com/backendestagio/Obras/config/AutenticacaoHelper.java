package com.backendestagio.Obras.config;

import com.backendestagio.Obras.model.Usuario;
import com.backendestagio.Obras.repository.UsuarioRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

// Centraliza a resolução do usuário logado (o JwtFilter põe o email no subject
// do token) e a checagem de perfil, para os controllers aplicarem as regras de
// acesso sem repetir a mesma busca. Mesmo padrão já usado no NotificacaoController.
@Component
public class AutenticacaoHelper {

    private final UsuarioRepository usuarioRepository;

    public AutenticacaoHelper(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public Usuario usuarioLogado(Authentication authentication) {
        if (authentication == null) return null;
        return usuarioRepository.findByEmail(authentication.getName()).orElse(null);
    }

    public boolean ehAdmin(Usuario usuario) {
        return usuario != null && "Admin".equalsIgnoreCase(usuario.getPerfil());
    }

    // Devolve a resposta de erro quando o usuário não é admin, ou null quando ele
    // pode prosseguir — para controllers com ações restritas a administrador.
    public ResponseEntity<String> exigirAdmin(Authentication authentication) {
        Usuario usuario = usuarioLogado(authentication);
        if (usuario == null) {
            return ResponseEntity.status(401).body("Não autenticado.");
        }
        if (!ehAdmin(usuario)) {
            return ResponseEntity.status(403).body("Apenas administradores podem realizar esta ação.");
        }
        return null;
    }
}
