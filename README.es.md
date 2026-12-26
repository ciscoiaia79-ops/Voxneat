# Voxneat

**Quita el ruido de tu audio.** Voxneat limpia un archivo WAV que ya
grabaste — tráfico, viento, zumbido de la sala — directamente en tu
teléfono, sin cuenta y sin conexión a internet. Entra WAV, sale WAV.

*Read in English: [README.md](README.md)*

## Qué hace

1. Escoge un WAV ya grabado (o compártelo a Voxneat desde WhatsApp, tu
   grabadora o Archivos: Voxneat aparece en el menú Compartir).
2. Toca **LIMPIAR AUDIO**. La red neuronal DeepFilterNet quita el ruido
   de fondo en el propio teléfono.
3. Escucha **Original** contra **Limpio**, ajusta la intensidad si hace
   falta y comparte el WAV limpio (48 kHz, listo para radio o mensajería).

Tu archivo original nunca se toca. La copia limpia se guarda en
`Descargas/Voxneat`.

## Características

- Una sola pantalla, letra grande, sin scroll: se lee de un vistazo,
  incluso en la calle.
- Interfaz bilingüe: español / inglés (selector ES | EN).
- Totalmente sin conexión: sin cuenta, sin publicidad, sin rastreadores.
- Ondas de antes/despues y reproducción para comparar.
- Control de intensidad (suave a máxima).
- Archivos recientes para reabrir rapido.
- Recibe audio desde el menú Compartir y comparte el WAV limpio con el
  tipo correcto `audio/x-wav`.

## Requisitos

- Android 8.0 (API 26) o superior, arm64 o arm32.
- La entrada debe ser WAV (PCM, mono o estereo, cualquier frecuencia;
  se convierte a mono 48 kHz). La salida es WAV 48 kHz.

## Compilar

Necesitas JDK 17 y el SDK de Android (plataforma 34, build-tools 34).

```sh
git clone https://github.com/ciscoiaia79-ops/voxneat.git
cd voxneat
./gradlew assembleRelease
```

El APK release sin firmar queda en
`app/build/outputs/apk/release/app-release-unsigned.apk`.
Para depuración: `./gradlew assembleDebug`.

## Cómo funciona / créditos

La supresion de ruido usa [DeepFilterNet](https://github.com/Rikorose/DeepFilterNet)
de Hendrik Schroeter y colaboradores (licencia dual MIT o Apache-2.0),
a través de la librería [Kaleyra AndroidDeepFilterNet](https://github.com/KaleyraVideo/AndroidDeepFilterNet)
(Apache-2.0), consumida desde Maven Central como
`io.github.kaleyravideo:android-deepfilternet:0.0.8`.

Voxneat carga el modelo oficial DeepFilterNet3 (lookahead de 2 cuadros,
20 ms: `df_lookahead = 2`, `conv_lookahead = 2`) en vez del modelo
causal de lookahead 0 que trae Kaleyra para llamadas en vivo; como
Voxneat procesa archivos ya grabados, el retardo extra no importa y la
configuracion oficial limpia mejor. El archivo del modelo oficial
(~8 MB, grafos ONNX mas `config.ini`, MIT o Apache-2.0) se guarda en
`app/src/main/res/raw/deepfilternet3_oficial` y se entrega a la
libreria con un cargador de modelo propio.

Procedencia de los demas binarios: el AAR de Kaleyra que se descarga de
Maven Central al compilar contiene la libreria nativa `libdf.so` para
arm64-v8a y armeabi-v7a, compilada desde el codigo Rust de
DeepFilterNet. En este repositorio no se guarda ningun AAR ni binario
nativo: vienen del artefacto publicado en Maven Central.

## Licencia

Apache License 2.0 — ver [LICENSE](LICENSE) y [NOTICE](NOTICE).
Copyright 2026 Francisco José Gil Clark.
