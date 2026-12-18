# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 13
- **Họ và tên:** (Điền họ tên của bạn)
- **Lớp:** CNTT4
- **Link repository GitHub:** https://github.com/Lerent1/CNTT4_AIDD_Hackathon01
- **Hệ điều hành:** Windows
- **Phiên bản Java, Node.js:** Java 17.0.18, Node.js 18+

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này). Ghi rõ tệp và mục chứa quyết định của bạn về trường hợp gia hạn khi khu đã hết chỗ (mục 4.3):

```text
- Quy ước dự án cho agent: docs/CONVENTIONS.md
- Đặc tả nghiệp vụ (gồm trường hợp biên & phạm vi không làm): docs/SPEC.md
- Kế hoạch chia bước có cách kiểm: docs/PLAN.md
- Quyết định quy tắc tự quyết (gia hạn khi khu đã hết chỗ - mục 4.3): xem docs/SPEC.md, mục "4.2 Self-Decided Business Rule – Extending When Zone Is Full"
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Tìm tên khách, lọc loại khu, check-in)

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: tìm `bui`, tìm có dấu cách ở đầu, loại khu sai, check-in chưa tới ngày, check-in đơn không tồn tại).

```shell
# Tìm kiếm không phân biệt hoa thường & bỏ khoảng trắng 2 đầu
curl.exe "http://localhost:8080/api/bookings?q=bui"
curl.exe "http://localhost:8080/api/bookings?q=%20Ly%20"
# Lọc loại khu kết hợp status & loại khu sai -> 400
curl.exe "http://localhost:8080/api/bookings?zoneType=QUIET&status=ACTIVE"
curl.exe -i "http://localhost:8080/api/bookings?zoneType=VIP"
# Check-in thành công (#1), lỗi chưa tới ngày (#4 -> 409), quá kỳ (#21 -> 409), không tồn tại (#999 -> 404)
curl.exe -i -X POST "http://localhost:8080/api/bookings/1/check-in"
curl.exe -i -X POST "http://localhost:8080/api/bookings/4/check-in"
curl.exe -i -X POST "http://localhost:8080/api/bookings/21/check-in"
curl.exe -i -X POST "http://localhost:8080/api/bookings/999/check-in"
```

```text
(Dán kết quả chạy thật sau khi cấu hình DB_PASSWORD trong .env, nạp init.sql và bật Backend)
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Gia hạn và lịch sử)

Ghi các ca: thêm 1–5 ngày, thêm từ 6 ngày, vượt hạn mức 20 ngày của khách, khách có đơn đã huỷ, gia hạn lần 4, số ngày thêm sai, đơn quá hạn, xem lịch sử.

```shell
# Phí 1-5 ngày & từ ngày 6 trở đi (#10: Open Hall B 100.000/ngày + 8 ngày = 710.000)
curl.exe -i -X POST "http://localhost:8080/api/bookings/10/extend" -H "Content-Type: application/json" -d "{\"extraDays\":8}"
# Xem lịch sử gia hạn từ MySQL
curl.exe "http://localhost:8080/api/bookings/10/extensions"
# Hạn mức 20 ngày (#1 +5 ngày -> 200; thêm tiếp -> 409) & đơn đã huỷ không tính (#11 +8 ngày -> 200)
curl.exe -i -X POST "http://localhost:8080/api/bookings/1/extend" -H "Content-Type: application/json" -d "{\"extraDays\":5}"
curl.exe -i -X POST "http://localhost:8080/api/bookings/11/extend" -H "Content-Type: application/json" -d "{\"extraDays\":8}"
# Gia hạn lần 4 (#9 -> 409), quá hạn (#5 -> 409), số ngày sai (0 / 1.5 / "abc" -> 400), không tồn tại (#999 -> 404)
curl.exe -i -X POST "http://localhost:8080/api/bookings/9/extend" -H "Content-Type: application/json" -d "{\"extraDays\":1}"
curl.exe -i -X POST "http://localhost:8080/api/bookings/5/extend" -H "Content-Type: application/json" -d "{\"extraDays\":1}"
curl.exe -i -X POST "http://localhost:8080/api/bookings/1/extend" -H "Content-Type: application/json" -d "{\"extraDays\":1.5}"
```

