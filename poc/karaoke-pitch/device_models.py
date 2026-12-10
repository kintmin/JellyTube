"""기기에 올리는 모델을 만든다(run.sh 가 받은 models/rmvpe.onnx 에서).

  python device_models.py

  models/rmvpe-fp32.onnx   fp16 가중치 + Cast 를 fp32 가중치로 접은 것(양자화의 입력)
  models/rmvpe-int8.onnx   동적 양자화(가중치 int8)
"""
import os

import onnx
import numpy as np
from onnx import TensorProto, numpy_helper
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


def main():
    os.makedirs("out/tmp", exist_ok=True)
    os.environ["TMP"] = os.environ["TEMP"] = os.path.abspath("out/tmp")  # 한글 경로면 양자화기가 실패한다
    fold_fp16_casts("models/rmvpe.onnx", "models/rmvpe-fp32.onnx")
    quantize_dynamic("models/rmvpe-fp32.onnx", "models/rmvpe-int8.onnx", weight_type=QuantType.QInt8)
    for f in ["rmvpe-fp32.onnx", "rmvpe-int8.onnx"]:
        print(f, round(os.path.getsize(f"models/{f}") / 2**20, 1), "MB")


if __name__ == "__main__":
    main()
