# AdvancedZombie

Plugin Paper cho zombie cầm cúp/xẻng/rìu đuổi người chơi và đập block khi đó là đường đi tốt nhất. Nếu có đường thông (ví dụ cửa mở bên cạnh tường) thì A* sẽ chọn đường đi vòng thay vì đập.

- Paper API: `26.4.1.build.+` (giữ nguyên như dự án ban đầu)
- Java: 25 (giữ nguyên)
- Wrapper: Gradle 9.4.0 (`./gradlew build`)
- Ghi chú build: `run-paper` được hạ từ `3.2.0` xuống `3.0.2` vì `3.2.0` yêu cầu Gradle 9.7+ trong khi wrapper của dự án là 9.4.0. Paper API và Java không đổi.

## Trạng thái kiểm chứng

Đã chạy thật:

```text
> Task :clean
> Task :processTestResources NO-SOURCE
> Task :compileJava FROM-CACHE
> Task :processResources
> Task :classes
> Task :compileTestJava FROM-CACHE
> Task :testClasses UP-TO-DATE
> Task :jar
> Task :assemble
> Task :test
> Task :check
> Task :build
BUILD SUCCESSFUL in 13s
```

Unit test: `PathPlannerTest` — 8/8 pass (đường thông, tường có cửa mở, tường kín đập được, tường kín không có khả năng đập, nhảy lên 1 block, đào xuống 1 block, giới hạn node, không đi vào lava).

