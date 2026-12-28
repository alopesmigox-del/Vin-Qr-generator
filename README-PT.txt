VIN → Data Matrix — projeto Android

Este é um projeto Android nativo (Kotlin), não um ficheiro HTML.
Inclui:
- Entrada manual e validação básica de VIN (17 caracteres; exclui I, O e Q)
- Geração Data Matrix ECC200 com ZXing
- Seleção de fotografia e extração de texto com ML Kit OCR
- Guardar PNG na galeria
- Histórico local dos últimos VINs

Como gerar a APK:
1. Instala Android Studio num computador.
2. Abre a pasta VINDataMatrix no Android Studio.
3. Aceita a instalação/sincronização do Gradle e aguarda o download das dependências.
4. Liga o Android com depuração USB ou usa Build > Build Bundle(s) / APK(s) > Build APK(s).
5. A APK de teste fica em app/build/outputs/apk/debug/app-debug.apk.

Requisitos: Android Studio recente, JDK 17 e ligação à internet na primeira compilação.
A leitura OCR é uma sugestão automática: confirma sempre o VIN reconhecido.
Testa a leitura do Data Matrix no equipamento de destino antes de uso operacional.
