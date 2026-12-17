#include <jni.h>

#include <memory>
#include <string>
#include <vector>

#include "translator/parser.h"
#include "translator/response_options.h"
#include "translator/service.h"
#include "translator/translation_model.h"

using namespace marian::bergamot;

namespace {

// 문자열은 UTF-8 바이트로 주고받는다 — JNI 의 modified UTF-8 은 이모지 같은 4바이트 문자를 다르게 적는다.
std::string toString(JNIEnv *env, jbyteArray bytes) {
  jsize length = env->GetArrayLength(bytes);
  std::string out(static_cast<size_t>(length), '\0');
  env->GetByteArrayRegion(bytes, 0, length, reinterpret_cast<jbyte *>(out.data()));
  return out;
}

std::vector<std::string> toStrings(JNIEnv *env, jobjectArray array) {
  std::vector<std::string> out;
  for (jsize i = 0; i < env->GetArrayLength(array); ++i) {
    auto bytes = static_cast<jbyteArray>(env->GetObjectArrayElement(array, i));
    out.push_back(toString(env, bytes));
    env->DeleteLocalRef(bytes);
  }
  return out;
}

}  // namespace

extern "C" JNIEXPORT jobjectArray JNICALL Java_com_kintmin_data_engine_translation_BergamotNative_translate(
    JNIEnv *env, jclass, jobjectArray configs, jobjectArray lines) {
  try {
    std::vector<std::shared_ptr<TranslationModel>> models;
    for (const auto &config : toStrings(env, configs)) {
      models.push_back(std::make_shared<TranslationModel>(parseOptionsFromString(config, /*validate=*/false)));
    }
    auto sources = toStrings(env, lines);
    std::vector<ResponseOptions> options(sources.size());
    BlockingService service(BlockingService::Config{});
    auto responses = models.size() == 1
                         ? service.translateMultiple(models[0], std::move(sources), options)
                         : service.pivotMultiple(models[0], models[1], std::move(sources), options);

    jobjectArray out = env->NewObjectArray(static_cast<jsize>(responses.size()), env->FindClass("[B"), nullptr);
    for (size_t i = 0; i < responses.size(); ++i) {
      const std::string &text = responses[i].target.text;
      jbyteArray bytes = env->NewByteArray(static_cast<jsize>(text.size()));
      env->SetByteArrayRegion(bytes, 0, static_cast<jsize>(text.size()), reinterpret_cast<const jbyte *>(text.data()));
      env->SetObjectArrayElement(out, static_cast<jsize>(i), bytes);
      env->DeleteLocalRef(bytes);
    }
    return out;
  } catch (const std::exception &e) {
    env->ThrowNew(env->FindClass("java/lang/RuntimeException"), e.what());
    return nullptr;
  }
}
