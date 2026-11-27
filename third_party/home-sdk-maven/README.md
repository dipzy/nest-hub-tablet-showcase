# Google Home APIs — repositório Maven local

As bibliotecas `play-services-home` e `play-services-home-types` **17.x** não estão no Maven público.
Descarrega o ZIP em <https://developers.home.google.com/apis/android/sample-app/build> (com sessão Google).

Depois de descompactar, copia a pasta `com/` para **esta pasta** (`third_party/home-sdk-maven/`), de forma a existir:

`third_party/home-sdk-maven/com/google/android/gms/play-services-home/17.1.0/play-services-home-17.1.0.aar`

Volta a correr `./gradlew assembleRelease`. Sem isto, o APK compila com um adaptador Google «placeholder» (Demo e Home Assistant continuam a funcionar).