```text
(Dán kết quả chạy thật sau khi cấu hình DB_PASSWORD trong .env, nạp init.sql và bật Backend)
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Trả chỗ và báo cáo)

Ghi các ca: quá hạn 1–3 ngày, quá hạn từ 4 ngày (chạm trần 3 ngày), mất thẻ, thiếu `cardReturned`, trả chỗ đơn chưa check-in, gia hạn khi khu đã hết chỗ (theo quyết định của bạn), báo cáo một tháng, báo cáo sai tham số.

```shell
# Trả chỗ quá hạn 1-3 ngày trả thẻ (#5: quá hạn 1 ngày = 100.000, cọc 200.000 -> hoàn 100.000)
curl.exe -i -X POST "http://localhost:8080/api/bookings/5/checkout" -H "Content-Type: application/json" -d "{\"cardReturned\":true}"
# Trả chỗ quá hạn >= 4 ngày chạm trần 3 ngày + mất thẻ (#6: 3*180.000 + 200.000 = 740.000, cọc 500.000 -> thu thêm 240.000)
curl.exe -i -X POST "http://localhost:8080/api/bookings/6/checkout" -H "Content-Type: application/json" -d "{\"cardReturned\":false}"
# Thiếu hoặc sai cardReturned -> 400; trả chỗ đơn RESERVED (#2 -> 409)
curl.exe -i -X POST "http://localhost:8080/api/bookings/8/checkout" -H "Content-Type: application/json" -d "{\"cardReturned\":\"abc\"}"
curl.exe -i -X POST "http://localhost:8080/api/bookings/2/checkout" -H "Content-Type: application/json" -d "{\"cardReturned\":true}"
# Quy tắc tự quyết: gia hạn khi khu đã hết chỗ (#3 thêm 2 ngày đụng #4 ngày 12-18 -> 409)
curl.exe -i -X POST "http://localhost:8080/api/bookings/3/extend" -H "Content-Type: application/json" -d "{\"extraDays\":2}"
# Báo cáo tháng 2026-11 (OPEN 2 đơn 1.340.000, QUIET 1 đơn 750.000, PRIVATE 1 đơn 2.100.000, tổng 4 đơn 4.190.000) & tháng sai -> 400
curl.exe "http://localhost:8080/api/reports/monthly?month=2026-11"
curl.exe -i "http://localhost:8080/api/reports/monthly?month=2026-13"
```

```text
(Dán kết quả chạy thật sau khi cấu hình DB_PASSWORD trong .env, nạp init.sql và bật Backend)
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | `BookingService.calculateExtensionFee` (dòng 216): `zone.setDailyRate((int) Math.round(zone.getDailyRate() * 0.7));` | Làm thay đổi trực tiếp đơn giá ngày (`daily_rate`) của `Zone` trong giao dịch `@Transactional` và lưu xuống MySQL mỗi khi gia hạn `> 5` ngày. VD: gia hạn đơn `#10` (Open Hall B, giá `100.000`) thêm `8` ngày sẽ làm `daily_rate` của Open Hall B bị giảm vĩnh viễn xuống `70.000`, sai toàn bộ tiền thuê và phí quá hạn của các đơn sau. | Không gọi `zone.setDailyRate(...)`; tính phần phí giảm 30% bằng biến cục bộ: `(int) Math.round(zone.getDailyRate() * 0.7) * (extraDays - FULL_PRICE_EXTRA_DAYS)`. |
| 2 | `BookingService.heldDaysOfOtherBookings` (dòng 298): `bookingRepository.findByCustomerNameAndStatusNot(booking.getCustomerName(), BookingStatus.COMPLETED)` | Chỉ loại trừ đơn `COMPLETED`, không loại trừ đơn `CANCELLED`, khiến đơn đã huỷ vẫn bị cộng vào hạn mức 20 ngày của khách. VD: khách `Ly Hoang Yen` có `#11` (4 ngày, `RESERVED`) và `#12` (12 ngày, `CANCELLED`). Khi gia hạn `#11` thêm `8` ngày, tổng đúng là `4 + 8 = 12 <= 20` (hợp lệ), nhưng mã lỗi cộng cả `#12` thành `4 + 12 + 8 = 24 > 20` và chặn `409`. | Chỉ truy vấn các đơn đang giữ chỗ (`RESERVED` và `ACTIVE`): dùng `findByCustomerNameAndStatusIn(booking.getCustomerName(), ACTIVE_STATUSES)`. |
| 3 | `BookingService.heldDaysOfOtherBookings` (dòng 297–300) và dòng 321: `heldDaysOfOtherBookings(booking) + lengthOf(booking.getStartDate(), newEndDate)` | Không lọc bỏ chính `booking.getId()` trong `heldDaysOfOtherBookings`, dẫn đến số ngày của đơn đang gia hạn bị cộng 2 lần (cả kỳ cũ lẫn kỳ mới). VD: `Nguyen Minh Anh` có `#1` (5 ngày) và `#7` (10 ngày). Gia hạn `#1` thêm `5` ngày (kỳ mới 10 ngày), tổng đúng là `10 + 10 = 20` (được phép), nhưng mã lỗi tính `5 (#1 cũ) + 10 (#7) + 10 (#1 mới) = 25 > 20` và chặn `409`. | Loại trừ chính đơn đang gia hạn trong hàm tổng hợp (`!other.getId().equals(booking.getId())`), hoặc cộng trực tiếp từ danh sách `ACTIVE_STATUSES` bằng cách thay `endDate` của riêng `booking.getId()` bằng `newEndDate`. |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
# Kết quả npm run build (trong deskhub-booking/frontend/):
> deskhub-frontend@1.0.0 build
> vite build
✓ 32 modules transformed.
dist/index.html                   0.42 kB │ gzip:  0.28 kB
dist/assets/index-D5ARogeF.css    0.97 kB │ gzip:  0.47 kB
dist/assets/index-CAgXn1MW.js   151.82 kB │ gzip: 48.75 kB
✓ built in 413ms

# Dán kết quả chạy sau khi bạn tự commit các thay đổi:
# git -C starter-kit log --oneline
# git -C starter-kit diff --stat 4468698 HEAD
# git -C starter-kit status
# Nhận xét phạm vi sửa: Chỉ sửa/thêm trong docs/, backend/src/, frontend/src/ và submission.md; không sửa .env, init.sql hay sample-agent.diff.
```
