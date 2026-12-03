package com.backendestagio.Obras.service;

import com.backendestagio.Obras.model.Template;
import com.backendestagio.Obras.repository.NotificacaoRepository;
import com.backendestagio.Obras.repository.TemplateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TemplateServiceTest {

    private TemplateRepository templateRepository;
    private NotificacaoRepository notificacaoRepository;
    private TemplateService templateService;
    private final Template template = new Template();

    @BeforeEach
    void configurar() {
        templateRepository = mock(TemplateRepository.class);
        notificacaoRepository = mock(NotificacaoRepository.class);
        templateService = new TemplateService(templateRepository, notificacaoRepository);
        when(templateRepository.findById(5L)).thenReturn(Optional.of(template));
    }

    @Test
    void naoExcluiTemplateComNotificacoes() {
        when(notificacaoRepository.existsByTemplateId(5L)).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> templateService.deletar(5L));
        verify(templateRepository, never()).delete(template);
    }

    @Test
    void excluiTemplateSemNotificacoes() {
        when(notificacaoRepository.existsByTemplateId(5L)).thenReturn(false);

        assertTrue(templateService.deletar(5L));
        verify(templateRepository).delete(template);
    }
}
