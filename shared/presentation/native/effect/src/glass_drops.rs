//! 유리에 맺힌 물방울의 상태. 셰이더는 시각만 보고 그려 방울끼리 닿는 것을 알 수 없으므로, 방울은
//! 여기서 하나씩 들고 움직인다. 방울은 다른 방울과 닿아 합쳐지거나 화면 아래로 나갈 때만 사라진다 —
//! 제자리에서 줄거나 갑자기 없어지면 물이 아니라 그림처럼 보인다.
//!
//! 좌표와 반지름은 화면 너비를 1 로 둔 값이고, y 는 아래로 자라며 화면 높이는 [GlassDrops::height] 다.

/// 작은 방울이 유리를 고르게 덮고, 합쳐져 커진 것만 흘러내린다.
const DROP_RATE: f32 = 8.0;
const DROPLET_RATE: f32 = 35.0;
pub const MAX_DROPS: usize = 500;
pub const MAX_DROPLETS: usize = 1200;
const MIN_R: f32 = 0.0022;
const MAX_R: f32 = 0.013;
const DROPLET_MIN_R: f32 = 0.0009;
const DROPLET_MAX_R: f32 = 0.0018;
/// 이보다 작은 방울은 표면 장력을 이기지 못해 흘러내리지 않는다. 빗방울 하나로는 닿지 않고 합쳐져야 넘는다.
const SLIDE_MIN_R: f32 = 0.55 * MAX_R;
/// 흘러내리는 방울이 구슬을 떨어뜨리는 간격(화면 너비 대비 이동 거리).
const BEAD_SPACING: f32 = 0.006;
/// 흘러내린 자리의 물막이 말라 사라지기까지(초). 그 뒤에는 구슬만 남는다.
const STREAK_LIFE: f32 = 1.5;
pub const MAX_STREAKS: usize = 300;
/// 두 방울의 가운데가 반지름 합의 이만큼 안이면 닿은 것이다.
const COLLISION: f32 = 0.65;
/// 합쳐질 때 잃는 물의 몫을 뺀 나머지.
const MERGE_KEEP: f32 = 0.8;

#[derive(Clone, Copy, Debug, PartialEq)]
pub struct Drop {
    pub x: f32,
    pub y: f32,
    pub r: f32,
    /// 아래로 내려가는 속도(화면 너비/초).
    pub momentum: f32,
    id: u32,
    /// 다음 구슬을 떨어뜨리기까지 남은 이동 거리.
    next_bead: f32,
}

/// 흘러내린 자리에 잠깐 남는 물막의 한 토막. [GlassDrops::step] 이 지날수록 가늘어진다.
#[derive(Clone, Copy, Debug, PartialEq)]
pub struct Streak {
    pub x: f32,
    /// 토막의 위아래 끝.
    pub top: f32,
    pub bottom: f32,
    /// 처음 생겼을 때의 반폭.
    pub r: f32,
    pub age: f32,
}

impl Streak {
    /// 지금의 반폭. 마를수록 0 으로 가늘어진다.
    pub fn width(&self) -> f32 {
        self.r * (1.0 - self.age / STREAK_LIFE).max(0.0)
    }
}

#[derive(Clone, Copy, Debug, PartialEq)]
pub struct Droplet {
    pub x: f32,
    pub y: f32,
    pub r: f32,
}

pub struct GlassDrops {
    pub drops: Vec<Drop>,
    pub droplets: Vec<Droplet>,
    pub streaks: Vec<Streak>,
    pub height: f32,
    rng: u64,
    /// 매 프레임 새로 할당하지 않게 들고 있는 작업 버퍼.
    moving: Vec<(f32, f32, f32)>,
    next_id: u32,
}

impl GlassDrops {
    pub fn new(height: f32, seed: u64) -> Self {
        Self { drops: Vec::new(), droplets: Vec::new(), streaks: Vec::new(), height, rng: seed.max(1), moving: Vec::new(), next_id: 0 }
    }

    fn rand(&mut self) -> f32 {
        // xorshift64. 결과를 재현할 수 있어야 테스트가 같은 비를 본다.
        self.rng ^= self.rng << 13;
        self.rng ^= self.rng >> 7;
        self.rng ^= self.rng << 17;
        (self.rng >> 40) as f32 / (1u64 << 24) as f32
    }

    /// 평균이 [expected] 인 개수. 한 프레임에 여럿이 떨어질 수 있다.
    fn count(&mut self, expected: f32) -> usize {
        expected.floor() as usize + usize::from(self.rand() < expected.fract())
    }

    pub fn step(&mut self, dt: f32) {
        let dt = dt.clamp(0.0, 0.1);
        self.rain(dt);
        for s in &mut self.streaks {
            s.age += dt;
        }
        self.streaks.retain(|s| s.age < STREAK_LIFE);
        self.slide(dt);
        self.merge();
        self.wipe_droplets();
        let height = self.height;
        self.drops.retain(|d| d.r > 0.0 && d.y - d.r <= height);
    }

