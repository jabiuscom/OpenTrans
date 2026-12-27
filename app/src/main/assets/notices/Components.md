# Third-party components

The MIT license covers the original OpenTrans sources. Separate terms govern the following components. The Android APK in GitHub Releases includes the quantized SenseVoiceSmall speech model by FunAudioLLM / FunASR, Alibaba Group. It uses the [sherpa-onnx INT8 conversion](https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-2024-07-17.tar.bz2). See the [model terms](app/src/main/assets/notices/SenseVoiceSmall.md). The optional Japanese-to-Korean weights and test recordings are excluded.

| Component | Role and upstream terms |
| --- | --- |
| [Gradle wrapper](https://github.com/gradle/gradle/blob/master/LICENSE) | Build launcher, Apache 2.0 and upstream notices. |
| [Android Material Components](https://github.com/material-components/material-components-android), [OkHttp](https://github.com/square/okhttp), [Kuromoji](https://github.com/atilika/kuromoji) | UI, HTTP and Japanese tokenization. Check the dictionary notices in Kuromoji IPADIC. |
| [Google ML Kit](https://developers.google.com/ml-kit/terms) | On-device text recognition and translation. Check [translation attribution](https://developers.google.com/ml-kit/language/translation/translation-terms) before distribution. |
| [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx), [ONNX Runtime](https://github.com/microsoft/onnxruntime) | Speech and translation runtimes. The setup script fetches platform-specific Android or iOS artifacts separately. |
| [SenseVoice](https://github.com/FunAudioLLM/SenseVoice), [FunASR license information](https://github.com/modelscope/FunASR#license) | The setup script extracts model weights, tokens and optional test speech from a sherpa-onnx archive. See its LICENSE and upstream model conditions. |
| [Japanese–Korean model](https://huggingface.co/sappho192/aihub-ja-ko-translator), [Japanese BERT](https://huggingface.co/cl-tohoku/bert-base-japanese-v2), [KoGPT2](https://huggingface.co/skt/kogpt2-base-v2) | Optional conversion to per-channel 8-bit ONNX. Review all upstream conditions including the KoGPT2 noncommercial license and the AI Hub dataset notice in the model card. |

The setup scripts pin download checksums. Redistribution, commercial use and service access require evaluating each applicable license or agreement. The source license grants no rights to third-party models, services, training data or trademarks.
