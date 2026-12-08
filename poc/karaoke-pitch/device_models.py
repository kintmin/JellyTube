"""기기 PoC 가 쓰는 모델을 만든다(run.sh 가 받은 models/ 의 원본에서).

  python device_models.py

  models/rmvpe-fp32.onnx         fp16 가중치 + Cast 를 fp32 가중치로 접은 것(양자화의 입력)
  models/rmvpe-int8.onnx         동적 양자화(가중치 int8) — 기기 PoC 의 B2
  models/scnet-vocals.int8.onnx  SCNet 출력 16채널에서 보컬 4채널만 남긴 것 — 기기 PoC 의 A1

기기에 올리기: adb push models/<파일> /sdcard/Android/data/<앱 id>/files/models/
"""
import os

import onnx
import numpy as np
from onnx import TensorProto, helper, numpy_helper
from onnxruntime.quantization import QuantType, quantize_dynamic


def fold_fp16_casts(src, dst):
    # 양자화기는 Cast 뒤에 있는 가중치를 Conv 가중치로 알아보지 못한다
    m = onnx.load(src)
    g = m.graph
    inits = {i.name: i for i in g.initializer}
    keep = []
    for n in g.node:
        if n.op_type == "Cast" and n.input[0] in inits and inits[n.input[0]].data_type == TensorProto.FLOAT16:
            g.initializer.append(numpy_helper.from_array(numpy_helper.to_array(inits[n.input[0]]).astype(np.float32), n.output[0]))
        else:
            keep.append(n)
    del g.node[:]
    g.node.extend(keep)
    used = {i for n in g.node for i in n.input}
    alive = [i for i in g.initializer if i.name in used]
    del g.initializer[:]
    g.initializer.extend(alive)
    onnx.save(m, dst)


def scnet_vocals_only(src, dst):
    # 원본 출력 [1,16,2049,476] 을 기기가 받으면 구간마다 62MB 를 복사한다. 보컬은 12~15 채널이다.
    m = onnx.load(src)
    g = m.graph
    out = g.output[0].name
    for name, value in [("v_starts", 12), ("v_ends", 16), ("v_axes", 1)]:
        g.initializer.append(helper.make_tensor(name, TensorProto.INT64, [1], [value]))
    g.node.append(helper.make_node("Slice", [out, "v_starts", "v_ends", "v_axes"], ["vocals_spec"]))
    g.output.pop()
    g.output.append(helper.make_tensor_value_info("vocals_spec", TensorProto.FLOAT, [1, 4, 2049, 476]))
    onnx.save(m, dst)


def main():
    os.makedirs("out/tmp", exist_ok=True)
    os.environ["TMP"] = os.environ["TEMP"] = os.path.abspath("out/tmp")  # 한글 경로면 양자화기가 실패한다
    fold_fp16_casts("models/rmvpe.onnx", "models/rmvpe-fp32.onnx")
    quantize_dynamic("models/rmvpe-fp32.onnx", "models/rmvpe-int8.onnx", weight_type=QuantType.QInt8)
    scnet_vocals_only("models/scnet.int8.onnx", "models/scnet-vocals.int8.onnx")
    for f in ["rmvpe-fp32.onnx", "rmvpe-int8.onnx", "scnet-vocals.int8.onnx"]:
        print(f, round(os.path.getsize(f"models/{f}") / 2**20, 1), "MB")


if __name__ == "__main__":
    main()
