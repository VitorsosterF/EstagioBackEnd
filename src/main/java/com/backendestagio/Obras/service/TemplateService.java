package com.backendestagio.Obras.service;

import com.backendestagio.Obras.model.Template;
import com.backendestagio.Obras.repository.NotificacaoRepository;
import com.backendestagio.Obras.repository.TemplateRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.LinkedHashSet;

@Service
public class TemplateService {

    private final TemplateRepository templateRepository;
    private final NotificacaoRepository notificacaoRepository;
    private static final Pattern PADRAO_VARIAVEL = Pattern.compile("\\{(\\w+)\\}");

    public TemplateService(TemplateRepository templateRepository, NotificacaoRepository notificacaoRepository) {
        this.templateRepository = templateRepository;
        this.notificacaoRepository = notificacaoRepository;
    }

    private String extrairVariaveis(String corpo) {
        LinkedHashSet<String> encontradas = new LinkedHashSet<>();
        Matcher matcher = PADRAO_VARIAVEL.matcher(corpo);
        while (matcher.find()) {
            encontradas.add(matcher.group(1));
        }
        return String.join(", ", encontradas);
    }

    public List<Template> listarTodos() {
        return templateRepository.findAll();
    }

    public Optional<Template> buscarPorId(Long id) {
        return templateRepository.findById(id);
    }

    public Template criar(Template template) {
        template.setVariaveis(extrairVariaveis(template.getCorpo()));
        if (template.isPadraoNotificacaoStatus()) {
            limparPadraoAnterior(null);
        }
        return templateRepository.save(template);
    }

    public Optional<Template> atualizar(Long id, Template templateAtualizado) {
        return templateRepository.findById(id).map(template -> {
            template.setTitulo(templateAtualizado.getTitulo());
            template.setTipo(templateAtualizado.getTipo());
            template.setCorpo(templateAtualizado.getCorpo());
            template.setVariaveis(extrairVariaveis(templateAtualizado.getCorpo()));
            if (templateAtualizado.isPadraoNotificacaoStatus()) {
                limparPadraoAnterior(id);
            }
            template.setPadraoNotificacaoStatus(templateAtualizado.isPadraoNotificacaoStatus());
            return templateRepository.save(template);
        });
    }

    // Só um template pode ser o padrão de notificação de status por vez.
    private void limparPadraoAnterior(Long idExcluir) {
        templateRepository.findByPadraoNotificacaoStatusTrue().ifPresent(atual -> {
            if (idExcluir == null || !atual.getId().equals(idExcluir)) {
                atual.setPadraoNotificacaoStatus(false);
                templateRepository.save(atual);
            }
        });
    }

    // Mesmo tratamento da obra: notificação guarda FK para o template, então ele
    // só pode ser excluído depois que as notificações que o usam forem removidas.
    public boolean deletar(Long id) {
        return templateRepository.findById(id).map(template -> {
            if (notificacaoRepository.existsByTemplateId(id)) {
                throw new IllegalStateException("Template possui notificações associadas e não pode ser excluído.");
            }
            templateRepository.delete(template);
            return true;
        }).orElse(false);
    }
}