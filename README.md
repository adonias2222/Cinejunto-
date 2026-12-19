# CineJunto Android

Aplicativo Android WebView dedicado ao CineJunto: https://cinejunto-vm.vercel.app. Inclui seletor de vídeos, tela cheia e armazenamento de sessão. Não contém credenciais.

## APK
Na aba Actions, execute **Build Android APK** e baixe o artefato **CineJunto-APK** após o build. APK de depuração, não destinado à Play Store.

## Importação externa (v1.1)
- Escolha CineJunto em Abrir com ou Compartilhar em um aplicativo que exponha um vídeo compatível.
- Links HTTPS diretos de MP4 e WebM podem ser salvos, copiados e preparados depois na barra Importar / link.
- A preparação salva uma cópia temporária no Android. Após entrar como anfitrião ou criar a sala, toque em Enviar filme e escolha Usar vídeo importado.
- Não é transmissão instantânea: há download local e upload para a VM. O arquivo original é mantido nesta etapa; a VM pode converter formatos incompatíveis.
- Não suporta páginas de streaming, DRM, HLS ou links que dependam da sessão de outro aplicativo. Compartilhe somente conteúdo autorizado.
- A senha do anfitrião e a recuperação de salas continuam sendo administradas pelo servidor, não pelo aplicativo.

## Voz e player (v1.2)
- A sala tem minutagem, barra de progresso e saltos de 10 segundos pelo anfitrião.
- A conversa por voz é opcional; o microfone só liga após autorização do sistema. O usuário pode silenciar a si mesmo e outras vozes localmente. A chamada é encerrada quando o app sai do primeiro plano.
- Requer CineJunto VM v6 para voz. O player é atualizado pela página web.

## Câmeras (v1.3)
- O anfitrião pode solicitar até quatro câmeras. Cada participante precisa aceitar explicitamente e autorizar a câmera no Android; também pode recusar e desligar a transmissão a qualquer momento.
- As imagens seguem via WebRTC somente ao anfitrião, sem áudio, gravação ou visualização por convidados. A câmera para ao sair do aplicativo ou se a conexão de sinalização for perdida.
- Requer VM v7. A voz da sala continua independente.
