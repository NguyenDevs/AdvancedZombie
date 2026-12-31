# AdvancedZombie

Plugin Paper tập trung vào zombie. Gradle Kotlin DSL, package `org.nguyendevs.advancedZombie`, main class `AdvancedZombie`.

- Paper API: `26.4.1.build.+`
- Java: 25
- Wrapper: Gradle 9.4.0 (`./gradlew build`)

## Trạng thái kiểm chứng

Build gần nhất:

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
BUILD SUCCESSFUL
```

Unit test: **42/42 pass**:

- Path/GUI value/message/ability logic: `PathPlannerTest` (8), `ProfilesConfigTest` (2), `MigrationLogicTest` (3), `ConfigMergerTest` (2).
- Combat: `UndeadRageMathTest` (2), `ForceOfUndeadMathTest` (1), `CriticalStrikeMathTest` (1), `DamageReductionMathTest` (2), `ArmorPiercingMathTest` (3), `SilverfishMathTest` (2).
- Message/color: `ColorParserTest` (8) — legacy `&`/`§`, HEX `&#`, `<#...>`, `&x&`, `§x§`, gradient, trộn lẫn, placeholder không bị parse thành tag.
- GUI values: `ValueParserTest` (5), `OptionSchemaTest` (3).

**Chưa chạy trong game.** Xem mục cuối.

## Command và permission

Root `/advancedzombie`, alias `/az`, tab-complete theo permission. Console dùng được mọi lệnh trừ `/az gui`.

| Lệnh | Tác dụng | Permission |
| --- | --- | --- |
| `/az help` | Danh sách lệnh người gửi được dùng | `advancedzombie.command.help` |
| `/az gui` | Mở GUI quản lý (chỉ player) | `advancedzombie.command.gui` + `advancedzombie.gui.view` |
| `/az reload` | Nạp lại config, profiles, features, `message.yml` | `advancedzombie.command.reload` |
| `/az feature <tên> <on\|off>` | Bật/tắt khả năng, ghi file giữ comment, reload | `advancedzombie.command.feature` |

Permission khai báo trong `paper-plugin.yml`, mặc định `op`:
- `advancedzombie.admin` gồm toàn bộ quyền con.
- `advancedzombie.command.help`, `.command.gui`, `.command.reload`, `.command.feature`.
- `advancedzombie.gui.view` (xem GUI) và `advancedzombie.gui.edit` (sửa giá trị). Hai quyền tách riêng; `gui.edit` được kiểm tra ở **mỗi lần click**.

Đã gỡ hoàn toàn `/az spawn` và permission liên quan.

## `message.yml` và màu

Mọi chữ hiển thị trong chat, GUI, tiêu đề, tên item, lore, lỗi, help lấy từ `src/main/resources/message.yml`, có `prefix` chung và placeholder dạng `{feature}`, `{value}`, `{page}`, ...

Bộ xử lý dùng chung `ColorParser` + `MessageService`, hỗ trợ và trộn lẫn:
- Mã cơ bản `&` và `§`: `&a`, `&l`, `§c`, `&r`...
- HEX: `&#RRGGBB`, `<#RRGGBB>`, `&x&R&R&G&G&B&B`, `§x§R§R§G§G§B§B`.
- Gradient: `<gradient:#FF0000:#FFAA00:#FFFF00>chữ</gradient>`.

Cách xử lý:
1. Chuyển legacy `&`/`§` và HEX legacy sang tag MiniMessage.
2. Placeholder được thay bằng `Placeholder.unparsed` sau khi parse template → chữ người dùng nhập không bị parse thành tag.
3. `{prefix}` được chèn dưới dạng component đã parse màu.

Thiếu key trong `message.yml`: lấy giá trị mặc định từ `message.yml` trong jar và ghi cảnh báo (một lần/key); thiếu cả hai thì trả tên key và cảnh báo. `/az reload` nạp lại `message.yml`.

## Âm thanh

Khai báo tập trung trong `sound/SoundEffect.java` (không có `sounds.yml`), gồm sound, volume, pitch và `play(CommandSender)` / `play(Player)`; console bị bỏ qua. Ngữ cảnh:
`GUI_OPEN`, `GUI_CLOSE`, `GUI_NAVIGATE`, `GUI_PAGE`, `GUI_TOGGLE_ON`, `GUI_TOGGLE_OFF`, `GUI_EDIT_OPEN`, `GUI_EDIT_SUCCESS`, `GUI_EDIT_ERROR`, `GUI_EDIT_CANCEL`, `GUI_SAVE`, `COMMAND_SUCCESS`, `COMMAND_RELOAD`, `COMMAND_SYNTAX_ERROR`, `COMMAND_ERROR`, `PERMISSION_DENIED`.

## Config

```text
plugins/AdvancedZombie/
├── config.yml
├── profiles.yml
├── message.yml
└── features/
    ├── break-block.yml
    ├── undead-rage.yml
    ├── force-of-the-undead.yml
    ├── mob-critical-strikes.yml
    ├── tanky-monsters.yml
    ├── armor-piercing.yml
    └── silverfish-summon.yml
```