    fn rain(&mut self, dt: f32) {
        for _ in 0..self.count(DROP_RATE * dt) {
            let r = MIN_R + (MAX_R - MIN_R) * self.rand().powf(2.5);
            let (x, y) = (self.rand(), self.rand() * self.height);
            self.land(x, y, r);
        }
        for _ in 0..self.count(DROPLET_RATE * dt) {
            if self.droplets.len() >= MAX_DROPLETS {
                break;
            }
            let r = DROPLET_MIN_R + (DROPLET_MAX_R - DROPLET_MIN_R) * self.rand();
            let (x, y) = (self.rand(), self.rand() * self.height);
            self.droplets.push(Droplet { x, y, r });
        }
    }

    /// 빗방울이 이미 맺힌 방울 위에 떨어지면 따로 생기지 않고 그 방울을 키운다.
    /// 유리가 차면 아직 흘러내릴 만큼 크지 않은 쉬는 방울 중 가장 오래된 것에 떨어뜨려, 작은 방울이 제자리에 남지 않고
    /// 흘러내림이 처음처럼 이어진다. 그런 방울이 없으면 남은 것은 곧 흘러내릴 방울뿐이라 그 비는 버린다.
    fn land(&mut self, x: f32, y: f32, r: f32) {
        if let Some(hit) = self.drops.iter_mut().find(|d| touches(d.x, d.y, d.r, x, y, r)) {
            hit.r = merged_radius(hit.r, r);
            return;
        }
        if self.drops.len() >= MAX_DROPS {
            let next_id = self.next_id;
            let small = self.drops.iter_mut().filter(|d| d.momentum == 0.0 && d.r < SLIDE_MIN_R);
            if let Some(oldest) = small.max_by_key(|d| next_id.wrapping_sub(d.id)) {
                oldest.r = merged_radius(oldest.r, r);
            }
            return;
        }
        let id = self.next_id;
        self.next_id = self.next_id.wrapping_add(1);
        self.drops.push(Drop { x, y, r, momentum: 0.0, id, next_bead: BEAD_SPACING });
    }

    fn slide(&mut self, dt: f32) {
        let frames = dt * 30.0;
        let mut beads = Vec::new();
        let mut streaks = Vec::new();
        for i in 0..self.drops.len() {
            let kick = self.rand();
            let amount = self.rand();
            let wander = self.rand();
            let bead_r = self.rand();
            let d = &mut self.drops[i];
            // 큰 방울일수록 자주 미끄러진다. 한 번 미끄러지면 빠르게 내려가다 마찰로 멈칫한다.
            if d.r >= SLIDE_MIN_R && kick < (d.r / MAX_R) * dt * 1.2 {
                d.momentum += (0.15 + 0.25 * amount) * (d.r / MAX_R);
            }
            d.momentum *= 0.96f32.powf(frames);
            if d.momentum < 0.003 {
                d.momentum = 0.0;
                continue;
            }
            let moved = d.momentum * dt;
            let top = d.y - d.r * 0.6;
            d.y += moved;
            d.x += (wander - 0.5) * moved * 0.3;
            // 지나간 자리에 물막을 남기고, 일정 거리마다 구슬을 떨어뜨린다. 그만큼 방울은 작아진다.
            streaks.push(Streak { x: d.x, top, bottom: d.y - d.r * 0.3, r: d.r * 0.22, age: 0.0 });
            d.next_bead -= moved;
            if d.next_bead <= 0.0 {
                d.next_bead = BEAD_SPACING * (0.7 + 0.6 * bead_r);
                beads.push(Droplet { x: d.x, y: d.y - d.r * 1.1, r: d.r * (0.06 + 0.06 * bead_r) });
                d.r *= 0.995;
            }
        }
        // 구슬은 방울이 아니라 물보라다. 방울과 같은 모양이면 물줄기가 아니라 방울을 복제한 것처럼 보인다.
        let room = MAX_DROPLETS.saturating_sub(self.droplets.len());
        self.droplets.extend(beads.into_iter().take(room));
        let room = MAX_STREAKS.saturating_sub(self.streaks.len());
        self.streaks.extend(streaks.into_iter().take(room));
    }

    /// 움직이는 방울이 닿은 방울을 흡수한다. 흡수된 방울은 그 자리에서 움직이는 방울에 덮여 있으므로
    /// 사라지는 순간이 보이지 않는다.
    fn merge(&mut self) {
        let n = self.drops.len();
        for i in 0..n {
            if self.drops[i].momentum <= 0.0 || self.drops[i].r <= 0.0 {
                continue;
            }
            for j in 0..n {
                if i == j || self.drops[j].r <= 0.0 {
                    continue;
                }
                let (a, b) = (self.drops[i], self.drops[j]);
                if !touches(a.x, a.y, a.r, b.x, b.y, b.r) {
                    continue;
                }
                let d = &mut self.drops[i];
                d.r = merged_radius(a.r, b.r).min(MAX_R * 1.3);
                d.momentum += 0.08;
                self.drops[j].r = 0.0;
            }
        }
    }

