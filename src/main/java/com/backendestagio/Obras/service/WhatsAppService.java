package com.backendestagio.Obras.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

// Cliente HTTP para o serviço Node do open-wa (EASY API), que roda à parte e
// envia as mensagens pelo WhatsApp Web. Mantido isolado de propósito: trocar o
// open-wa pela API oficial (WhatsApp Cloud) depois é só reescrever esta classe.
@Service
public class WhatsAppService {

    private static final Logger logger = LoggerFactory.getLogger(WhatsAppService.class);

    private final boolean habilitado;
    private final String apiKey;
    private final String sendPath;
    private final String cabecalhoApiKey;
    private final String codigoPais;
    private final RestClient restClient;

    public WhatsAppService(
            @Value("${openwa.enabled:false}") boolean habilitado,
            @Value("${openwa.base-url:http://localhost:8002}") String baseUrl,
            @Value("${openwa.api-key:}") String apiKey,
            @Value("${openwa.send-path:/api/sendText}") String sendPath,
            @Value("${openwa.api-key-header:X-API-Key}") String cabecalhoApiKey,
            @Value("${openwa.default-country-code:55}") String codigoPais) {
        this.habilitado = habilitado;
        this.apiKey = apiKey;
        this.sendPath = sendPath;
        this.cabecalhoApiKey = cabecalhoApiKey;
        this.codigoPais = codigoPais;
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    // Formata um telefone brasileiro para o padrão do WhatsApp: só dígitos, com
    // DDI, terminado em @c.us. Acrescenta o código do país quando o número tem no
    // máximo 11 dígitos (DDD + número); acima disso assume que o DDI já veio.
    public String formatarNumero(String telefone) {
        if (telefone == null) return null;
        String digitos = telefone.replaceAll("\\D", "");
        if (digitos.isBlank()) return null;
        if (digitos.length() <= 11) {
            digitos = codigoPais + digitos;
        }
        return digitos + "@c.us";
    }

    // Envia a mensagem via EASY API do open-wa. Nunca lança: uma falha de envio
    // não pode derrubar o fluxo de notificação (a notificação já foi gravada).
    public boolean enviar(String telefone, String mensagem) {
        if (!habilitado) {
            logger.info("Envio de WhatsApp desabilitado (openwa.enabled=false) — mensagem não enviada.");
            return false;
        }
        String destino = formatarNumero(telefone);
        if (destino == null) {
            logger.warn("Cliente sem telefone válido — WhatsApp não enviado.");
            return false;
        }
        try {
            restClient.post()
                    .uri(sendPath)
                    .header(cabecalhoApiKey, apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("to", destino, "content", mensagem, "options", Map.of()))
                    .retrieve()
                    .toBodilessEntity();
            logger.info("WhatsApp enviado para {}.", destino);
            return true;
        } catch (Exception e) {
            logger.warn("Falha ao enviar WhatsApp para {}: {}", destino, e.getMessage());
            return false;
        }
    }
}
