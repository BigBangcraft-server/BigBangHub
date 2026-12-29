# Entrada do BigMonCraft pelo Velocity

Módulo independente para o proxy público com Velocity 4.3.1 e BigBangHub.
Compile com Java 25 usando `./gradlew :bigmoncraft-access:build`. Instale apenas
`build/libs/bigmoncraft-access-1.0.0.jar` em plugins do proxy numa janela sem
conexões. Confira a carga do módulo e do nLogin após reiniciar o Velocity.
Para reverter, mova esse JAR para fora de plugins e reinicie na mesma condição.

O destino efetivo precisa ser `bigmoncraft` e a sessão precisa ter um servidor
atual. O protocolo 767 é compartilhado entre 1.21 e 1.21.1. O Fabric Networking
4.3.1 anuncia os receptores PLAY no GameJoin e o Cobblemon 1.8.4 registra
`cobblemon:battle_initialize`. O proxy observa somente essa capacidade e
descarta o estado ao desconectar. A presença do canal indica compatibilidade
mínima e pode ser simulada. Autenticação, encaminhamento e validação final do
pacote continuam a cargo do nLogin, BungeeGuard e servidor Fabric.

Sem o anúncio, a primeira tentativa mostra o guia. Com protocolo compatível,
um novo comando explícito `/server bigmoncraft` em até um minuto permite uma
tentativa mesmo se o canal não chegou. Uma repetição automática do seletor
não confirma. A supressão de avisos dura cinco segundos. Um cliente que
insiste com um pacote incompleto ainda pode se desconectar por decisão local.
Apenas o redirecionamento redundante para o próprio hub durante falha de
entrada é convertido em aviso neutro. Nenhum motivo bruto é exibido.

## Conferência manual

- Use o seletor e o comando com Java vanilla e Fabric sem Cobblemon. Confira
  o endereço do guia e a permanência no lobby. Reconecte e repita.
- Com o pacote 1.0.24, confira entrada direta e retorno com /hub.
- Indisponibilize o destino apenas no laboratório e confirme o aviso neutro.
- Confira a entrada no Survival, a autenticação obrigatória e a ausência
  de diagnóstico de mods nos outros destinos.
