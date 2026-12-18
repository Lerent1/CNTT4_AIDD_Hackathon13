# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 13
- **Họ và tên:** Nguyễn Tuấn Minh
- **Lớp:** CNTT4
- **Link repository GitHub:** https://github.com/Lerent1/CNTT4_AIDD_Hackathon13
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
curl.exe -s "http://localhost:8080/api/bookings?q=bui"
curl.exe -s "http://localhost:8080/api/bookings?q=%20Ly%20"
curl.exe -s "http://localhost:8080/api/bookings?zoneType=QUIET&status=ACTIVE"
curl.exe -i "http://localhost:8080/api/bookings?zoneType=VIP"
curl.exe -i -X POST "http://localhost:8080/api/bookings/1/check-in"
curl.exe -i -X POST "http://localhost:8080/api/bookings/4/check-in"
curl.exe -i -X POST "http://localhost:8080/api/bookings/21/check-in"
curl.exe -i -X POST "http://localhost:8080/api/bookings/999/check-in"
```

```text
[200] GET q=bui -> ids: 8,22
[200] GET q=' Ly ' -> ids: 11,12
[200] GET zoneType=QUIET&status=ACTIVE -> ids: 6,8
[400] GET http://localhost:8080/api/bookings?zoneType=VIP -> {"error":"Invalid zoneType filter"}
[200] POST http://localhost:8080/api/bookings/1/check-in -> {"booking":{"id":1,"zone":{"id":1,"name":"Open Hall A","zoneType":"OPEN","seatCount":4,"dailyRate":120000,"deposit":300000},"customerName":"Nguyen Minh Anh","startDate":"2026-12-15","endDate":"2026-12-19","bookingFee":600000,"deposit":300000,"status":"ACTIVE","extensionCount":0,"extensionFee":0,"overstayFee":0,"cardFee":0,"refundAmount":0,"extraCharge":0,"checkoutDate":null}}
[409] POST http://localhost:8080/api/bookings/4/check-in -> {"error":"Check-in is only allowed within the booking period"}
[409] POST http://localhost:8080/api/bookings/21/check-in -> {"error":"Check-in is only allowed within the booking period"}
[404] POST http://localhost:8080/api/bookings/999/check-in -> {"error":"Booking not found"}
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Gia hạn và lịch sử)

Ghi các ca: thêm 1–5 ngày, thêm từ 6 ngày, vượt hạn mức 20 ngày của khách, khách có đơn đã huỷ, gia hạn lần 4, số ngày thêm sai, đơn quá hạn, xem lịch sử.

```shell
curl.exe -i -X POST "http://localhost:8080/api/bookings/10/extend" -H "Content-Type: application/json" -d "{\"extraDays\":8}"
curl.exe "http://localhost:8080/api/bookings/10/extensions"
curl.exe -i -X POST "http://localhost:8080/api/bookings/1/extend" -H "Content-Type: application/json" -d "{\"extraDays\":5}"
curl.exe -i -X POST "http://localhost:8080/api/bookings/1/extend" -H "Content-Type: application/json" -d "{\"extraDays\":1}"
curl.exe -i -X POST "http://localhost:8080/api/bookings/11/extend" -H "Content-Type: application/json" -d "{\"extraDays\":8}"
curl.exe -i -X POST "http://localhost:8080/api/bookings/9/extend" -H "Content-Type: application/json" -d "{\"extraDays\":1}"
curl.exe -i -X POST "http://localhost:8080/api/bookings/5/extend" -H "Content-Type: application/json" -d "{\"extraDays\":1}"
curl.exe -i -X POST "http://localhost:8080/api/bookings/1/extend" -H "Content-Type: application/json" -d "{\"extraDays\":1.5}"
curl.exe -i -X POST "http://localhost:8080/api/bookings/999/extend" -H "Content-Type: application/json" -d "{\"extraDays\":1}"
```

