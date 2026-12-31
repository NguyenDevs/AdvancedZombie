# AdvancedZombie

Plugin Paper tập trung vào zombie, dùng Gradle Kotlin DSL, package `org.nguyendevs.advancedZombie`, main class `AdvancedZombie`.

- Paper API: `26.4.1.build.+` (giữ nguyên)
- Java: 25 (giữ nguyên)
- Wrapper: Gradle 9.4.0 (`./gradlew build`)
- Ghi chú: `run-paper` được hạ từ `3.2.0` xuống `3.0.2` vì `3.2.0` yêu cầu Gradle 9.7+.

## Trạng thái kiểm chứng

Đã chạy thật gần nhất:

```text
> Task :clean
> Task :processTestResources NO-SOURCE
> Task :processResources
> Task :compileJava
> Task :classes
> Task :jar
> Task :assemble
> Task :compileTestJava
> Task :testClasses
> Task :test
> Task :check
> Task :build
BUILD SUCCESSFUL in 17s
```

Unit test: **24/24 pass**, gồm:

- `PathPlannerTest` (8): đường thông, cửa mở, tường kín, nhảy lên, đào xuống, giới hạn node, lava.
- `ProfilesConfigTest` (2): chọn profile theo spawn-chance tích lũy.
- `MigrationLogicTest` (3): `enabled-worlds` cũ → `disabled-worlds` mới, không copy nhầm danh sách bật thành danh sách tắt.
- `UndeadRageMathTest` (2), `ForceOfUndeadMathTest` (1), `CriticalStrikeMathTest` (1), `DamageReductionMathTest` (2), `ArmorPiercingMathTest` (3), `SilverfishMathTest` (2): logic thuần và thứ tự cộng dồn đòn đánh.

