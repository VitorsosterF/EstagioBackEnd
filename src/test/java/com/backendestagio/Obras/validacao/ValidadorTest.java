package com.backendestagio.Obras.validacao;

import com.backendestagio.Obras.dto.ObraRequest;
import com.backendestagio.Obras.dto.UsuarioRequest;
import com.backendestagio.Obras.model.Template;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.*;

class ValidadorTest {

    private UsuarioRequest usuarioValido() {
        UsuarioRequest u = new UsuarioRequest();
        u.setNome("André");
        u.setSobrenome("de Souza");
        u.setEmail("andre@email.com");
        u.setSenha("senha123");
        u.setPerfil("Cliente");
        u.setTelefone("(43) 99999-9999");
        return u;
    }

    private ObraRequest obraValida() {
        ObraRequest o = new ObraRequest();
        o.setNome("Casa Térrea");
        o.setRua("Rua Alcides Turini");
        o.setNumero("150");
        o.setClienteId(1L);
        return o;
    }

    private Template templateValido() {
        Template t = new Template();
        t.setTitulo("Mudança de status");
        t.setTipo("WhatsApp");
        t.setCorpo("Olá {nome_cliente}, sua obra {obra} está {status}.");
        return t;
    }

    // ---------------------------------------------------------------- usuário

    @Test
    void usuarioValidoPassaENormalizaTelefone() {
        UsuarioRequest u = usuarioValido();
        assertNull(Validador.validarUsuario(u, true));
        assertEquals("43999999999", u.getTelefone());
    }

    @ParameterizedTest
    @ValueSource(strings = {"123", "Jo4o", "A", "Ana@", "  "})
    void nomeInvalidoEhRecusado(String nome) {
        UsuarioRequest u = usuarioValido();
        u.setNome(nome);
        assertNotNull(Validador.validarUsuario(u, true));
    }

    @ParameterizedTest
    @ValueSource(strings = {"4399999abcd", "999", "(43) 8888-88888", "(03) 99999-9999", "43899999999"})
    void telefoneInvalidoEhRecusado(String telefone) {
        UsuarioRequest u = usuarioValido();
        u.setTelefone(telefone);
        assertNotNull(Validador.validarUsuario(u, true));
    }

    @ParameterizedTest
    @ValueSource(strings = {"4333334444", "+55 43 99999-9999", "43999999999"})
    void telefoneValidoEhAceito(String telefone) {
        UsuarioRequest u = usuarioValido();
        u.setTelefone(telefone);
        assertNull(Validador.validarUsuario(u, true));
    }

    @Test
    void clienteSemTelefoneEhRecusadoEAdminSemTelefonePassa() {
        UsuarioRequest u = usuarioValido();
        u.setTelefone("");
        assertNotNull(Validador.validarUsuario(u, true));
        u.setPerfil("Admin");
        assertNull(Validador.validarUsuario(u, true));
        assertNull(u.getTelefone());
    }

    @ParameterizedTest
    @ValueSource(strings = {"curta1", "somenteletras", "12345678"})
    void senhaFracaEhRecusada(String senha) {
        UsuarioRequest u = usuarioValido();
        u.setSenha(senha);
        assertNotNull(Validador.validarUsuario(u, true));
    }

    @Test
    void edicaoComSenhaVaziaMantemAAtual() {
        UsuarioRequest u = usuarioValido();
        u.setSenha("");
        assertNotNull(Validador.validarUsuario(u, true));
        assertNull(Validador.validarUsuario(u, false));
    }

    @ParameterizedTest
    @ValueSource(strings = {"semarroba.com", "a@b", "a @b.com"})
    void emailInvalidoEhRecusado(String email) {
        UsuarioRequest u = usuarioValido();
        u.setEmail(email);
        assertNotNull(Validador.validarUsuario(u, true));
    }

    @Test
    void perfilForaDaListaEhRecusado() {
        UsuarioRequest u = usuarioValido();
        u.setPerfil("Gerente");
        assertNotNull(Validador.validarUsuario(u, true));
    }

    // ---------------------------------------------------------------- obra

    @Test
    void obraValidaPassa() {
        assertNull(Validador.validarObra(obraValida()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"150", "150A", "s/n", "SN"})
    void numeroValidoEhAceitoENormalizado(String numero) {
        ObraRequest o = obraValida();
        o.setNumero(numero);
        assertNull(Validador.validarObra(o));
        assertEquals(o.getNumero(), o.getNumero().toUpperCase());
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "12-3", "1234567", "15AB"})
    void numeroInvalidoEhRecusado(String numero) {
        ObraRequest o = obraValida();
        o.setNumero(numero);
        assertNotNull(Validador.validarObra(o));
    }

    @Test
    void nomeDeObraSoComNumerosEhRecusado() {
        ObraRequest o = obraValida();
        o.setNome("12345");
        assertNotNull(Validador.validarObra(o));
    }

    @Test
    void descricaoAcimaDe255EhRecusada() {
        ObraRequest o = obraValida();
        o.setDescricao("a".repeat(256));
        assertNotNull(Validador.validarObra(o));
    }

    @Test
    void obraSemClienteEhRecusada() {
        ObraRequest o = obraValida();
        o.setClienteId(null);
        assertNotNull(Validador.validarObra(o));
    }

    @Test
    void arquivoQueNaoEhImagemEhRecusado() {
        assertNotNull(Validador.validarImagem(new MockMultipartFile("imagem", "x.pdf", "application/pdf", new byte[]{1})));
        assertNull(Validador.validarImagem(new MockMultipartFile("imagem", "x.png", "image/png", new byte[]{1})));
        assertNull(Validador.validarImagem(null));
    }

    // ---------------------------------------------------------------- template

    @Test
    void templateValidoPassa() {
        assertNull(Validador.validarTemplate(templateValido()));
    }

    @Test
    void variavelDesconhecidaEhRecusada() {
        Template t = templateValido();
        t.setCorpo("Olá {cliente}, tudo certo?");
        assertNotNull(Validador.validarTemplate(t));
    }

    @Test
    void chaveSemParEhRecusada() {
        Template t = templateValido();
        t.setCorpo("Olá {nome_cliente, tudo certo?");
        assertNotNull(Validador.validarTemplate(t));
    }

    @Test
    void tipoForaDaListaEhRecusado() {
        Template t = templateValido();
        t.setTipo("SMS");
        assertNotNull(Validador.validarTemplate(t));
    }

    @Test
    void corpoCurtoEhRecusado() {
        Template t = templateValido();
        t.setCorpo("Oi");
        assertNotNull(Validador.validarTemplate(t));
    }
}
