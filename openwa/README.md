# Serviço WhatsApp (open-wa / EASY API)

Serviço **Node** que roda à parte do backend Spring e envia as mensagens pelo
WhatsApp Web. O backend (`WhatsAppService.java`) só faz um `POST` HTTP pra cá
quando uma notificação usa um template do tipo **WhatsApp**.

> ⚠️ O open-wa automatiza o **WhatsApp Web** (não é API oficial). Ele loga como
> uma conta real escaneando um QR code, e isso **viola os termos do WhatsApp** —
> o número pode ser limitado ou banido, ainda mais com envios em volume. Serve
> bem pra demonstração/TCC; pra produção use a **WhatsApp Cloud API** oficial.

## Pré-requisitos

- Node.js 18+ instalado (`node -v`).
- Um número de WhatsApp (de preferência um chip de teste, **não** o seu pessoal)
  aberto no celular pra escanear o QR.

## Subir o serviço

Na primeira vez vai abrir um QR code no terminal/numa janela — escaneie em
**WhatsApp > Aparelhos conectados > Conectar aparelho**. A sessão fica salva, então
nas próximas vezes já sobe conectado.

Windows (CMD/PowerShell), a partir desta pasta:

```
start.cmd
```

Ou direto (troque a chave):

```
npx @open-wa/wa-automate@latest --session-id construgestor --host 127.0.0.1 --port 8002 --api-key "troque-esta-chave"
```

- **Porta 8002** de propósito — a 8080 é do backend Spring.
- `--api-key` protege a EASY API; o mesmo valor tem que ir pro backend (abaixo).
- Deixe esse terminal **aberto** enquanto estiver usando/demostrando.

Confira que subiu: abra `http://localhost:8002/api-docs/` no navegador (Swagger da
EASY API). É ali também que você confirma o caminho do `sendText` caso sua versão
difira (veja "Se a versão for diferente").

## Ligar o backend ao serviço

No backend, por variável de ambiente (ou editando `application.properties`), antes
de iniciar o Spring:

```
set OPENWA_ENABLED=true
set OPENWA_API_KEY=troque-esta-chave
```

(PowerShell: `$env:OPENWA_ENABLED="true"`, `$env:OPENWA_API_KEY="troque-esta-chave"`)

Enquanto `OPENWA_ENABLED` for `false` (padrão), a notificação é gravada normalmente
e o envio é só logado — nada é mandado pro WhatsApp. Útil pra rodar sem o Node no ar.

## Teste rápido (sem o backend)

```
curl -X POST http://localhost:8002/api/sendText ^
  -H "Content-Type: application/json" ^
  -H "X-API-Key: troque-esta-chave" ^
  -d "{\"to\":\"5543999998888@c.us\",\"content\":\"Teste ConstruGestor\",\"options\":{}}"
```

Troque pelo número real (DDI 55 + DDD + número, só dígitos, sufixo `@c.us`). Esse é
exatamente o formato que `WhatsAppService.formatarNumero(...)` monta a partir do
campo `telefone` do cliente.

## Se a versão for diferente

A documentação do open-wa já usou caminhos diferentes (`/api/sendText`,
`/api/messages/sendText`) e headers (`X-API-Key`, `api_key`). Se o seu Swagger
mostrar outro, ajuste no backend sem recompilar:

```
set OPENWA_SEND_PATH=/api/messages/sendText
set OPENWA_API_KEY_HEADER=api_key
```
