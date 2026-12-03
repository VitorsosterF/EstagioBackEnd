package com.backendestagio.Obras.controller;

import com.backendestagio.Obras.config.AutenticacaoHelper;
import com.backendestagio.Obras.model.Template;
import com.backendestagio.Obras.service.TemplateService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

// Templates são gerenciados apenas pelo admin — o cliente não consome esses
// endpoints (a resolução das variáveis no disparo automático é feita no service).
@RestController
@RequestMapping("/templates")
@CrossOrigin(origins = "http://localhost:5173")
public class TemplateController {

    private final TemplateService templateService;
    private final AutenticacaoHelper autenticacaoHelper;

    public TemplateController(TemplateService templateService, AutenticacaoHelper autenticacaoHelper) {
        this.templateService = templateService;
        this.autenticacaoHelper = autenticacaoHelper;
    }

    @GetMapping
    public ResponseEntity<?> listar(Authentication authentication) {
        ResponseEntity<String> negado = autenticacaoHelper.exigirAdmin(authentication);
        if (negado != null) return negado;
        return ResponseEntity.ok(templateService.listarTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> buscarPorId(Authentication authentication, @PathVariable Long id) {
        ResponseEntity<String> negado = autenticacaoHelper.exigirAdmin(authentication);
        if (negado != null) return negado;

        return templateService.buscarPorId(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> criar(Authentication authentication, @RequestBody Template template) {
        ResponseEntity<String> negado = autenticacaoHelper.exigirAdmin(authentication);
        if (negado != null) return negado;

        if (faltaCampoObrigatorio(template)) {
            return ResponseEntity.badRequest().body("Campos obrigatórios não preenchidos.");
        }
        return ResponseEntity.ok(templateService.criar(template));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> atualizar(Authentication authentication, @PathVariable Long id, @RequestBody Template templateAtualizado) {
        ResponseEntity<String> negado = autenticacaoHelper.exigirAdmin(authentication);
        if (negado != null) return negado;

        if (faltaCampoObrigatorio(templateAtualizado)) {
            return ResponseEntity.badRequest().body("Campos obrigatórios não preenchidos.");
        }
        return templateService.atualizar(id, templateAtualizado)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletar(Authentication authentication, @PathVariable Long id) {
        ResponseEntity<String> negado = autenticacaoHelper.exigirAdmin(authentication);
        if (negado != null) return negado;

        try {
            if (templateService.deletar(id)) {
                return ResponseEntity.ok().build();
            }
            return ResponseEntity.notFound().build();
        } catch (IllegalStateException e) {
            return ResponseEntity.status(409).body(e.getMessage());
        }
    }

    private boolean faltaCampoObrigatorio(Template template) {
        return template.getTitulo() == null || template.getTitulo().isBlank() ||
                template.getTipo() == null || template.getTipo().isBlank() ||
                template.getCorpo() == null || template.getCorpo().isBlank();
    }
}
