@echo off
REM Sobe a EASY API do open-wa na porta 8002 (8080 e do backend Spring).
REM Troque a chave abaixo e use a MESMA em OPENWA_API_KEY no backend.
REM Primeira execucao: escaneie o QR em WhatsApp > Aparelhos conectados.

set OPENWA_KEY=troque-esta-chave

npx @open-wa/wa-automate@latest --session-id construgestor --host 127.0.0.1 --port 8002 --api-key "%OPENWA_KEY%"
