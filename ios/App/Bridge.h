#include <sherpa-onnx/c-api/c-api.h>

static inline const SherpaOnnxOfflineRecognizer *OTCreate(const char *model, const char *tokens) {
    SherpaOnnxOfflineRecognizerConfig config = {0};
    config.feat_config.sample_rate = 16000;
    config.feat_config.feature_dim = 80;
    config.model_config.sense_voice.model = model;
    config.model_config.sense_voice.language = "auto";
    config.model_config.sense_voice.use_itn = 1;
    config.model_config.tokens = tokens;
    config.model_config.num_threads = 2;
    config.model_config.provider = "cpu";
    config.decoding_method = "greedy_search";
    return SherpaOnnxCreateOfflineRecognizer(&config);
}
