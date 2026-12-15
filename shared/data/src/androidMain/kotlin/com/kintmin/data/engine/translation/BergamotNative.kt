package com.kintmin.data.engine.translation

import androidx.annotation.Keep

/** `shared/data/native/bergamot` 의 JNI 입구. JNI 심볼이 이 클래스의 패키지·이름으로 묶여 R8 이 이름을 바꾸지 못하게 둔다. */
@Keep
internal object BergamotNative {

    /**
     * [configs] 는 모델 설정이고, 둘이면 첫째의 결과를 둘째로 다시 번역한다. 문자열은 모두 UTF-8 바이트다.
     * 받은 엔진을 `System.load` 한 뒤에만 부른다.
     */
    @JvmStatic external fun translate(configs: Array<ByteArray>, lines: Array<ByteArray>): Array<ByteArray>
}