**Chưa chạy trong game.** Xem mục [Chưa kiểm chứng trong game](#chưa-kiểm-chứng-trong-game).

## Lệnh và permission

| Lệnh | Permission | Mô tả |
| --- | --- | --- |
| `/az spawn [profile]` | `advancedzombie.command.spawn` | Spawn zombie gán profile (mặc định `default`). Nếu profile có `tool` thì zombie được cầm tool đó. |
| `/az reload` | `advancedzombie.command.reload` | Nạp lại `config.yml`, `profiles.yml` và toàn bộ `features/*.yml`. Một file lỗi → báo tên file + key, giữ nguyên toàn bộ cấu hình đang chạy. |

Alias: `/advancedzombie`.

## Cấu trúc config

```text
plugins/AdvancedZombie/
├── config.yml                    # cấu hình chung
├── profiles.yml                  # zombie nào có khả năng nào, tỉ lệ spawn
└── features/
    ├── break-block.yml
    ├── undead-rage.yml
    ├── force-of-the-undead.yml
    ├── mob-critical-strikes.yml
    ├── tanky-monsters.yml
    ├── armor-piercing.yml
    └── silverfish-summon.yml
```

### `config.yml`

- `disabled-worlds`: danh sách world **bị tắt**. World không có trong danh sách đều hoạt động, kể cả world tạo sau này. Đây là cổng chung cho mọi khả năng.
- `update-check`, `debug`: cờ cấu hình chung (hiện được parse và giữ trong `GlobalConfig`; chưa có updater mạng).
- `performance`: `max-nodes`, `plans-per-tick`, `replan-ticks`, `replan-jitter-ticks`, `post-action-replan-ticks`, `walk-timeout-ticks`, `target-search-interval-ticks`.

### `profiles.yml`

- Mỗi profile có `abilities` (danh sách id khả năng), `spawn-chance` (%) và `tool` (tùy chọn, item cầm tay khi gán profile).
- Phải có profile tên `default`; dùng cho `/az spawn` không truyền profile và cho zombie mang PDC cũ `advancedzombie:enabled`.
- Zombie được nhận diện bằng PDC `advancedzombie:profile` (string). Tổng `spawn-chance` phải <= 100.
- Khi zombie spawn tự nhiên trong world không bị disable, hệ thống roll theo tổng `spawn-chance`; nếu trúng profile thì gán PDC và (nếu có) trang bị `tool`.
- Ví dụ thêm profile:

```yaml
profiles:
  default:
    abilities: [break-block]
    spawn-chance: 80.0
    tool: IRON_PICKAXE
  raging:
    abilities: [break-block, undead-rage, mob-critical-strikes]
    spawn-chance: 20.0
```

### `features/*.yml`

- `break-block.yml`: `enabled`, `max-target-distance`, `drop-blocks`, công thức thời gian đập (`hardness-multiplier`, `speed-factor`, `min-ticks`, `break-cost-divisor`), `allowed-tools`, `tool-speeds`, `pickaxe-blocks`, `shovel-blocks`, `axe-blocks`.
- `undead-rage.yml`: `enabled`, `duration-seconds`, `damage-bonus-percent`, `speed-bonus-percent`.
- `force-of-the-undead.yml`: `enabled`, `damage-bonus-percent`.
- `mob-critical-strikes.yml`: `enabled`, `chance-percent`, `damage-percent`.
- `tanky-monsters.yml`: `enabled`, `damage-reduction-percent` (0–100).
- `armor-piercing.yml`: `enabled`, `chance-percent`, `health-percent`, `leave-health`.
- `silverfish-summon.yml`: `enabled`, `chance-percent`, `min-count`, `max-count`, `debuff.min-duration-seconds`, `debuff.max-duration-seconds`, `debuff.effects` (tên effect → amplifier).

Mọi giá trị sai (thiếu key, sai kiểu, ngoài miền, material/effect không tồn tại) đều báo `tên-file: key: lý do`.

### Tự động thêm key/comment khi cập nhật plugin

Mỗi lần enable và mỗi lần `/az reload`, plugin đọc file người dùng, đối chiếu với file mặc định trong jar:

- Key mới trong bản mới sẽ được thêm vào file hiện tại với giá trị mặc định.
- Value người dùng đã chỉnh **không bị ghi đè**.
- Comment mới từ bản mới được thêm cho key nếu key đó chưa có comment; comment người dùng tự thêm được giữ nguyên.
- Chỉ ghi file khi có key/comment mới; nếu một file lỗi, toàn bộ thay đổi trong lần reload đó không được ghi và cấu hình đang chạy được giữ nguyên.
- Tất cả file config mặc định đều có comment tiếng Anh ngắn gọn.

### Migration từ config cũ

Khi enable, nếu `config.yml` cũ có `break` hoặc `enabled-worlds`:

1. Sao lưu file cũ thành `config.yml.bak-<timestamp>`.
2. Giữ nguyên các giá trị `break.*` đã chỉnh sang `features/break-block.yml` (trừ các giới hạn hiệu năng chuyển vào `config.yml` → `performance`).
3. `enabled` cũ của toàn plugin được chuyển thành `enabled` của `features/break-block.yml`.
4. `enabled-worlds` cũ **không** bị chép thẳng thành `disabled-worlds`. Với các world đang tồn tại lúc migrate, `disabled-worlds` = các world hiện có trừ các world từng được bật. `["*"]` → `disabled-worlds: []`; `[]` → các world hiện có bị disable.
5. Tạo `profiles.yml` mặc định (`default`: `break-block`, `spawn-chance: 100`, `tool: IRON_PICKAXE`) và các file feature còn thiếu.

## Khả năng và khác biệt so với code gốc SuddenDeath

| Khả năng | Hành vi trong AdvancedZombie | Khác code gốc |
| --- | --- | --- |
| Undead Rage | Chỉ kích hoạt khi zombie bị tấn công (`EntityDamageByEntityEvent`), cộng % damage và % speed bằng attribute modifier có key trong thời gian cấu hình; hết hạn được dọn bởi một ticker chung, không tạo task riêng cho zombie. | Code gốc kích hoạt với mọi `EntityDamageEvent` và dùng potion Strength/Speed cố định. |
| Force of the Undead | Gắn attribute modifier `ADD_SCALAR` có key vào `ATTACK_DAMAGE` khi zombie nhận profile; không nhân `setBaseValue`. | Code gốc nhân trực tiếp `baseValue * multiplier` lúc spawn. |
| Mob Critical Strikes | Theo xác suất, cộng thêm % damage qua pipeline đòn đánh. | Bỏ phần particle/sound mặc định; chỉ giữ logic sát thương. |
| Tanky Monster | Giảm % damage nhận vào (0–100); bỏ qua `VOID` và `KILL`. | Giữ logic giảm % nhưng giới hạn theo zombie có profile và loại trừ rõ void/`/kill`. |
| Armor Piercing | Theo xác suất, đòn đánh trở thành % máu hiện tại, bỏ qua giáp và phù phép (zero `ARMOR` + `MAGIC` modifier), không tự giết (còn tối thiểu `leave-health`), tôn trọng gamemode, khiên, khung bất tử, event bị hủy của plugin khác; không hủy event rồi `setHealth(0)`. | Code gốc hủy event, trừ damage thô rồi `setHealth(0)` khi hết máu. |
| Silverfish Summon | Zombie chết theo xác suất sinh đúng số lượng trong khoảng `min-count..max-count` (bao gồm hai đầu); silverfish được gắn PDC. Khi silverfish đó đánh, mục tiêu nhận các effect cấu hình với thời gian ngẫu nhiên trong `min..max`. | Code gốc không có debuff và dùng `nextInt(max)` nên có thể lệch khoảng. |

### Thứ tự cố định khi nhiều khả năng cùng tác động một đòn đánh

Thứ tự đăng ký trong `AbilityRegistry` (cố định trong `AdvancedZombie`) là:

`walk → break-block → undead-rage → force-of-the-undead → mob-critical-strikes → tanky-monsters → armor-piercing → silverfish-summon`

Với một đòn đánh của zombie ra ngoài:

1. Attribute modifier của Force of the Undead và Undead Rage đã nằm trong damage gốc trước khi event được xử lý (Minecraft tính attribute trước).
2. `mob-critical-strikes` và `armor-piercing` đăng ký cờ vào `AttackContext` theo thứ tự cố định trên.
3. `CombatMath.resolveAttackDamage` giải theo thứ tự: nếu Armor Piercing kích hoạt thì thay base bằng `% máu hiện tại`; sau đó Critical nhân thêm `%`; cuối cùng nếu Armor Piercing kích hoạt thì chặn trần để không giết (`currentHealth - leave-health`).
4. `AttackContext` mới ghi kết quả vào event; với Armor Piercing thì zero `ARMOR` và `MAGIC`.

Logic thứ tự này có unit test trong `ArmorPiercingMathTest.combinedHitOrderIsArmorPiercingThenCriticalThenNonLethalCap`.

## Kiến trúc

```text
src/main/java/org/nguyendevs/advancedZombie/
├── AdvancedZombie.java              # wiring, reload, ticker chung
├── action/                          # Action + BreakBlockAction
├── path/                            # A* Java thuần, KHÔNG import Bukkit
│   └── rule/                        # Walk/Jump/Fall/BreakThrough/DigDown
├── ability/                         # module khả năng + hook
│   ├── Ability.java                 # id, isBase, hook lồng: Spawn/Damaged/Attack/Death/Tick/Movement/Cleanup/Shutdown/MinionAttack
│   ├── AbilityRegistry.java         # gọi hook theo thứ tự cố định, lọc theo profile
│   ├── WalkAbility.java / BreakBlockAbility.java
│   ├── UndeadRageAbility.java
│   ├── ForceOfUndeadAbility.java
│   ├── MobCriticalStrikesAbility.java
│   ├── TankyMonstersAbility.java
│   ├── ArmorPiercingAbility.java
│   └── SilverfishSummonAbility.java
├── brain/
│   ├── ZombieBrainGoal.java         # một Paper Goal cho mỗi zombie
│   ├── ZombieGoalManager.java       # PDC profile, attach/detach, world gate, reload
│   ├── ZombieListener.java          # add/remove/death/unload
│   ├── AbilityListener.java         # spawn-chance, routing damage/death/minion
│   ├── PlanningGate.java / BukkitWorldView.java
├── combat/
│   ├── AttackContext.java           # gom cờ đòn đánh, ghi kết quả vào event
│   ├── CombatMath.java              # logic thuần: crit, armor piercing, giảm damage, thứ tự
│   ├── UndeadRageMath.java / SilverfishMath.java
├── config/
│   ├── ConfigManager.java           # defaults, migration, backup, reload nhiều file
│   ├── ConfigLoader.java / ConfigBundle.java / GlobalConfig.java
│   ├── BreakBlockConfig.java + các *Config.java của từng khả năng
│   ├── FeatureIds.java / MigrationLogic.java / ToolProfile.java / ToolCategory.java
├── protection/                      # ProtectionHook, EntityChangeBlockEvent, WorldGuard optional
├── zombie/                          # ZombieProfile, ProfilesConfig
└── command/AzCommand.java           # /az spawn [profile], /az reload
```

Ràng buộc đã áp dụng:

- Bukkit API chỉ gọi trên main thread.
- Một ticker chung duy nhất cho `tickSkill`; không có scheduler task định kỳ riêng cho từng zombie.
- Không quét block toàn world; A* chỉ đọc `WorldView` snapshot giới hạn theo node.
- Mọi thay đổi block đi qua `ProtectionHook`.
- Không phá block hardness < 0, `TileState`, không đi/đào vào lava.
- Thêm khả năng mới không sửa khả năng khác: thêm class `Ability` + file feature config + đăng ký một dòng trong `AdvancedZombie`.

## Thêm khả năng mới

1. Tạo config class + file `features/<id>.yml`, thêm id vào `FeatureIds`, parse trong `ConfigLoader`, thêm field vào `ConfigBundle` và load trong `ConfigManager`.
2. Tạo class `XxxAbility implements Ability` và chỉ implement các hook cần dùng:
   - `Ability.Spawn` — khi zombie nhận profile/được attach.
   - `Ability.Damaged` — khi zombie nhận damage.
   - `Ability.Attack` — khi zombie gây damage (dùng `AttackContext` để tham gia pipeline).
   - `Ability.Death` — khi zombie chết.
   - `Ability.Tick` — ticker chung mỗi server tick (giữ state trong map riêng, chỉ tick entry đang active).
   - `Ability.Movement` — trả về `MovementRule` cho A*.
   - `Ability.Cleanup` / `Ability.Shutdown` — dọn modifier/state khi remove/reload/disable.
3. Đăng ký instance trong danh sách `AbilityRegistry` ở `AdvancedZombie.onEnable()`.
4. Thêm id khả năng vào `abilities` của profile trong `profiles.yml`.
5. Thêm unit test cho phần logic thuần (không phụ thuộc Bukkit).

Ví dụ đặt block/bắc cầu sau này: thêm `PlaceBlockAction` + `MovementRule` mới + `PlaceBlockAbility implements Ability.Movement` và khai báo id trong profile; không cần sửa các khả năng khác hay lõi A*.

## Checklist test trong game

Chưa chạy các mục này:

- [ ] Server start với config cũ: có file `config.yml.bak-*`, dữ liệu `break.*` cũ còn nguyên trong `features/break-block.yml`, `enabled-worlds` không bị biến thành `disabled-worlds`.
- [ ] World mới tạo sau này hoạt động; world trong `disabled-worlds` không bị ảnh hưởng bởi bất kỳ khả năng nào.
- [ ] `/az spawn` tạo zombie profile `default`, có PDC `advancedzombie:profile`, cầm `IRON_PICKAXE`.
- [ ] `/az spawn <profile>` hoạt động, tab-complete profile.
- [ ] Spawn tự nhiên theo `spawn-chance` gán đúng profile.
- [ ] `/az reload` khi một file sai: báo tên file + key, cấu hình cũ vẫn chạy; khi đúng: mọi thay đổi có hiệu lực.
- [ ] Các test cũ của đập block: đường thông đi vòng, tường kín đập, nhảy lên, đào xuống, bedrock/rương, lava, hủy khi chết/unload/đẩy xa/mất mục tiêu/đổi block/tắt plugin.
- [ ] Undead Rage: bị đánh bởi entity mới kích hoạt; bị ngã/lửa không kích hoạt; hết thời gian thì mất modifier damage/speed.
- [ ] Force of the Undead: damage tăng theo %, không bị nhân dồn khi reload/attach lại; kiểm tra attribute modifier có key.
- [ ] Critical: kích hoạt theo xác suất, cộng đúng %, không kích hoạt khi chance 0, luôn kích hoạt khi 100.
- [ ] Tanky: giảm đúng % với đòn thường; void và `/kill` vẫn chết bình thường.
- [ ] Armor Piercing: bỏ qua giáp + Protection, không giết (còn `leave-health`), không kích hoạt khi creative/spectator, khiên đỡ, khung bất tử, event bị plugin khác hủy.
- [ ] Kết hợp Critical + Armor Piercing: kết quả đúng thứ tự đã test, không giết.
- [ ] Silverfish: số lượng luôn trong min..max; silverfish có PDC; khi đánh gây debuff đúng effect, thời gian trong min..max; silverfish thường không gây debuff.
- [ ] Tắt plugin khi đang rage/đập block: modifier và crack được dọn.

## Chưa kiểm chứng trong game

- Chưa khởi động server hoặc chạy thử plugin; toàn bộ hành vi runtime chưa được xác nhận trong game.
- Chưa test migration thật trên thư mục plugin có `config.yml` cũ (chỉ test logic tính `disabled-worlds` bằng unit test và compile phần đọc/ghi YAML).
- Chưa test WorldGuard thật; hook vẫn dùng reflection và fallback `EntityChangeBlockEvent`.
- Chưa test tương tác thực tế giữa Armor Piercing và các plugin khác, khiên, absorption, resistance, khung bất tử trên server thật.
- Chưa benchmark hiệu năng ticker chung/Undead Rage với nhiều zombie.
- Chưa xác nhận `paper-plugin.yml` với dependency WorldGuard trên server thật.
