package com.backendestagio.Obras.validacao;

import com.backendestagio.Obras.dto.ObraRequest;
import com.backendestagio.Obras.dto.UsuarioRequest;
import com.backendestagio.Obras.model.Template;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Regras de formato dos dados de entrada, iguais para criação e edição. Cada
// método normaliza o objeto (trim, telefone só com dígitos, número em
// maiúsculas) e devolve a mensagem do primeiro erro encontrado, ou null se
// estiver tudo certo. As mesmas regras estão espelhadas no front
// (src/utils/validacao.ts) para avisar o usuário antes do envio — mas quem
// garante é o back.
public final class Validador {

    // Limites (casam com as colunas do banco: varchar(255) é o teto).
    public static final int NOME_MIN = 2, NOME_MAX = 50;
    public static final int SOBRENOME_MIN = 2, SOBRENOME_MAX = 80;
    public static final int EMAIL_MAX = 100;
    public static final int SENHA_MIN = 8, SENHA_MAX = 72; // BCrypt só considera 72 bytes
    public static final int OBRA_NOME_MIN = 3, OBRA_NOME_MAX = 100;
    public static final int RUA_MIN = 3, RUA_MAX = 100;
    public static final int COMPLEMENTO_MAX = 50;
    public static final int DESCRICAO_MAX = 255;
    public static final int TITULO_MIN = 3, TITULO_MAX = 100;
    public static final int CORPO_MIN = 10, CORPO_MAX = 2000;
    public static final long IMAGEM_MAX_BYTES = 10L * 1024 * 1024;

    public static final Set<String> PERFIS = Set.of("Admin", "Cliente");
    public static final Set<String> TIPOS_TEMPLATE = Set.of("Email", "WhatsApp");
    public static final List<String> VARIAVEIS_TEMPLATE = List.of("nome_cliente", "endereco", "status", "obra");
    private static final Set<String> TIPOS_IMAGEM = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

