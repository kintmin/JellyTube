package com.kintmin.presentation.port.sensor

/** 걸음 수를 덜어낸 출시 버전의 자리. 설정 화면이 생성자로 받으므로 없으면 DI 가 터진다. 진입점이 닫혀 있어 불리지 않는다. */
object UnavailableStepMeasurementController : StepMeasurementController {
    override fun start() = Unit

    override fun stop() = Unit
}
