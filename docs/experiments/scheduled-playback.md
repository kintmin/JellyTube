# 정한 시각에 플레이리스트 틀기

상태: 보류
다시 보는 조건: 하려던 일을 자꾸 빠뜨려서 이 기능이 필요하다는 실제 요청이 나오면

## 무엇을 하려 했나

출근, 운동, 공부 시작, 취침처럼 정해진 때에 고른 플레이리스트를 트는 것. 앱이 꺼져 있으면 그
시각에 알림을 띄우고, 누르면 재생한다. 음악으로 행동을 유도할 수 있다는 의견에서 나왔다.

## 왜 지금 없나

**필요한 사람이 거의 남지 않는다.**

- **그 시간에 듣는 것이 정해진 사람은 이미 스스로 튼다.** 알림만 하나 늘어난다.
- **관심 없는 사람은 예약을 만들지 않는다.**
- **하고 싶은데 자꾸 빠뜨리는 사람에게만 쓸모가 있다.** 이 사람도 기본 알람이나 캘린더로 대부분
  해결되고, 이 앱이 더해 주는 것은 누르면 바로 재생된다는 것 하나다.

**음악이 행동을 돕는다는 근거는 있지만, 알림이 돕는다는 근거는 약하다.** 둘은 다른 이야기다.

| 물음 | 알려진 것 | 출처 |
|---|---|---|
| 사람들은 시간대마다 다르게 듣나 | 그렇다. Spotify 재생 20억 건이 하루 다섯 시간대로 나뉘고, 곡보다 플레이리스트에서 뚜렷하다 | [1] |
| 음악이 운동을 돕나 | 기분(g=0.48)과 수행(g=0.31)이 좋아진다. 효과는 작은 편이다 | [2] |
| 음악이 운동의 **시작**을 돕나 | 운동 전에 직접 고른 음악을 들은 쪽이 대조군보다 자주 운동했다. 50명 규모다 | [3] |
| 음악이 잠을 돕나 | 불면 증상이 있는 성인이 스스로 매긴 수면의 질이 좋아진다. 근거 확실성은 중간이다 | [4] |
| 음악이 공부를 돕나 | 가사 있는 음악은 독해와 기억을 방해했고, 가사 없는 음악은 돕지도 방해하지도 않았다. 공부 중에 튼 결과다 | [5] |
| 알림이 행동을 계속 바꾸나 | 걷기 제안 알림은 처음에 걸음을 66% 늘렸지만 6주 동안 효과가 줄었다. 44명 규모다 | [6] |
| 알림이 습관을 만드나 | 4주 연구에서 반복은 도왔지만 습관이 되는 것은 방해했다 | [7] |

공부의 시작을 돕는지, 출근에 어떤 영향을 주는지, 같은 음악이 되풀이되면 습관의 신호가 되는지를
직접 잰 연구는 찾지 못했다.

**꺼진 앱이 스스로 소리를 내는 길은 좁다.**

- **Android 17 은 백그라운드 오디오를 제한한다.** targetSdk 37 이면 화면 없이 시작한 일반 미디어
  재생은 오류 없이 무음이 된다. `USAGE_ALARM` 스트림과 정확한 알람 권한을 함께 쓰면 예외지만,
  그러면 알람 앱을 만드는 일이 된다. 알림을 눌러 시작한 재생은 허용된다. [8]
- **Android 의 정확한 알람 권한(`SCHEDULE_EXACT_ALARM`)은 새로 설치한 앱에 주어지지 않는다.** 권한
  없이 예약하면 한 시간까지 늦을 수 있다. `setWindow` 로 창을 좁혀도 10분이 최소이고, Doze 중이면
  더 늦다. [9]
- **iOS 의 제약은 Apple 문서로 확인하지 못했다.** 다시 볼 때 `AudioPlaybackIntent` 로 단축어
  자동화에 재생 동작을 내줄 수 있는지부터 확인한다.

## 출처

2026-12-25 에 조사했다. **[8] 과 [9] 는 원문을 읽었고, [1]~[7] 은 원문이나 초록을 직접 열지 못해
검색 결과의 요약으로만 확인했다.** 수치를 근거로 결정을 뒤집으려면 원문을 먼저 본다.

1. Heggli, Stupacher, Vuust (2021). Diurnal fluctuations in musical preference. *Royal Society Open
   Science*. <https://pmc.ncbi.nlm.nih.gov/articles/PMC8580447/>
2. Terry, Karageorghis 외 (2020). Effects of music in exercise and sport: A meta-analytic review.
   *Psychological Bulletin*, 146(2), 91–117. <https://pubmed.ncbi.nlm.nih.gov/31804098/>
3. Hallett, Lamont (2019). Evaluation of a motivational pre-exercise music intervention. *Journal of
   Health Psychology*, 24(3), 309–320. <https://journals.sagepub.com/doi/abs/10.1177/1359105316674267>
4. Jespersen 외 (2022). Listening to music for insomnia in adults. *Cochrane Database of Systematic
   Reviews*, CD010459. <https://pubmed.ncbi.nlm.nih.gov/36000763/>
5. Souza, Barbosa (2023). Should We Turn off the Music? Music with Lyrics Interferes with Cognitive
   Tasks. *Journal of Cognition*, 6(1), 24. <https://pmc.ncbi.nlm.nih.gov/articles/PMC10162369/>
6. Klasnja 외 (2019). Efficacy of Contextually Tailored Suggestions for Physical Activity: A
   Micro-randomized Optimization Trial of HeartSteps. *Annals of Behavioral Medicine*, 53(6), 573–582.
   <https://pubmed.ncbi.nlm.nih.gov/30192907/>
7. Stawarz, Cox, Blandford (2015). Beyond Self-Tracking and Reminders: Designing Smartphone Apps That
   Support Habit Formation. *CHI 2015*. <https://discovery.ucl.ac.uk/id/eprint/1468224/>
8. Android Developers. Background audio hardening.
   <https://developer.android.com/about/versions/17/changes/bg-audio>
9. Android Developers. Schedule alarms.
   <https://developer.android.com/develop/background-work/services/alarms>