**Chưa chạy trong game.** Xem mục [Chưa kiểm chứng](#chưa-kiểm-chứng-trong-game) ở cuối.

## Cài đặt và lệnh

Build jar:

```bash
./gradlew build
```

Jar nằm ở `build/libs/AdvancedZombie-1.0.0.jar`. Chép vào `plugins/` của server Paper 26.4.1.

Lệnh (Paper Brigadier):

| Lệnh | Permission | Mô tả |
| --- | --- | --- |
| `/az spawn [tool]` | `advancedzombie.command.spawn` | Spawn zombie có PDC đánh dấu, cầm `tool` (mặc định `IRON_PICKAXE`). `tool` phải nằm trong `break.allowed-tools`. |
| `/az reload` | `advancedzombie.command.reload` | Đọc lại `config.yml`. Nếu config sai, báo lỗi rõ và giữ config cũ đang chạy. |

Alias: `/advancedzombie`.

## Cấu hình `config.yml`

Các giá trị được parse một lần thành `PluginConfig` bất biến, danh sách block dùng `EnumSet<Material>`. Giá trị sai (thiếu key, sai kiểu, material không tồn tại, tool không có speed, số <= 0...) ném `ConfigException` kèm đường dẫn key, ví dụ `break.pickaxe-blocks: unknown block material 'FOO'`.

- `enabled`: bật/tắt toàn plugin.
- `enabled-worlds`: danh sách world áp dụng cho mọi zombie. `["*"]` = tất cả world; `[]` = chỉ zombie được đánh dấu PDC.
- Zombie được đánh dấu bằng PDC key `advancedzombie:enabled` (byte) luôn được áp dụng, kể cả world không có trong danh sách. `/az spawn` tự đánh dấu.
- `break.max-target-distance`: bán kính tìm/giữ mục tiêu (player survival/adventure).
- `break.max-nodes`: số node tối đa mỗi lần A*.
- `break.plans-per-tick`: số lần lập kế hoạch tối đa mỗi server tick (dùng chung cho mọi zombie, dùng `Bukkit.getCurrentTick()`).
- `break.replan-ticks`: thời gian chờ giữa các lần lập kế hoạch.
- `break.walk-timeout-ticks`: thời gian tối đa để đi tới vị trí đứng trước khi hủy.
- `break.drop-blocks`: có rơi item khi phá block không.
- `break.hardness-multiplier`, `break.speed-factor`, `break.min-ticks`: công thức thời gian đập (tick):
  `max(min-ticks, hardness * hardness-multiplier * 20 / tool-speed * speed-factor)`.
- `break.break-cost-divisor`: chi phí A* cho block bị đập là `breakTicks / break-cost-divisor` (chia nhỏ hơn = zombie ngại đập hơn, ưu tiên đi vòng hơn).
- `break.allowed-tools`: danh sách tool được dùng.
- `break.tool-speeds`: speed theo tier (`WOODEN`, `STONE`, ...) hoặc override theo tên material đầy đủ (`IRON_PICKAXE`).
- `break.pickaxe-blocks`, `break.shovel-blocks`, `break.axe-blocks`: danh sách block từng loại tool được phép phá.

Các ràng buộc cứng trong code (không cấu hình được):

- Không phá block có hardness < 0 (bedrock, barrier...).
- Không phá block có `TileState` (rương, lò, sign...).
- Không đi vào hoặc đào vào lava.
- Luôn kiểm tra `ProtectionHook` trước khi block thực sự bị phá.

## Kiến trúc

```text
src/main/java/org/nguyendevs/advancedZombie/
├── AdvancedZombie.java              # main, wiring, reload, disable
├── action/
│   ├── Action.java                  # start/tick/cancel -> RUNNING | DONE | FAILED
│   └── BreakBlockAction.java        # thời gian đập, crack, vung tay, sound, particle, drop
├── path/                            # Java thuần, KHÔNG import Bukkit
│   ├── WorldView.java               # đọc world qua block snapshot + chunk loaded
│   ├── BlockSnapshot.java
│   ├── Pos.java
│   ├── Path.java / PathStep.java / PathResult.java
│   ├── MovementRule.java            # sinh bước đi + cost + List<Action>
│   ├── BreakActionFactory.java
│   ├── PathPlanner.java             # A*, giới hạn maxNodes
│   └── rule/
│       ├── WalkRule.java / JumpRule.java / FallRule.java
│       ├── BreakThroughRule.java    # đập block ngang để đi qua
│       └── DigDownRule.java         # đào xuống
├── ability/
│   ├── Ability.java / AbilityContext.java
│   ├── AbilityRegistry.java
│   ├── WalkAbility.java             # khai báo Walk/Jump/Fall
│   └── BreakBlockAbility.java       # khai báo BreakThrough/DigDown + điều kiện có tool
├── brain/
│   ├── ZombieBrainGoal.java         # Paper Goal duy nhất cho mỗi zombie
│   ├── ZombieGoalManager.java       # attach/detach, PDC, reload, shutdown
│   ├── ZombieListener.java          # add/remove/death/unload events
│   ├── PlanningGate.java            # giới hạn số lần plan mỗi tick
│   └── BukkitWorldView.java         # adapter Bukkit -> WorldView, cache snapshot
├── config/
│   ├── PluginConfig.java / ConfigLoader.java / ConfigException.java
│   ├── ToolProfile.java / ToolCategory.java
├── protection/
│   ├── ProtectionHook.java
│   ├── EntityChangeBlockProtection.java   # bản mặc định, gọi EntityChangeBlockEvent
│   ├── WorldGuardProtectionHook.java      # optional, reflection, không hard-depend
│   └── CompositeProtectionHook.java
└── command/
    └── AzCommand.java
```

Luồng chạy chính:

1. `ZombieBrainGoal.shouldActivate()` kiểm tra điều kiện (PDC/world, tool, target, budget), lấy snapshot qua `BukkitWorldView`, gọi A* với các `MovementRule` từ các `Ability` đang dùng được.
2. Nếu path có bước cần thao tác, goal lưu bước chắn đầu tiên, đi tới vị trí đứng `step.from`, rồi chạy lần lượt các `Action` của bước đó.
3. Hết action, goal thả quyền cho AI vanilla và replan sau 2 tick. Nếu path thông hoàn toàn (không có action), goal không chiếm quyền để AI vanilla tự đuổi.
4. `BreakBlockAction` đo tiến độ bằng `Bukkit.getCurrentTick()`, nên goal có bị bỏ qua vài tick thì thời gian đập vẫn đúng.
5. Hủy action + xóa crack khi: zombie chết, remove/unload khỏi world, bị đẩy xa khỏi vị trí đứng, mất mục tiêu, block đổi loại, hoặc plugin tắt/reload.

Không có scheduler task định kỳ riêng cho từng zombie. A* chạy đồng bộ trên main thread; nếu sau này chuyển async thì chỉ được đọc từ `WorldView` snapshot.

Code tham khảo gốc đã được chuyển sang `docs/reference/ZombieBreakBlockFeature.java` và không được compile.

## Checklist test trong game

Chưa chạy các mục này; đây là checklist thủ công khi thử trên server:

- [ ] `/az spawn` tạo zombie cầm `IRON_PICKAXE`, có PDC `advancedzombie:enabled`.
- [ ] Zombie trong world thuộc `enabled-worlds` hoặc được `/az spawn` mới đập block; zombie thường ở world khác thì không.
- [ ] Tường kín 2 block, chỉ có 1 lối vào: zombie đập tường, có crack tăng dần, vung tay, tiếng đập, tiếng vỡ, particle, item rơi (bật `drop-blocks`).
- [ ] Tường có cửa mở/gap bên cạnh: zombie đi vòng qua cửa, không đập tường.
- [ ] Bậc cao 1 block: zombie nhảy lên.
- [ ] Sàn có block đào được và bên dưới còn nền: zombie đào xuống.
- [ ] Block bedrock/barrier hoặc rương/lò/sign: không bị đập.
- [ ] Lava chắn đường: zombie không bước vào, tìm đường khác hoặc đứng yên.
- [ ] Đổi tool trên tay zombie giữa chừng: hành động đập bị hủy, crack biến mất.
- [ ] Phá block bằng tay/plugin khác khi zombie đang đập: zombie hủy, crack biến mất.
- [ ] Đẩy zombie ra xa khỏi vị trí đang đập: hành động hủy, crack biến mất.
- [ ] Player chết/đổi creative/đi xa quá `max-target-distance`: zombie dừng, crack biến mất.
- [ ] Zombie chết hoặc chunk unload: không còn crack treo.
- [ ] `/az reload` khi config sai: báo lỗi rõ trong chat/console, plugin vẫn dùng config cũ.
- [ ] `/az reload` khi config đúng: đổi tool/block/tầm đuổi có hiệu lực.
- [ ] Tắt plugin khi zombie đang đập: crack được xóa.
- [ ] Nếu có WorldGuard: block trong region bị chặn build không bị đập; không có WorldGuard thì plugin vẫn chạy bình thường.

## Thêm khả năng mới (ví dụ đặt block)

Không cần sửa `path/` hay `brain/`. Các bước:

1. Tạo `Action` mới, ví dụ `action/PlaceBlockAction.java`, cài `start()/tick()/cancel()` theo cùng mẫu `BreakBlockAction` (dùng `Bukkit.getCurrentTick()` để đo thời gian, gọi `ProtectionHook`/event trước khi đặt block).
2. Tạo `MovementRule` mới trong `path/rule/`, ví dụ `PlaceBridgeRule`: kiểm tra ô cần đặt có thể đặt được, sinh bước `sink.accept(to, cost, List.of(action))`. Rule chỉ dùng `WorldView`, `Pos`, `Action`, không import Bukkit.
3. Tạo `Ability` mới, ví dụ `PlaceBlockAbility`:
   - `isAvailable(context)`: kiểm tra zombie có item cần thiết và config cho phép.
   - `createRules(context)`: tạo các `MovementRule` với policy lấy từ `context.config()`.
4. Đăng ký trong `AdvancedZombie.onEnable()`:

```java
AbilityRegistry abilities = new AbilityRegistry(List.of(
        new WalkAbility(),
        new BreakBlockAbility(),
        new PlaceBlockAbility()
));
```

A* sẽ tự cân chi phí giữa các rule. Nếu có đường đi thường rẻ hơn, zombie sẽ không đặt block; nếu đường đặt block rẻ nhất, `ZombieBrainGoal` sẽ tự động đi tới vị trí cần thiết và chạy `PlaceBlockAction` vì `PathStep` đã mang theo danh sách `Action`.

## Chưa kiểm chứng trong game

- Chưa từng khởi động server hoặc chạy thử plugin; mọi hành vi runtime (goal AI, pathfinder, crack packet, event, command, reload) chưa được xác nhận trong game.
- Chưa test với WorldGuard thật; hook dùng reflection và có thể không khớp signature của một số phiên bản WorldGuard (khi không khớp sẽ log cảnh báo và fallback sang `EntityChangeBlockEvent`).
- Chưa xác nhận `paper-plugin.yml` với `dependencies.server.WorldGuard` trên server thật (chỉ mới biên dịch).
- Các material mặc định trong `config.yml` đã được đối chiếu tên với `Material` trong jar Paper API 26.4.1, nhưng chưa parse thử bằng server runtime (test offline không khởi tạo được `Material`).
- Chưa đo hiệu năng thực tế với nhiều zombie cùng lúc; đã có giới hạn `max-nodes` và `plans-per-tick` nhưng chưa benchmark.
- Chưa kiểm tra tương tác với các plugin mob AI khác hoặc goal vanilla của Paper.
