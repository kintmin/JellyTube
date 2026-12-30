# 악기 소리의 출처

앱은 악기 소리를 모두 계산해서 낸다. 그 계산이 어떤 연구와 녹음, 어떤 기계에 기대는지 모은다. 소리를 고칠 때 근거가 있는 값과
우리가 고른 값을 여기서 가린다.

**확정한 소리만 적는다.** 시험하는 소리는 확정한 뒤에 더한다.

## 읽는 법

- 표시가 없는 것은 본문이나 그 페이지를 열어 확인했다. **(초록)** 은 초록까지만, **(인용)** 은 다른 글이 옮긴 내용까지만 보았다.
- NESdev 위키는 누구나 고칠 수 있으므로 2026년 12월의 내용으로 본다. 공개된 사본(nesdev-wiki.nes.science)에서 본문을 확인했다.
- **녹음은 앱에도 저장소에도 넣지 않는다.** 재서 나온 수만 쓴다.

## 8비트 소리

패미컴(NES)의 소리 칩 Ricoh 2A03 이 소리를 내는 방식을 흉내 낸다. **공개된 음원이나 샘플을 가져온 것이 아니다.** 작곡 프로그램
REAPER 에서 쓰려고 직접 만든 악기를 앱으로 옮겼다. 그 악기를 만들 때 무엇을 보았는지는 기록에 없어, 코드의 값을 하드웨어 기록과
하나씩 맞춰 출처를 되짚었다. 표의 위 다섯 줄은 칩의 기록과 모두 일치한다.

| 앱이 기대는 것 | 출처 |
|---|---|
| 펄스파의 폭 12.5%, 25%, 50% | [APU Pulse](https://www.nesdev.org/wiki/APU_Pulse) |
| 높이가 16단이고 32칸을 되풀이하는 삼각파 | [APU Triangle](https://www.nesdev.org/wiki/APU_Triangle) |
| 15비트 레지스터로 만드는 잡음. 비트 0 을 보통은 비트 1 과, 금속성 소리는 비트 6 과 견줘 되먹인다 | [APU Noise](https://www.nesdev.org/wiki/APU_Noise) |
| 16단계 음량 | [APU Envelope](https://www.nesdev.org/wiki/APU_Envelope) |
| 마지막에 거는 필터. 37Hz 아래를 더는 것은 패미컴의 값이고 14kHz 위를 더는 것은 NES 의 값이다 | [APU Mixer](https://www.nesdev.org/wiki/APU_Mixer) |
| 킥과 탐은 삼각파의 높이를 빠르게 떨어뜨리고, 스네어와 하이햇은 잡음을 짧게 끊는 것 | [Magical 8 Bit](https://cooldudezone.substack.com/p/magical-8-bit) |
| 펄스파의 모서리를 다듬어 높은 음에서 나는 잡음을 줄이는 것(PolyBLEP) | Välimäki, Huovilainen (2007). Antialiasing Oscillators in Subtractive Synthesis. *IEEE Signal Processing Magazine* 24(2), 116–125. **(초록)** |

칩과 다른 것:

- 칩은 펄스파 둘과 삼각파, 잡음을 하나씩만 내지만 앱은 레이어마다 여덟 음까지 함께 낸다. 화음을 칠 수 있어야 한다.
- 칩의 삼각파는 음량을 바꾸지 못하지만 앱에서는 세기를 따른다.
- 떨림, 잦아드는 빠르기, 드럼마다의 높이와 길이는 우리가 고른 값이라 출처가 없다. 드럼에 쓰는 잡음의 빠르기 400, 200, 90, 30kHz 는
  칩의 표에 있는 447, 224, 112, 28kHz 에 가깝다.

## 피아노

줄과 해머와 공명판을 계산해 낸다.

| 앱이 기대는 것 | 출처 |
|---|---|
| 해머가 줄을 치는 힘에서 배음을 하나씩 만들고, 배음마다 따로 잦아들게 하는 구조 | Bank, Zambon, Fontana (2010). A Modal-Based Real-Time Piano Synthesizer. *IEEE Transactions on Audio, Speech, and Language Processing* 18(4), 809–821. [본문](https://home.mit.bme.hu/~bank/publist/taslp10.pdf) |
| 치지 않은 줄의 공명을 열두 줄로 나타내는 것 | Lehtonen, Penttinen, Rauhala, Välimäki (2007). Analysis and modeling of piano sustain-pedal effects. *Journal of the Acoustical Society of America* 122, 1787. **(인용)** [Zambon, Lehtonen, Bank (2008)](https://home.mit.bme.hu/~bank/publist/dafx08ped.pdf) |
| 줄의 길이와 무게, 해머의 무게와 단단함 | Chaigne, Askenfelt (1994). Numerical simulations of piano strings. I. *Journal of the Acoustical Society of America* 95(2), 1112–1118. **(인용)** |
| 건반마다 소리가 잦아드는 빠르기와 배음이 정수배에서 벗어난 정도, 음색 | [아이오와대학교의 스타인웨이 B 녹음](https://theremin.music.uiowa.edu/MISpiano.html) |
| 공명의 크기와 길이 | [알토대학교의 페달 비교 녹음](https://research.spa.aalto.fi/publications/papers/dafx08-pedal/) |

## 소리의 크기

| 앱이 기대는 것 | 출처 |
|---|---|
| 반주를 멜로디보다 조금 작게 둔다 | Gerdes, Siedenburg (2023). Lead-vocal level in recordings of popular music 1946–2020. *JASA Express Letters* 3(4), 043201. [doi](https://doi.org/10.1121/10.0017773) **(초록)** |
| 사람이 느끼는 크기로 재는 법 | [ITU-R BS.1770](https://www.itu.int/rec/R-REC-BS.1770) |
| 화음끼리의 차이가 들리는 소리인지 가릴 때 재는 거칠기 | Harrison, Pearce (2020). Simultaneous consonance in music perception and composition. *Psychological Review* 127(2), 216–244. [incon](https://github.com/pmcharrison/incon) |