- `config.yml`: `disabled-worlds`, `update-check`, `debug`, `performance.*`, `gui.input-timeout-seconds`. Có comment tiếng Anh.
- `features/*.yml`: `enabled` + toàn bộ tham số của khả năng; comment tiếng Anh.
- `profiles.yml`: profile → `abilities`, `spawn-chance`, `tool` (tùy chọn, trang bị khi gán profile); bắt buộc có `default`; tổng `spawn-chance` <= 100.
- Tự động thêm key/comment mới khi update plugin (không ghi đè value/comment người dùng, chỉ ghi khi có thay đổi, validate trước khi ghi, giữ cấu hình cũ nếu lỗi). `/az reload` nạp lại tất cả.
- Migration config cũ: backup `config.yml.bak-<timestamp>`, chuyển `break.*` sang `features/break-block.yml`, đổi `enabled-worlds` sang `disabled-worlds` theo các world hiện có (không copy nhầm danh sách bật thành tắt).

## GUI

Mọi menu dùng chung `GuiHolder` (`InventoryHolder`) để nhận diện, không dựa vào tiêu đề. Kích thước 54 slot, content 0–44, có phân trang và nút quay lại.

Hiển thị:
- Tên item, lore và tiêu đề GUI được ép `italic = false` (trừ khi message cố tình dùng `&o`), nên không còn bị nghiêng mặc định của Minecraft.
- Item được dàn đều theo lưới cân đối trong vùng 9×5 (hàm `GuiLayout`), mỗi hàng tự căn giữa; item của feature detail sinh từ schema của feature đó.
- Lore dài (ví dụ danh sách block của Break Block) được tự động xuống dòng (`LoreWrap`), dòng tiếp theo dùng mẫu `gui.item.continuation`.
- Bottom bar có filler pane cố định; console in ASCII logo khi enable (`LogoPrinter`).

Bố cục:
- **Main**: danh sách khả năng + trạng thái; bottom bar: Previous 45, General Config 47, Page 49, Profiles 51, Next 53.
- **Feature detail**: item bật/tắt `enabled` + toàn bộ tham số; bottom bar: Previous 45, Back 47, Page 49, Close 51, Next 53.
- **General config**: toàn bộ cấu hình chung + hiệu năng + timeout nhập chat.
- **Profiles**: danh sách profile; click vào **Profile detail** sửa `abilities`, `spawn-chance`, `tool`; Back về đúng trang danh sách cũ.

Thao tác:
- Boolean: click đổi trực tiếp.
- Số, chuỗi, danh sách (`a, b, c`), map (`KEY:VALUE, KEY2:VALUE2`): click → đóng inventory tạm → nhập chat. Gõ `cancel` để hủy.
- `AsyncChatEvent` luôn bị cancel, lấy text rồi chuyển về main thread. Sai kiểu/min/max/validator: báo lỗi, phát âm sai, cho nhập lại. Có timeout 1 ticker chung (`gui.input-timeout-seconds`). Nhập xong/hủy/timeout mở lại đúng menu và trang cũ.
- Chuyển menu, sang trang, đóng tạm để nhập chat không tính là đóng GUI.

Draft, khóa file, lưu:
- Sửa chỉ vào `DraftFile` (`YamlConfiguration` giữ comment).
- Khóa theo file (`ConfigLockManager`): chỉ một người sửa mỗi file; người khác vẫn xem nhưng click sửa bị chặn kèm message/âm thanh. `/az feature` cũng tôn trọng khóa.
- Đóng GUI thật: nếu có thay đổi → validate toàn bộ draft → ghi atomic từng file (temp cùng thư mục rồi move; lỗi không làm hỏng file gốc) → reload toàn bộ. Không có thay đổi thì không ghi, không reload.
- Validate/ghi lỗi: báo lỗi, giữ draft + khóa và mở lại GUI để sửa.
- Player thoát: bỏ draft, nhả khóa. Plugin tắt: `closeAll()` đóng inventory an toàn, clear session/khóa.
- Chặn click, shift-click, phím số, offhand, kéo thả, drop item khi GUI mở bằng `InventoryClickEvent`, `InventoryDragEvent`, `PlayerSwapHandItemsEvent`, `PlayerDropItemEvent` + cancel toàn bộ click trong GUI.
- Quyền `gui.view` kiểm tra khi mở và mỗi click; `gui.edit` kiểm tra mỗi lần sửa.

Schema-driven: mỗi `Ability` khai báo `featureSchema()` gồm `OptionSchema` (path, kiểu, min, max, icon, label/description key, validator). Thêm khả năng mới chỉ cần thêm schema + config file + đăng ký ability, không viết GUI riêng. `BuiltinSchemas` lo cho global config và profile.

## Khả năng và khác biệt code gốc