    /// 흘러내리는 방울이 지나간 자리의 물보라는 그 방울에 덮여 쓸려 간다.
    fn wipe_droplets(&mut self) {
        let mut moving = std::mem::take(&mut self.moving);
        moving.clear();
        moving.extend(self.drops.iter().filter(|d| d.momentum > 0.0 && d.r > 0.0).map(|d| (d.x, d.y, d.r)));
        if !moving.is_empty() {
            self.droplets.retain(|p| moving.iter().all(|&(x, y, r)| (p.x - x).hypot(p.y - y) > r * 0.9));
        }
        self.moving = moving;
    }
}

fn touches(ax: f32, ay: f32, ar: f32, bx: f32, by: f32, br: f32) -> bool {
    (ax - bx).hypot(ay - by) < (ar + br) * COLLISION
}

fn merged_radius(a: f32, b: f32) -> f32 {
    (a * a + MERGE_KEEP * b * b).sqrt()
}

#[cfg(test)]
mod tests {
    use super::*;

    fn run(seconds: f32) -> GlassDrops {
        let mut sim = GlassDrops::new(0.46, 7);
        for _ in 0..(seconds * 30.0) as usize {
            sim.step(1.0 / 30.0);
        }
        sim
    }

    #[test]
    fn drizzle_stays_sparse() {
        let sim = run(600.0);
        assert!(sim.drops.len() <= MAX_DROPS);
        assert!(sim.streaks.len() <= MAX_STREAKS);
        assert!(sim.droplets.len() <= MAX_DROPLETS);
        assert!(!sim.drops.is_empty() && !sim.droplets.is_empty());
    }

    #[test]
    fn drops_disappear_only_by_merging_or_leaving_the_screen() {
        let mut sim = GlassDrops::new(0.46, 11);
        for _ in 0..(300 * 30) {
            let before = sim.drops.clone();
            sim.step(1.0 / 30.0);
            for gone in before.iter().filter(|b| sim.drops.iter().all(|d| d.id != b.id)) {
                // 이번 프레임에 새로 밀린 만큼까지 친다. 한 번 밀려도 한 프레임에 0.02 를 넘게 가지 않는다.
                let left_screen = gone.y + gone.momentum / 30.0 + 0.02 - gone.r > sim.height;
                let absorbed = sim.drops.iter().any(|d| d.momentum > 0.0 && (d.x - gone.x).hypot(d.y - gone.y) < (d.r + gone.r));
                assert!(left_screen || absorbed, "{gone:?} vanished on its own");
            }
        }
    }

    #[test]
    fn resting_drops_keep_their_size() {
        let mut sim = GlassDrops::new(0.46, 3);
        sim.drops.push(Drop { x: 0.5, y: 0.2, r: MIN_R, momentum: 0.0, id: 9999, next_bead: BEAD_SPACING });
        for _ in 0..(60 * 30) {
            sim.step(1.0 / 30.0);
        }
        if let Some(d) = sim.drops.iter().find(|d| d.id == 9999) {
            assert!(d.r >= MIN_R);
        }
    }

    #[test]
    fn sliding_drop_absorbs_what_it_touches_and_wipes_droplets() {
        let mut sim = GlassDrops::new(0.46, 5);
        sim.drops.push(Drop { x: 0.5, y: 0.1, r: MAX_R, momentum: 0.05, id: 1000, next_bead: 9.0 });
        sim.drops.push(Drop { x: 0.5, y: 0.105, r: MIN_R, momentum: 0.0, id: 1001, next_bead: BEAD_SPACING });
        sim.droplets.push(Droplet { x: 0.5, y: 0.1, r: DROPLET_MIN_R });
        sim.merge();
        sim.wipe_droplets();
        sim.drops.retain(|d| d.r > 0.0);
        assert!(sim.drops.iter().all(|d| d.id != 1001));
        assert!(sim.drops.iter().find(|d| d.id == 1000).unwrap().r > MAX_R);
        assert!(sim.droplets.is_empty());
    }

    #[test]
    fn rain_landing_on_a_drop_grows_it_instead_of_stacking() {
        let mut sim = GlassDrops::new(0.46, 5);
        sim.land(0.5, 0.2, MIN_R);
        sim.land(0.5, 0.2, MIN_R);
        assert_eq!(sim.drops.len(), 1);
        assert!(sim.drops[0].r > MIN_R);
    }

    #[test]
    fn rain_on_full_glass_grows_the_oldest_small_resting_drop() {
        let mut sim = GlassDrops::new(0.46, 5);
        for i in 0..MAX_DROPS {
            sim.land((i % 25) as f32 * 0.04 + 0.02, (i / 25) as f32 * 0.022 + 0.01, MIN_R);
        }
        sim.drops[0].momentum = 0.05;
        sim.drops[1].r = SLIDE_MIN_R;
        sim.land(0.5, 0.455, MIN_R);
        assert_eq!(sim.drops.len(), MAX_DROPS);
        assert_eq!(sim.drops[0].r, MIN_R);
        assert_eq!(sim.drops[1].r, SLIDE_MIN_R);
        assert_eq!(sim.drops[2].r, merged_radius(MIN_R, MIN_R));
    }
}
