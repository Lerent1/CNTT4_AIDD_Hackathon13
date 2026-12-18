import { useEffect, useState } from "react";
import {
  checkInBooking,
  checkoutBooking,
  createBooking,
  extendBooking,
  fetchBookings,
  fetchExtensionHistory,
  fetchHealth,
  fetchMonthlyReport,
  fetchZones,
} from "./api/bookingsApi";

const INITIAL_FORM = {
  zoneId: "1",
  customerName: "",
  startDate: "2026-12-20",
  endDate: "2026-12-21",
};

const STATUS_LABELS = {
  RESERVED: "Đã đặt",
  ACTIVE: "Đang ngồi",
  COMPLETED: "Đã trả chỗ",
  CANCELLED: "Đã huỷ",
};

const ZONE_TYPE_LABELS = {
  OPEN: "Khu mở",
  QUIET: "Khu yên tĩnh",
  PRIVATE: "Phòng riêng",
};

const money = (value) => `${Number(value || 0).toLocaleString("vi-VN")} VND`;

export default function App() {
  const [today, setToday] = useState("...");
  const [zones, setZones] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [filters, setFilters] = useState({ status: "", zoneType: "", q: "" });
  const [banner, setBanner] = useState(null);
  const [extendingId, setExtendingId] = useState(null);
  const [extraDays, setExtraDays] = useState("1");
  const [historyState, setHistoryState] = useState({ bookingId: null, items: [] });
  const [checkoutId, setCheckoutId] = useState(null);
  const [cardReturned, setCardReturned] = useState(true);
  const [reportMonth, setReportMonth] = useState("2026-11");
  const [reportData, setReportData] = useState(null);

  async function refreshList(nextFilters = filters) {
    try {
      const [healthData, bookingsData] = await Promise.all([fetchHealth(), fetchBookings(nextFilters)]);
      setToday(healthData.today);
      setBookings(bookingsData.bookings);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  useEffect(() => {
    refreshList();
    fetchZones()
      .then((data) => setZones(data.zones))
      .catch((err) => setBanner({ type: "err", text: err.message }));
  }, []);

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createBooking({ ...form, zoneId: Number(form.zoneId) });
      setBanner({ type: "ok", text: `Đã tạo đơn #${data.booking.id}` });
      setForm(INITIAL_FORM);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function changeFilter(field, value) {
    const next = { ...filters, [field]: value };
    setFilters(next);
    refreshList(next);
  }

  async function handleCheckIn(id) {
    try {
      await checkInBooking(id);
      setBanner({ type: "ok", text: `Đã check-in đơn #${id}` });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleExtendSubmit(event) {
    event.preventDefault();
    if (!extendingId) return;
    try {
      const data = await extendBooking(extendingId, Number(extraDays));
      setBanner({
        type: "ok",
        text: `Đã gia hạn đơn #${extendingId} (+${extraDays} ngày, phí: ${money(data.fee)})`,
      });
      setHistoryState({ bookingId: extendingId, items: data.history || [] });
      setExtendingId(null);
      setExtraDays("1");
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleViewHistory(id) {
    try {
      const data = await fetchExtensionHistory(id);
      setHistoryState({ bookingId: id, items: data.history || [] });
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleCheckoutSubmit(event) {
    event.preventDefault();
    if (!checkoutId) return;
    try {
      const data = await checkoutBooking(checkoutId, cardReturned);
      const b = data.booking;
      setBanner({
        type: "ok",
        text: `Đã trả chỗ đơn #${checkoutId} · Quá hạn: ${money(b.overstayFee)} · Phí thẻ: ${money(b.cardFee)} · Hoàn cọc: ${money(b.refundAmount)} · Thu thêm: ${money(b.extraCharge)}`,
      });
      setCheckoutId(null);
      setCardReturned(true);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleFetchReport(event) {
    if (event) event.preventDefault();
    try {
      const data = await fetchMonthlyReport(reportMonth);
      setReportData(data);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
      setReportData(null);
    }
  }

  return (
    <div>
      <h1>DeskHub</h1>
      <div className="meta">Quản lý thuê chỗ ngồi co-working · Ngày hệ thống: {today}</div>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Tạo đơn thuê chỗ</h3>
        <form className="form-grid" onSubmit={handleCreate}>
          <select value={form.zoneId} onChange={(e) => setForm({ ...form, zoneId: e.target.value })}>
            {zones.map((zone) => (
              <option key={zone.id} value={zone.id}>
                {zone.name} ({money(zone.dailyRate)}/ngày, {zone.seatCount} chỗ)
              </option>
            ))}
          </select>
          <input
            placeholder="Tên khách"
            value={form.customerName}
            onChange={(e) => setForm({ ...form, customerName: e.target.value })}
          />
          <span />
          <label>
            Từ ngày <input type="date" value={form.startDate} onChange={(e) => setForm({ ...form, startDate: e.target.value })} />
          </label>
          <label>
            Đến ngày <input type="date" value={form.endDate} onChange={(e) => setForm({ ...form, endDate: e.target.value })} />
          </label>
          <button type="submit">Tạo đơn</button>
        </form>
      </div>

      <div className="card">
        <div className="filter-row">
          <select value={filters.status} onChange={(e) => changeFilter("status", e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            {Object.entries(STATUS_LABELS).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
          <select value={filters.zoneType} onChange={(e) => changeFilter("zoneType", e.target.value)}>
            <option value="">Tất cả loại khu</option>
            {Object.entries(ZONE_TYPE_LABELS).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
          <input placeholder="Tìm tên khách" value={filters.q} onChange={(e) => changeFilter("q", e.target.value)} />
        </div>
        <table>
          <thead>
            <tr>
              <th>ID</th><th>Khu</th><th>Khách</th><th>Thời gian</th><th>Tiền thuê</th><th>Cọc</th><th>Trạng thái</th><th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {bookings.map((booking) => (
              <tr key={booking.id}>
                <td>{booking.id}</td>
                <td>{booking.zone?.name}</td>
                <td>{booking.customerName}</td>
                <td>{booking.startDate} → {booking.endDate}</td>
                <td>{money(booking.bookingFee + booking.extensionFee)}</td>
                <td>{money(booking.deposit)}</td>
                <td>
                  {STATUS_LABELS[booking.status] || booking.status}
                  {booking.status === "COMPLETED" && (
                    <div style={{ fontSize: "12px", color: "#555" }}>
                      Trả: {booking.checkoutDate} ·{" "}
                      {booking.extraCharge > 0
                        ? `Thu thêm ${money(booking.extraCharge)}`
                        : `Hoàn cọc ${money(booking.refundAmount)}`}
                    </div>
                  )}
                </td>
                <td>
                  <div style={{ display: "flex", gap: "6px", flexWrap: "wrap" }}>
                    {booking.status === "RESERVED" && (
                      <button type="button" onClick={() => handleCheckIn(booking.id)}>
                        Check-in
                      </button>
                    )}
                    {(booking.status === "RESERVED" || booking.status === "ACTIVE") && (
                      <button
                        type="button"
                        onClick={() => {
                          setExtendingId(booking.id);
                          setExtraDays("1");
                        }}
                      >
                        Gia hạn ({booking.extensionCount}/3)
                      </button>
                    )}
                    {booking.status === "ACTIVE" && (
                      <button
                        type="button"
                        onClick={() => {
                          setCheckoutId(booking.id);
                          setCardReturned(true);
                        }}
                      >
                        Trả chỗ
                      </button>
                    )}
                    <button type="button" onClick={() => handleViewHistory(booking.id)}>
                      Lịch sử
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {extendingId && (
        <div className="card">
          <h3>Gia hạn đơn #{extendingId}</h3>
          <form className="filter-row" onSubmit={handleExtendSubmit}>
            <label>
              Số ngày thêm (1–10){" "}
              <input
                type="number"
                min="1"
                max="10"
                step="1"
                value={extraDays}
                onChange={(e) => setExtraDays(e.target.value)}
              />
            </label>
            <button type="submit">Xác nhận gia hạn</button>
            <button type="button" onClick={() => setExtendingId(null)}>
              Huỷ
            </button>
          </form>
        </div>
      )}

      {checkoutId && (
        <div className="card">
          <h3>Trả chỗ đơn #{checkoutId}</h3>
          <form className="filter-row" onSubmit={handleCheckoutSubmit}>
            <label>
              <input
                type="checkbox"
                checked={cardReturned}
                onChange={(e) => setCardReturned(e.target.checked)}
              />{" "}
              Khách đã trả thẻ ra vào (bỏ chọn nếu mất thẻ, phạt 200.000 VND)
            </label>
            <button type="submit">Xác nhận trả chỗ</button>
            <button type="button" onClick={() => setCheckoutId(null)}>
              Huỷ
            </button>
          </form>
        </div>
      )}

      {historyState.bookingId && (
        <div className="card">
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <h3>Lịch sử gia hạn đơn #{historyState.bookingId}</h3>
            <button type="button" onClick={() => setHistoryState({ bookingId: null, items: [] })}>
              Đóng
            </button>
          </div>
          {historyState.items.length === 0 ? (
            <p>Đơn này chưa có lịch sử gia hạn.</p>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>Lần</th>
                  <th>Ngày kết thúc cũ</th>
                  <th>Ngày kết thúc mới</th>
                  <th>Số ngày thêm</th>
                  <th>Phí gia hạn</th>
                  <th>Ngày gia hạn</th>
                </tr>
              </thead>
              <tbody>
                {historyState.items.map((item, idx) => (
                  <tr key={item.id}>
                    <td>{idx + 1}</td>
                    <td>{item.previousEndDate}</td>
                    <td>{item.newEndDate}</td>
                    <td>{item.extraDays}</td>
                    <td>{money(item.fee)}</td>
                    <td>{item.extendedAt}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}

      <div className="card">
        <h3>Báo cáo tháng theo loại khu</h3>
        <form className="filter-row" onSubmit={handleFetchReport}>
          <label>
            Tháng (YYYY-MM){" "}
            <input
              type="month"
              value={reportMonth}
              onChange={(e) => setReportMonth(e.target.value)}
            />
          </label>
          <button type="submit">Xem báo cáo</button>
        </form>
        {reportData && (
          <table>
            <thead>
              <tr>
                <th>Loại khu</th>
                <th>Số đơn</th>
                <th>Doanh thu</th>
              </tr>
            </thead>
            <tbody>
              {reportData.groups.map((group) => (
                <tr key={group.zoneType}>
                  <td>{ZONE_TYPE_LABELS[group.zoneType] || group.zoneType}</td>
                  <td>{group.bookingCount}</td>
                  <td>{money(group.revenue)}</td>
                </tr>
              ))}
              <tr style={{ fontWeight: "bold" }}>
                <td>Tổng ({reportData.month})</td>
                <td>{reportData.totalBookings}</td>
                <td>{money(reportData.totalRevenue)}</td>
              </tr>
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}