```text
[200] POST http://localhost:8080/api/bookings/10/extend -> {"fee":710000,"history":[{"id":1,"bookingId":10,"previousEndDate":"2026-12-20","newEndDate":"2026-12-28","extraDays":8,"fee":710000,"extendedAt":"2026-12-15"}],"booking":{"id":10,"zone":{"id":2,"name":"Open Hall B","zoneType":"OPEN","seatCount":3,"dailyRate":100000,"deposit":200000},"customerName":"Ngo Bao Chau","startDate":"2026-12-14","endDate":"2026-12-28","bookingFee":700000,"deposit":200000,"status":"ACTIVE","extensionCount":1,"extensionFee":710000,"overstayFee":0,"cardFee":0,"refundAmount":0,"extraCharge":0,"checkoutDate":null}}
[200] GET http://localhost:8080/api/bookings/10/extensions -> {"history":[{"id":1,"bookingId":10,"previousEndDate":"2026-12-20","newEndDate":"2026-12-28","extraDays":8,"fee":710000,"extendedAt":"2026-12-15"}]}
[200] POST http://localhost:8080/api/bookings/1/extend -> {"fee":600000,"history":[{"id":2,"bookingId":1,"previousEndDate":"2026-12-19","newEndDate":"2026-12-24","extraDays":5,"fee":600000,"extendedAt":"2026-12-15"}],"booking":{"id":1,"zone":{"id":1,"name":"Open Hall A","zoneType":"OPEN","seatCount":4,"dailyRate":120000,"deposit":300000},"customerName":"Nguyen Minh Anh","startDate":"2026-12-15","endDate":"2026-12-24","bookingFee":600000,"deposit":300000,"status":"ACTIVE","extensionCount":1,"extensionFee":600000,"overstayFee":0,"cardFee":0,"refundAmount":0,"extraCharge":0,"checkoutDate":null}}
[409] POST http://localhost:8080/api/bookings/1/extend -> {"error":"Customer active/reserved booking days cannot exceed 20 days"}
[200] POST http://localhost:8080/api/bookings/11/extend -> {"fee":1278000,"history":[{"id":3,"bookingId":11,"previousEndDate":"2026-12-19","newEndDate":"2026-12-27","extraDays":8,"fee":1278000,"extendedAt":"2026-12-15"}],"booking":{"id":11,"zone":{"id":4,"name":"Quiet Room 2","zoneType":"QUIET","seatCount":2,"dailyRate":180000,"deposit":500000},"customerName":"Ly Hoang Yen","startDate":"2026-12-16","endDate":"2026-12-27","bookingFee":720000,"deposit":500000,"status":"RESERVED","extensionCount":1,"extensionFee":1278000,"overstayFee":0,"cardFee":0,"refundAmount":0,"extraCharge":0,"checkoutDate":null}}
[409] POST http://localhost:8080/api/bookings/9/extend -> {"error":"Booking has reached the maximum of 3 extensions"}
[409] POST http://localhost:8080/api/bookings/5/extend -> {"error":"Expired booking cannot be extended; please check out"}
[400] POST http://localhost:8080/api/bookings/1/extend -> {"error":"extraDays must be an integer between 1 and 10"}
[404] POST http://localhost:8080/api/bookings/999/extend -> {"error":"Booking not found"}
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Trả chỗ và báo cáo)

Ghi các ca: quá hạn 1–3 ngày, quá hạn từ 4 ngày (chạm trần 3 ngày), mất thẻ, thiếu `cardReturned`, trả chỗ đơn chưa check-in, gia hạn khi khu đã hết chỗ (theo quyết định của bạn), báo cáo một tháng, báo cáo sai tham số.

```shell
curl.exe -i -X POST "http://localhost:8080/api/bookings/5/checkout" -H "Content-Type: application/json" -d "{\"cardReturned\":true}"
curl.exe -i -X POST "http://localhost:8080/api/bookings/6/checkout" -H "Content-Type: application/json" -d "{\"cardReturned\":false}"
curl.exe -i -X POST "http://localhost:8080/api/bookings/8/checkout" -H "Content-Type: application/json" -d "{\"cardReturned\":\"abc\"}"
curl.exe -i -X POST "http://localhost:8080/api/bookings/2/checkout" -H "Content-Type: application/json" -d "{\"cardReturned\":true}"
curl.exe -i -X POST "http://localhost:8080/api/bookings/3/extend" -H "Content-Type: application/json" -d "{\"extraDays\":2}"
curl.exe "http://localhost:8080/api/reports/monthly?month=2026-11"
curl.exe -i "http://localhost:8080/api/reports/monthly?month=2026-13"
```

```text
[200] POST http://localhost:8080/api/bookings/5/checkout -> {"booking":{"id":5,"zone":{"id":2,"name":"Open Hall B","zoneType":"OPEN","seatCount":3,"dailyRate":100000,"deposit":200000},"customerName":"Vo Lan Chi","startDate":"2026-12-08","endDate":"2026-12-14","bookingFee":700000,"deposit":200000,"status":"COMPLETED","extensionCount":0,"extensionFee":0,"overstayFee":100000,"cardFee":0,"refundAmount":100000,"extraCharge":0,"checkoutDate":"2026-12-15"}}
[200] POST http://localhost:8080/api/bookings/6/checkout -> {"booking":{"id":6,"zone":{"id":4,"name":"Quiet Room 2","zoneType":"QUIET","seatCount":2,"dailyRate":180000,"deposit":500000},"customerName":"Hoang Duc Anh","startDate":"2026-12-01","endDate":"2026-12-10","bookingFee":1800000,"deposit":500000,"status":"COMPLETED","extensionCount":0,"extensionFee":0,"overstayFee":540000,"cardFee":200000,"refundAmount":0,"extraCharge":240000,"checkoutDate":"2026-12-15"}}
[400] POST http://localhost:8080/api/bookings/8/checkout -> {"error":"cardReturned must be a boolean (true or false)"}
[409] POST http://localhost:8080/api/bookings/2/checkout -> {"error":"Only ACTIVE bookings can be checked out"}
[409] POST http://localhost:8080/api/bookings/3/extend -> {"error":"The zone has no free seat on at least one extended day"}
[200] GET http://localhost:8080/api/reports/monthly?month=2026-11 -> {"month":"2026-11","totalBookings":4,"groups":[{"zoneType":"OPEN","revenue":1340000,"bookingCount":2},{"zoneType":"QUIET","revenue":750000,"bookingCount":1},{"zoneType":"PRIVATE","revenue":2100000,"bookingCount":1}],"totalRevenue":4190000}
[400] GET http://localhost:8080/api/reports/monthly?month=2026-13 -> {"error":"month is not a valid calendar month"}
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
$ git log --oneline
2b64fdb feat: implement booking extension, checkout, monthly report, and submission
69aad6b commit04
10058e2 feat: fix customer search, add zoneType filter and check-in
af1ebc9 docs: add project conventions, business spec, and implementation plan
4468698 first commit

