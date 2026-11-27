# ValidacionFacial

Aplicación Android de **verificación facial 1:1 100 % local**, con detección de rostro (ML Kit), extracción de rasgos con MobileFaceNet (LiteRT) y una **prueba de vida activa** con reto aleatorio. Ningún dato biométrico sale del dispositivo.

Proyecto académico. El informe completo (contexto, decisiones, resultados, comparación con la literatura y limitaciones) acompaña a este repositorio.

## Características

- Registro de cuenta con **consentimiento informado** e inicio y cierre de sesión.
- **Bloqueo temporal** (60 s) tras 3 intentos fallidos seguidos.
- **Captura guiada en 3 poses** (frontal, izquierda y derecha) con óvalo guía y confirmación por pose.
- Contraseña guardada solo como **hash PBKDF2** (600 000 iteraciones) y plantilla facial **cifrada con AES-256-GCM**, con la clave protegida por Android Keystore. No se guarda ninguna fotografía.
- Verificación 1:1 por **similitud coseno** entre embeddings de 192 dimensiones. Se acepta solo si las tres poses alcanzan el umbral **0,55**.
- **Prueba de vida activa**: reto aleatorio entre parpadeo, giro a la izquierda y giro a la derecha (límite de 20 s), con comprobación de continuidad del rostro durante toda la sesión.
- **Modo de pruebas** opcional que exporta cada intento a un CSV para analizar exactitud, ataques, tiempos y memoria.

## Tecnologías

| Tecnología | Uso |
| --- | --- |
| Java 11, Android Studio | Lenguaje y entorno de desarrollo |
| ML Kit Face Detection | Detección, ángulos de giro, probabilidad de ojos abiertos y seguimiento del rostro |
| CameraX | Captura de fotogramas |
| LiteRT (TensorFlow Lite) con MobileFaceNet | Embedding facial de 192 dimensiones (modelo de 5 111 KB) |
| Android Keystore, AES-256-GCM, PBKDF2 | Cifrado de la plantilla (AES-GCM con clave en Keystore) y hash de la contraseña (PBKDF2) |
| Material 3 | Interfaz |
| JUnit 4 | Pruebas unitarias |

Plataforma: `minSdk` 26, `compileSdk` y `targetSdk` 37. Probado en una Samsung Galaxy Tab S6 Lite con Android 16.

## Compilar y ejecutar

1. Abre el proyecto en Android Studio y deja que sincronice Gradle.
2. Conecta un dispositivo (o usa un emulador con cámara) y ejecuta la app.
3. Pruebas unitarias:
   - Windows: `gradlew.bat test`
   - Linux o macOS: `./gradlew test`

## Estructura del código

Paquete `com.example.validacionfacial`. La lógica de decisión, seguridad y registro de pruebas es Java puro, por lo que se prueba sin cámara.

| Área | Clases | Responsabilidad |
| --- | --- | --- |
| Pantallas | `LoginActivity`, `MainActivity`, `CapturaPosesActivity` | Inicio de sesión y creación de cuenta; pantalla principal y validación; captura guiada de poses y reto de vida |
| Reconocimiento | `ModeloFacial`, `RecursosFaciales` | Modelo MobileFaceNet (embedding de 192 dimensiones) y uso compartido del modelo y de los detectores en toda la app |
| Poses | `Pose`, `ValidadorPose`, `EstabilizadorPose` | Comprueba que el rostro cumple el ángulo pedido y lo mantiene estable durante el tiempo requerido |
| Decisión | `DecisionValidacion` | Decisión final: las tres poses frente al umbral y el resultado de la prueba de vida |
| Prueba de vida | `DesafioLiveness`, `TipoDesafio`, `GeneradorDesafio`, `DetectorParpadeo`, `ContinuidadRostro`, `InfoLiveness` | Reto aleatorio, reglas del parpadeo, continuidad del rostro y resultado de la sesión |
| Cuenta y acceso | `CuentaLocal`, `ControlIntentos`, `Consentimiento` | Cuenta local, intentos fallidos con bloqueo temporal y consentimiento informado |
| Seguridad y almacenamiento | `Cifrador`, `CifradorAesGcm`, `GestorClaveKeystore`, `HashContrasena`, `AlmacenPerfil`, `AlmacenPreferencias`, `FabricaAlmacen` | Cifrado de la plantilla, clave en Keystore, hash de la contraseña y almacenamiento local |
| Modo de pruebas | `ConfiguracionApp`, `CapturaDePrueba`, `FilaPrueba`, `FormatoCsv`, `RegistroPruebas`, `MedidorMemoria` | Opciones de compilación, registro de cada intento, exportación al CSV y medición de memoria |

## Flujo

1. **Registro:** inicio de sesión, consentimiento, tres poses y cifrado de la plantilla.
2. **Validación:**
   1. Reto de vida aleatorio. Si no se supera, la validación se rechaza.
   2. Continuidad del rostro durante la sesión (máximo 2 reinicios).
   3. Captura de las tres poses y cálculo de sus embeddings.
   4. Comparación con la plantilla: aceptada solo si las tres similitudes son iguales o mayores que 0,55.
   5. Tres rechazos seguidos activan un bloqueo de 60 s.

## Modo de pruebas y reproducción de los resultados

`ConfiguracionApp.MODO_PRUEBAS_DISPONIBLE` controla si la app incluye el modo de pruebas.

