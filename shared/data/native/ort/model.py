"""ort Release 에 올리는 음정 모델을 만든다. 결과는 build/model/ 에 둔다.

  pip install "onnxruntime==1.30.0" onnx numpy huggingface_hub   # 엔진과 같은 버전이어야 축소 빌드가 읽는다
  python model.py

  <버전>-rmvpe-int8.ort      Release 에 올리는 파일
  required_operators.config  여기의 것과 다르면 옮기고 엔진을 다시 빌드한다
"""
import os
import shutil
import subprocess
import sys

import numpy as np
import onnx
import onnxruntime
from huggingface_hub import hf_hub_download
from onnx import TensorProto, numpy_helper
from onnxruntime.quantization import QuantType, quantize_dynamic

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "build", "model")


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
    tmp = os.path.join(OUT, "tmp")
    ort_dir = os.path.join(OUT, "ort")
    os.makedirs(tmp, exist_ok=True)
    os.makedirs(ort_dir, exist_ok=True)
    os.environ["TMP"] = os.environ["TEMP"] = tmp  # 한글 경로면 양자화기가 실패한다
    fp32 = os.path.join(tmp, "rmvpe-fp32.onnx")
    fold_fp16_casts(hf_hub_download("Scicom-intl/rmvpe-onnx", "rmvpe.onnx"), fp32)
    quantize_dynamic(fp32, os.path.join(ort_dir, "rmvpe-int8.onnx"), weight_type=QuantType.QInt8)
    subprocess.run([sys.executable, "-m", "onnxruntime.tools.convert_onnx_models_to_ort", ort_dir,
                    "--optimization_style", "Fixed"], check=True)
    shutil.move(os.path.join(ort_dir, "rmvpe-int8.ort"), os.path.join(OUT, f"{onnxruntime.__version__}-rmvpe-int8.ort"))
    shutil.move(os.path.join(ort_dir, "required_operators.config"), os.path.join(OUT, "required_operators.config"))


if __name__ == "__main__":
    main()