$ git diff --stat 4468698 HEAD
 deskhub-booking/.env.example                       |   2 +-
 .../com/deskhub/controller/BookingController.java  |  28 ++-
 .../com/deskhub/controller/ReportController.java   |  23 ++
 .../com/deskhub/dto/CheckoutBookingRequest.java    |  13 +
 .../java/com/deskhub/dto/ExtendBookingRequest.java |  13 +
 .../java/com/deskhub/model/ExtensionHistory.java   |  51 ++++
 .../com/deskhub/repository/BookingRepository.java  |   2 +
 .../repository/ExtensionHistoryRepository.java     |   9 +
 .../java/com/deskhub/service/BookingService.java   | 215 +++++++++++++++-
 deskhub-booking/frontend/src/App.jsx               | 269 ++++++++++++++++++++-
 deskhub-booking/frontend/src/api/bookingsApi.js    |  41 +++-
 docs/CONVENTIONS.md                                |  29 +++
 docs/PLAN.md                                       |  40 +++
 docs/SPEC.md                                       |  91 +++++++
 submission.md                                      |  79 ++++--
 15 files changed, 876 insertions(+), 29 deletions(-)

$ npm run build (in deskhub-booking/frontend/)
> deskhub-frontend@1.0.0 build
> vite build
✓ 32 modules transformed.
dist/index.html                   0.42 kB │ gzip:  0.28 kB
dist/assets/index-D5ARogeF.css    0.97 kB │ gzip:  0.47 kB
dist/assets/index-CAgXn1MW.js   151.82 kB │ gzip: 48.75 kB
✓ built in 413ms

Nhận xét phạm vi sửa: Chỉ sửa và thêm các tệp trong docs/, backend/src/, frontend/src/ và submission.md đúng phạm vi đề bài; không sửa init.sql, sample-agent.diff và không đưa .env, build/, .gradle/, node_modules/ vào Git.
```
