# UX/UI: Hiperlocal

## Principios
1. Entrar em 3 toques. Sem cadastro.
2. Uma decisao por tela.
3. Privacidade visivel: a sala atual sempre aparece.
4. Conexao visivel: bolinha + texto.
5. Respeito ao ambiente: modo cinema sem brilho, som ou vibracao.
6. Alvos de toque de 48 px ou mais.

## Fluxos
- Entrar: link ou QR -> tela Entrar ja preenchida -> Entrar na sala.
- Convidar: botao de link -> link copiado.
- Sem conexao: aviso + reconexao automatica.
- Sair: volta a tela Entrar. Nada fica salvo, exceto apelido e ultimo codigo.

## Telas
- Entrar: titulo, apelido, codigo da sala, botao Entrar.
- Sala: topo (nome, status, acoes), mensagens, reacoes, campo de texto.

## Modo cinema
Fundo preto, texto cinza escuro, sem sons ou vibracoes. Ativacao manual pelo botao da lua.

## Estados
| Estado | O que aparece |
|---|---|
| Conectando | "Conectando…", bolinha cinza |
| Conectado | Bolinha verde + numero de pessoas |
| Sem conexao | Bolinha vermelha + "Tentando de novo…" |
| Sala lotada | Mensagem de sistema no chat |
| Codigo invalido | Erro abaixo do campo |

## Roteiro
- v1 (esta entrega): entrar, chat, reacoes, modo cinema, convite por link.
- v2: enquetes, fila offline, QR code, telas do Android alinhadas a web.
- v3: mapa do campus, murais efemeros, caronas.