- `true`: el interruptor "Modo de pruebas" permite indicar persona, iluminación y tipo de ataque, y exportar el CSV. En este modo las validaciones no cuentan para el bloqueo.
- `false`: el panel no existe. Es el valor del APK final.

Los datos de las pruebas están en `resultados/`:

- `pruebas_unificado_v2.csv`: 160 intentos (columnas separadas por `;` y decimales con coma). Los identificadores de las personas están anonimizados.
- `analisis_resultados.py`: calcula las tablas del informe (solo biblioteca estándar de Python).
- `resultados_umbral055.md`: salida del script con el umbral final.

```
python3 analisis_resultados.py resultados/pruebas_unificado_v2.csv 0.55
```

## Resultados principales

Umbral 0,55, regla "las tres poses". Intervalos de confianza de Clopper-Pearson al 95 %.

| Medida | Resultado |
| --- | --- |
| FRR con la plantilla final (R3) | 2/30 = 6,7 % (IC95 1–22 %) |
| FAR con todos los datos | 1/29 = 3,4 % (IC95 0–18 %), 8 personas impostoras |
| BPCER de la prueba de vida (versión final) | 0/10 (IC95 0–31 %) |
| Reto superado: foto impresa, foto en pantalla, vídeo pasivo | 0/10, 0/11 y 0/10 |
| Reto superado: vídeo activo | 9/10 |
| Ataques aceptados por el sistema (todos) | 1/43 = 2,3 % |
| Detección, embedding y comparación (mediana) | 19,6 ms, 27,7 ms y 0,29 ms |
| Reto de vida superado (mediana) | 3,4 s |
| PSS durante la captura (mediana) | 210,6 MB |

Las muestras son pequeñas (un solo usuario legítimo y 8 impostores), por lo que los intervalos son anchos. Los detalles y su interpretación están en el informe.

## Limitaciones

- **Vídeo activo:** un vídeo grabado que ya contiene el gesto pedido supera el reto de vida (9 de 10 intentos). En las pruebas finales lo detuvo el umbral de reconocimiento, con poco margen, y no es una defensa fiable. La mitigación (encadenar dos retos) no se implementó para evitar una experiencia más lenta e intrusiva.
- No se probaron máscaras 3D ni de papel, ni dispositivos distintos de la tablet de pruebas.
- Un solo usuario legítimo; el FAR de los registros antiguos no se generaliza.
- No se aplica corrección gamma de iluminación.
- El umbral se calibró con los mismos datos que se usan para evaluarlo.

## Seguridad y privacidad

- Todo el procesamiento se hace en el dispositivo; la app no usa red.
- Se guardan solo embeddings cifrados y un resumen irreversible de la contraseña; no se guardan fotografías.
- "Eliminar mis Datos" borra la cuenta, el perfil, los embeddings y la clave de cifrado.

## Pruebas unitarias

Hay 15 clases de prueba en `app/src/test/java/com/example/validacionfacial/`. Se ejecutan sin dispositivo con `gradlew test` (Windows) o `./gradlew test` (Linux y macOS).

| Clase de prueba | Qué verifica |
| --- | --- |
| `DetectorParpadeoTest` | Reglas del parpadeo: descenso rápido de abierto a cerrado y duración máxima del cierre |
| `DesafioLivenessTest` | Estado del reto de vida, límite de tiempo y resultado |
| `GeneradorDesafioTest` | Generación de retos |
| `ContinuidadRostroTest` | Continuidad del rostro: persistencia de 400 ms, reinicios y límite de 2 reinicios |
| `ValidadorPoseTest` | Validación de cada pose por ángulo |
| `EstabilizadorPoseTest` | Estabilidad de la pose durante el tiempo requerido |
| `DecisionValidacionTest` | Decisión por umbral |
| `DecisionValidacionPosesTest` | Decisión según el resultado de cada pose |
| `DecisionValidacionLivenessTest` | Decisión cuando interviene la prueba de vida |
| `ControlIntentosTest` | Intentos fallidos y bloqueo temporal |
| `CifradorAesGcmTest` | Cifrado y descifrado AES-GCM |
| `AlmacenPerfilTest` | Almacenamiento local de la plantilla |
| `FormatoCsvTest`, `FormatoCsvVidaTest` | Formato del CSV: separador, decimales y columnas de la prueba de vida |
| `RegistroPruebasTest` | Registro de intentos y migración del CSV anterior |

## Licencia y créditos de terceros

Este repositorio **no incluye una licencia**: el código es de su autor y todos los derechos están reservados.

El modelo de reconocimiento `mobilefacenet.tflite` proviene del repositorio [MCarlomagno/FaceRecognitionAuth](https://github.com/MCarlomagno/FaceRecognitionAuth/blob/master/assets/mobilefacenet.tflite), publicado bajo licencia BSD de 3 cláusulas. Los detalles de atribución están en [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).

## Referencias

1. J. Li, Y. Ding, Z. Shao y W. Jiang. *Face recognition method based on fusion of improved MobileFaceNet and adaptive Gamma algorithm.* Journal of the Franklin Institute 361 (2024) 107306. https://doi.org/10.1016/j.jfranklin.2024.107306
2. N. Surantha y B. Sugijakko. *Lightweight face recognition-based portable attendance system with liveness detection.* Internet of Things 25 (2024) 101089. https://doi.org/10.1016/j.iot.2024.101089
