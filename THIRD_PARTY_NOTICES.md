# Avisos de terceros

## Modelo MobileFaceNet (`mobilefacenet.tflite`)

- **Fuente:** https://github.com/MCarlomagno/FaceRecognitionAuth/blob/master/assets/mobilefacenet.tflite
- **Repositorio de origen:** MCarlomagno/FaceRecognitionAuth, publicado bajo licencia BSD de 3 cláusulas (BSD-3-Clause).
- **Uso en este proyecto:** el archivo se incluye sin modificar en `app/src/main/assets/` y se ejecuta con LiteRT para obtener embeddings faciales de 192 dimensiones.
## Licencia del modelo MobileFaceNet (mobilefacenet.tflite)

Fuente: https://github.com/MCarlomagno/FaceRecognitionAuth

BSD 3-Clause License

Copyright (c) 2020, Marcos Carlomagno
All rights reserved.

Redistribution and use in source and binary forms, with or without
modification, are permitted provided that the following conditions are met:

1. Redistributions of source code must retain the above copyright notice, this
   list of conditions and the following disclaimer.

2. Redistributions in binary form must reproduce the above copyright notice,
   this list of conditions and the following disclaimer in the documentation
   and/or other materials provided with the distribution.

3. Neither the name of the copyright holder nor the names of its
   contributors may be used to endorse or promote products derived from
   this software without specific prior written permission.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.

El repositorio de origen indica que el modelo se obtuvo convirtiendo a TensorFlow Lite una implementación de MobileFaceNet; este proyecto no entrenó ni modificó el modelo. La arquitectura MobileFaceNet corresponde al trabajo original de S. Chen et al. (2018), *MobileFaceNets: Efficient CNNs for Accurate Real-Time Face Verification on Mobile Devices*.