    // Nome de pessoa: só letras (com acento), separadas por um espaço, hífen ou apóstrofo.
    private static final Pattern NOME_PESSOA = Pattern.compile("^\\p{L}+(?:[ '\\-]\\p{L}+)*$");
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");
    // Texto livre de endereço/nome de obra: letras, números e pontuação comum.
    private static final Pattern TEXTO_ENDERECO = Pattern.compile("^[\\p{L}\\p{N} .,'&()/ºª°#\\-]+$");
    private static final Pattern TELEFONE_CARACTERES = Pattern.compile("^[0-9()+\\-\\s]+$");
    private static final Pattern NUMERO_ENDERECO = Pattern.compile("^(?:\\d{1,6}[A-Z]?|S/N)$");
    private static final Pattern LETRA = Pattern.compile("\\p{L}");
    private static final Pattern DIGITO = Pattern.compile("\\d");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\w+)\\}");

    private Validador() {}

    // ---------------------------------------------------------------- Usuário

    public static String validarUsuario(UsuarioRequest u, boolean criacao) {
        u.setNome(limpar(u.getNome()));
        u.setSobrenome(limpar(u.getSobrenome()));
        u.setEmail(limpar(u.getEmail()));
        u.setPerfil(limpar(u.getPerfil()));

        String erro = nomePessoa("Nome", u.getNome(), NOME_MIN, NOME_MAX);
        if (erro != null) return erro;
        erro = nomePessoa("Sobrenome", u.getSobrenome(), SOBRENOME_MIN, SOBRENOME_MAX);
        if (erro != null) return erro;

        if (vazio(u.getEmail())) return "Informe o e-mail.";
        if (u.getEmail().length() > EMAIL_MAX) return "O e-mail deve ter no máximo " + EMAIL_MAX + " caracteres.";
        if (!EMAIL.matcher(u.getEmail()).matches()) return "E-mail inválido. Ex.: nome@empresa.com";

        // Na edição, senha vazia mantém a atual; se vier preenchida, segue a mesma regra.
        if (criacao || !vazio(u.getSenha())) {
            erro = senha(u.getSenha());
            if (erro != null) return erro;
        }

        if (vazio(u.getPerfil())) return "Selecione o perfil.";
        if (!PERFIS.contains(u.getPerfil())) return "Perfil inválido: use Admin ou Cliente.";

        String telefone = limpar(u.getTelefone());
        if (vazio(telefone)) {
            if ("Cliente".equals(u.getPerfil())) {
                return "Telefone é obrigatório para clientes (envio de WhatsApp).";
            }
            u.setTelefone(null);
            return null;
        }
        erro = telefone(telefone);
        if (erro != null) return erro;
        u.setTelefone(telefone.replaceAll("\\D", ""));
        return null;
    }

    private static String nomePessoa(String campo, String valor, int min, int max) {
        if (vazio(valor)) return "Informe o " + campo.toLowerCase() + ".";
        if (valor.length() < min) return "O " + campo.toLowerCase() + " deve ter pelo menos " + min + " caracteres.";
        if (valor.length() > max) return "O " + campo.toLowerCase() + " deve ter no máximo " + max + " caracteres.";
        if (!NOME_PESSOA.matcher(valor).matches()) {
            return "O " + campo.toLowerCase() + " deve conter apenas letras (sem números ou símbolos).";
        }
        return null;
    }

    private static String senha(String senha) {
        if (vazio(senha)) return "Informe a senha.";
        if (senha.length() < SENHA_MIN) return "A senha deve ter pelo menos " + SENHA_MIN + " caracteres.";
        if (senha.length() > SENHA_MAX) return "A senha deve ter no máximo " + SENHA_MAX + " caracteres.";
        if (!LETRA.matcher(senha).find() || !DIGITO.matcher(senha).find()) {
            return "A senha deve conter letras e números.";
        }
        return null;
    }

    // Aceita (43) 99999-9999, 43999999999, +55 43 99999-9999...: só dígitos e
    // ( ) + - espaço; DDD + número (10 ou 11 dígitos), com DDI 55 opcional.
    private static String telefone(String telefone) {
        if (!TELEFONE_CARACTERES.matcher(telefone).matches()) {
            return "O telefone deve conter apenas números (sem letras).";
        }
        String digitos = telefone.replaceAll("\\D", "");
        if ((digitos.length() == 12 || digitos.length() == 13) && digitos.startsWith("55")) {
            digitos = digitos.substring(2);
        }
        if (digitos.length() != 10 && digitos.length() != 11) {
            return "Telefone inválido: informe DDD + número, ex.: (43) 99999-9999.";
        }
        if (digitos.charAt(0) == '0' || digitos.charAt(1) == '0') {
            return "DDD inválido: informe o DDD sem o zero, ex.: (43).";
        }
        if (digitos.length() == 11 && digitos.charAt(2) != '9') {
            return "Celular com 11 dígitos deve começar com 9 depois do DDD.";
        }
        return null;
    }

    // ---------------------------------------------------------------- Obra

    public static String validarObra(ObraRequest o) {
        o.setNome(limpar(o.getNome()));
        o.setRua(limpar(o.getRua()));
        o.setNumero(limpar(o.getNumero()) == null ? null : limpar(o.getNumero()).toUpperCase().replace(" ", ""));
        o.setComplemento(vazio(o.getComplemento()) ? null : limpar(o.getComplemento()));
        o.setDescricao(vazio(o.getDescricao()) ? null : limpar(o.getDescricao()));

        String erro = textoEndereco("Nome da obra", o.getNome(), OBRA_NOME_MIN, OBRA_NOME_MAX, true);
        if (erro != null) return erro;
        erro = textoEndereco("Rua", o.getRua(), RUA_MIN, RUA_MAX, true);
        if (erro != null) return erro;

        if (vazio(o.getNumero())) return "Informe o número (ou S/N).";
        if ("SN".equals(o.getNumero())) o.setNumero("S/N");
        if (!NUMERO_ENDERECO.matcher(o.getNumero()).matches()) {
            return "Número inválido: use até 6 dígitos com letra opcional (ex.: 150, 150A) ou S/N.";
        }

        if (o.getComplemento() != null) {
            erro = textoEndereco("Complemento", o.getComplemento(), 0, COMPLEMENTO_MAX, false);
            if (erro != null) return erro;
        }
        if (o.getDescricao() != null && o.getDescricao().length() > DESCRICAO_MAX) {
            return "A descrição deve ter no máximo " + DESCRICAO_MAX + " caracteres.";
        }
        if (o.getClienteId() == null || o.getClienteId() <= 0) return "Selecione o cliente responsável.";
        return null;
    }

    private static String textoEndereco(String campo, String valor, int min, int max, boolean exigeLetra) {
        if (vazio(valor)) return "Informe o campo \"" + campo + "\".";
        if (valor.length() < min) return "\"" + campo + "\" deve ter pelo menos " + min + " caracteres.";
        if (valor.length() > max) return "\"" + campo + "\" deve ter no máximo " + max + " caracteres.";
        if (exigeLetra && !LETRA.matcher(valor).find()) {
            return "\"" + campo + "\" deve conter letras, não apenas números.";
        }
        if (!TEXTO_ENDERECO.matcher(valor).matches()) {
            return "\"" + campo + "\" contém caracteres não permitidos.";
        }
        return null;
    }

    // Imagem é opcional; se vier, tem que ser imagem de verdade e caber no limite.
    public static String validarImagem(MultipartFile imagem) {
        if (imagem == null || imagem.isEmpty()) return null;
        if (imagem.getContentType() == null || !TIPOS_IMAGEM.contains(imagem.getContentType())) {
            return "A imagem deve ser JPG, PNG, WEBP ou GIF.";
        }
        if (imagem.getSize() > IMAGEM_MAX_BYTES) return "A imagem deve ter no máximo 10 MB.";
        return null;
    }

    // ---------------------------------------------------------------- Template

    public static String validarTemplate(Template t) {
        t.setTitulo(limpar(t.getTitulo()));
        t.setTipo(limpar(t.getTipo()));
        t.setCorpo(limpar(t.getCorpo()));

        if (vazio(t.getTitulo())) return "Informe o título.";
        if (t.getTitulo().length() < TITULO_MIN) return "O título deve ter pelo menos " + TITULO_MIN + " caracteres.";
        if (t.getTitulo().length() > TITULO_MAX) return "O título deve ter no máximo " + TITULO_MAX + " caracteres.";
        if (!LETRA.matcher(t.getTitulo()).find()) return "O título deve conter letras, não apenas números.";

        if (vazio(t.getTipo())) return "Selecione o tipo.";
        if (!TIPOS_TEMPLATE.contains(t.getTipo())) return "Tipo inválido: use Email ou WhatsApp.";

        if (vazio(t.getCorpo())) return "Informe o corpo da mensagem.";
        if (t.getCorpo().length() < CORPO_MIN) return "O corpo deve ter pelo menos " + CORPO_MIN + " caracteres.";
        if (t.getCorpo().length() > CORPO_MAX) return "O corpo deve ter no máximo " + CORPO_MAX + " caracteres.";

        Set<String> desconhecidas = new LinkedHashSet<>();
        Matcher m = PLACEHOLDER.matcher(t.getCorpo());
        while (m.find()) {
            if (!VARIAVEIS_TEMPLATE.contains(m.group(1))) desconhecidas.add("{" + m.group(1) + "}");
        }
        if (!desconhecidas.isEmpty()) {
            return "Variável desconhecida no corpo: " + String.join(", ", desconhecidas) +
                    ". Use apenas {nome_cliente}, {endereco}, {status} ou {obra}.";
        }
        String semVariaveis = PLACEHOLDER.matcher(t.getCorpo()).replaceAll("");
        if (semVariaveis.contains("{") || semVariaveis.contains("}")) {
            return "Chave { ou } sem par no corpo. Variáveis têm o formato {nome_cliente}.";
        }
        return null;
    }

    // ---------------------------------------------------------------- apoio

    private static String limpar(String valor) {
        // Junta espaços repetidos, mas preserva quebras de linha (corpo/descrição).
        return valor == null ? null : valor.trim().replaceAll("[ \\t]{2,}", " ");
    }

    private static boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }
}
