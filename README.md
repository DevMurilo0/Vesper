# Vesper Launcher · 0.2.0

Launcher Android minimalista, em Java nativo. Favoritos, índice alfabético animado, pesquisa, aplicativos ocultos, temas e pacotes de ícones, relógio e personalização visual.

## APK
Abra Actions > Build Android APK > execução concluída > Artifacts > Vesper-APK. Extraia Vesper.apk. Build de depuração, não uma versão de produção.

## Configuração
Abra Vesper > ⚙ > Definir como tela inicial. Escolha favoritos e personalize a interface. Pressione um aplicativo para abrir as opções. Instale pacotes de ícones compatíveis com appfilter.xml se desejar.

## Gestos (experimental)
Abra ⚙ > Navegação por gestos. Ative Vesper · Gestos na acessibilidade do Android e ligue os gestos globais. Teste voltar nas bordas, subir para início e subir e segurar para recentes com os botões ainda visíveis. Não ative HyperGesture e Vesper simultaneamente. O serviço não lê conteúdo da tela nem envia dados.

Ocultar botões é opcional e experimental no HyperOS. Para testar, com ADB autorizado, execute:
    adb shell pm grant br.com.vesper.launcher android.permission.WRITE_SECURE_SETTINGS
Depois use a opção de ocultação no Vesper. Antes de desligar/desinstalar o serviço, restaure a barra pelo Vesper. Em caso de falha, abra as configurações pela cortina de notificações ou use ADB autorizado:
    adb shell settings put global force_fsg_nav_bar 0
    adb shell settings put secure navigation_mode 0
Não há garantia de compatibilidade com todas as versões do HyperOS. As faixas de toque interceptam toques nas bordas e podem afetar jogos e teclados. Não inclui animações nativas do sistema ou troca horizontal de aplicativos. Testes em aparelho pendentes.

## Compilação local
JDK 17, SDK Android 35, Gradle 8.9. Execute gradle --no-daemon :app:assembleDebug. Saída: app/build/outputs/apk/debug/app-debug.apk.
