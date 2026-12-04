//! 유리에 맺힌 물방울의 상태. 셰이더는 시각만 보고 그려 방울끼리 닿는 것을 알 수 없으므로, 방울은
//! 여기서 하나씩 들고 움직인다. 방울은 다른 방울과 닿아 합쳐지거나 화면 아래로 나갈 때만 사라진다 —
//! 제자리에서 줄거나 갑자기 없어지면 물이 아니라 그림처럼 보인다.
//!
//! 좌표와 반지름은 화면 너비를 1 로 둔 값이고, y 는 아래로 자라며 화면 높이는 [GlassDrops::height] 다.

/// 추적추적 내리는 비. 많이 오는 비가 아니다.
const DROP_RATE: f32 = 0.6;
const DROPLET_RATE: f32 = 4.0;
pub const MAX_DROPS: usize = 50;
pub const MAX_DROPLETS: usize = 200;
const MIN_R: f32 = 0.006;
const MAX_R: f32 = 0.022;
const DROPLET_MIN_R: f32 = 0.0012;
const DROPLET_MAX_R: f32 = 0.0028;
/// 이보다 작은 방울은 표면 장력을 이기지 못해 흘러내리지 않는다.
const SLIDE_MIN_R: f32 = 0.35 * MAX_R;
/// 흘러내리는 방울이 구슬을 떨어뜨리는 간격(화면 너비 대비 이동 거리).
const BEAD_SPACING: f32 = 0.012;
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
    /// 닿은 직후 퍼졌다가 돌아오는 정도. 0 이 제 모양이다.
    pub spread: f32,
    id: u32,
    /// 이 방울을 떨어뜨린 방울. 막 떨어진 물줄기 방울을 곧바로 다시 흡수하지 않게 한다.
    parent: Option<u32>,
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
    next_id: u32,
}

impl GlassDrops {
    pub fn new(height: f32, seed: u64) -> Self {
        Self { drops: Vec::new(), droplets: Vec::new(), streaks: Vec::new(), height, rng: seed.max(1), next_id: 0 }
    }

    fn rand(&mut self) -> f32 {
        // xorshift64. 결과를 재현할 수 있어야 테스트가 같은 비를 본다.
        self.rng ^= self.rng << 13;
        self.rng ^= self.rng >> 7;
        self.rng ^= self.rng << 17;
        (self.rng >> 40) as f32 / (1u64 << 24) as f32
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
        if self.drops.len() < MAX_DROPS && self.rand() < DROP_RATE * dt {
            let r = MIN_R + (MAX_R - MIN_R) * self.rand().powi(3);
            let (x, y) = (self.rand(), self.rand() * self.height);
            self.land(x, y, r);
        }
        if self.droplets.len() < MAX_DROPLETS && self.rand() < DROPLET_RATE * dt {
            let r = DROPLET_MIN_R + (DROPLET_MAX_R - DROPLET_MIN_R) * self.rand();
            let (x, y) = (self.rand(), self.rand() * self.height);
            self.droplets.push(Droplet { x, y, r });
        }
    }

    /// 빗방울이 이미 맺힌 방울 위에 떨어지면 따로 생기지 않고 그 방울을 키운다.
    fn land(&mut self, x: f32, y: f32, r: f32) {
        if let Some(hit) = self.drops.iter_mut().find(|d| touches(d.x, d.y, d.r, x, y, r)) {
            hit.r = merged_radius(hit.r, r);
            hit.spread = 1.0;
            return;
        }
        let id = self.next_id;
        self.next_id = self.next_id.wrapping_add(1);
        self.drops.push(Drop { x, y, r, momentum: 0.0, spread: 1.0, id, parent: None, next_bead: BEAD_SPACING });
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
            d.spread *= 0.6f32.powf(frames);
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
                beads.push((d.x, d.y - d.r * 1.1, d.r * (0.15 + 0.15 * bead_r), d.id));
                d.r *= 0.985;
            }
        }
        for (x, y, r, parent) in beads {
            if self.drops.len() >= MAX_DROPS * 3 {
                break;
            }
            let id = self.next_id;
            self.next_id = self.next_id.wrapping_add(1);
            self.drops.push(Drop { x, y, r, momentum: 0.0, spread: 0.0, id, parent: Some(parent), next_bead: BEAD_SPACING });
        }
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
                if b.parent == Some(a.id) || !touches(a.x, a.y, a.r, b.x, b.y, b.r) {
                    continue;
                }
                let d = &mut self.drops[i];
                d.r = merged_radius(a.r, b.r).min(MAX_R * 1.3);
                d.momentum += 0.08;
                d.spread = 0.5;
                self.drops[j].r = 0.0;
            }
        }
    }

    /// 흘러내리는 방울이 지나간 자리의 물보라는 그 방울에 덮여 쓸려 간다.
    fn wipe_droplets(&mut self) {
        let moving: Vec<(f32, f32, f32)> =
            self.drops.iter().filter(|d| d.momentum > 0.0 && d.r > 0.0).map(|d| (d.x, d.y, d.r)).collect();
        if moving.is_empty() {
            return;
        }
        self.droplets.retain(|p| moving.iter().all(|&(x, y, r)| (p.x - x).hypot(p.y - y) > r * 0.9));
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
        assert!(sim.drops.len() <= MAX_DROPS * 3);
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
                let left_screen = gone.y + gone.momentum / 30.0 - gone.r > sim.height;
                let absorbed = sim.drops.iter().any(|d| d.momentum > 0.0 && (d.x - gone.x).hypot(d.y - gone.y) < (d.r + gone.r));
                assert!(left_screen || absorbed, "{gone:?} vanished on its own");
            }
        }
    }

    #[test]
    fn resting_drops_keep_their_size() {
        let mut sim = GlassDrops::new(0.46, 3);
        sim.drops.push(Drop { x: 0.5, y: 0.2, r: MIN_R, momentum: 0.0, spread: 0.0, id: 9999, parent: None, next_bead: BEAD_SPACING });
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
        sim.drops.push(Drop { x: 0.5, y: 0.1, r: MAX_R, momentum: 0.05, spread: 0.0, id: 1000, parent: None, next_bead: 9.0 });
        sim.drops.push(Drop { x: 0.5, y: 0.11, r: MIN_R, momentum: 0.0, spread: 0.0, id: 1001, parent: None, next_bead: BEAD_SPACING });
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
}