| Khả năng | AdvancedZombie | Khác SuddenDeath gốc |
| --- | --- | --- |
| Undead Rage | Chỉ khi bị entity tấn công; attribute modifier có key theo % cấu hình, hết hạn bằng ticker chung | Gốc kích hoạt mọi damage, dùng potion cố định |
| Force of the Undead | Attribute modifier `ADD_SCALAR` có key, không nhân base value | Gốc nhân `setBaseValue` |
| Mob Critical Strikes | Xác suất, cộng % damage | Bỏ particle/sound cố định |
| Tanky Monster | Giảm % damage nhận vào (0–100), bỏ qua VOID/KILL | Giới hạn theo profile zombie, loại trừ rõ void/`/kill` |
| Armor Piercing | Xác suất, đòn thành % máu hiện tại, zero ARMOR+MAGIC, không tự giết, tôn trọng gamemode/khiên/khung bất tử/event bị hủy; không hủy event rồi `setHealth(0)` | Gốc hủy event và `setHealth(0)` |
| Silverfish Summon | Số lượng đúng inclusive min–max, PDC trên silverfish, debuff khi silverfish đó đánh | Gốc không debuff, `nextInt(max)` lệch khoảng |

Thứ tự đòn đánh cố định: attribute (Force, Rage) → event hooks theo thứ tự registry (`undead-rage`, `force-of-the-undead`, `mob-critical-strikes`, `tanky-monsters`, `armor-piercing`, `silverfish-summon`, `break-block`) → Armor Piercing thay base → Critical nhân → chặn trần `leave-health`. Có test `ArmorPiercingMathTest`.

## Checklist test trong game

Chưa chạy các mục này:

- [ ] `/az help`, `/az reload`, `/az feature <name> on|off`; console dùng được, `/az gui` báo chỉ player.
- [ ] Tab-complete ẩn subcommand theo permission; thiếu quyền có message + âm thanh riêng.
- [ ] `/az help` chỉ liệt kê lệnh người gửi được dùng.
- [ ] Permission mặc định op; `advancedzombie.admin` gồm tất cả quyền con.
- [ ] `/az reload` nạp lại cả `message.yml`; một file lỗi báo tên file + key, giữ config cũ.
- [ ] `message.yml`: thử `&a`, `§c`, `&l`, `&#RRGGBB`, `<#RRGGBB>`, `&x&...`, `<gradient:...>`, trộn lẫn; xóa 1 key → dùng default + cảnh báo; placeholder chứa `<red>&c` hiện nguyên văn.
- [ ] Âm thanh đúng ngữ cảnh: mở/đóng/chuyển menu/phân trang/bật/tắt/mở nhập/đúng/sai/hủy/lưu/reload/lệnh/permission; console không phát.
- [ ] `/az gui`: main hiện đủ khả năng + trạng thái; vào chi tiết; back đúng trang.
- [ ] Bật/tắt boolean bằng click; sửa số/chuỗi/list/map qua chat; gõ `cancel`; nhập sai báo lỗi nhập lại; timeout tự hủy; mở lại đúng menu/trang cũ.
- [ ] Tin nhắn nhập chat không lọt ra chat chung.
- [ ] General config sửa được `disabled-worlds`, `debug`, performance, timeout.
- [ ] Profiles list + detail sửa abilities/spawn-chance/tool; validate tổng spawn-chance <= 100 khi lưu.
- [ ] Chuyển menu/trang/nhập chat không lưu; đóng ESC mới lưu + reload; không có thay đổi thì không ghi/reload.
- [ ] Validate/ghi lỗi giữ draft + mở lại GUI; file gốc không hỏng.
- [ ] Hai admin cùng sửa một file: người thứ hai bị chặn khi edit; xem vẫn được.
- [ ] Player quit bỏ draft/nhả khóa; plugin tắt đóng GUI an toàn.
- [ ] Chặn click, shift-click, phím số, offhand, kéo thả, drop item trong GUI.
- [ ] Thiếu `advancedzombie.gui.view` khi mở/click; thiếu `advancedzombie.gui.edit` khi click sửa đều bị chặn kèm message + âm thanh.
- [ ] Các test cũ: đập block/cửa mở/lava/container, migration config cũ, merge key khi update, 6 khả năng chiến đấu.

## Chưa kiểm chứng trong game

- Chưa khởi động server/chạy thử plugin; toàn bộ hành vi runtime của command, permission, GUI, âm thanh, chat input async và lưu file chưa được xác nhận trong game.
- Chưa xác nhận `permissions` trong `paper-plugin.yml` được Paper 26.4.1 nạp đúng trên server thật.
- Chưa test thao tác Inventory thực tế (shift/number/offhand/drag/drop), thời điểm InventoryCloseEvent khi chuyển menu, và việc cancel `AsyncChatEvent` trên server thật.
- Chưa test hai admin thật thao tác đồng thời và tình huống lỗi I/O khi ghi file.
- Chưa test migration config cũ trên thư mục plugin thật; chỉ test logic tính `disabled-worlds` và merge YAML bằng unit test.
- Chưa test WorldGuard thật; hook vẫn dùng reflection và fallback `EntityChangeBlockEvent`.
- Chưa benchmark hiệu năng ticker chung (Undead Rage/GUI timeout) với nhiều zombie/người chơi.
