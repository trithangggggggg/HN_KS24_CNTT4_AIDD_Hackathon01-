import { useEffect, useRef, useState } from "react";
import { createOrder, fetchEvents, fetchHealth, fetchOrders, fetchDetail, fetchReport, updateOrder } from "./api/ordersApi";

const INITIAL_FORM = {
  eventId: "",
  customerName: "",
  ticketType: "STANDARD",
  quantity: "1",
};

const STATUS_LABELS = {
  PENDING: "Chờ thanh toán",
  PAID: "Đã thanh toán",
  CANCELLED: "Đã huỷ",
};

const money = (value) => `${Number(value || 0).toLocaleString("vi-VN")} VND`;

export default function App() {
  const [today, setToday] = useState("...");
  const [events, setEvents] = useState([]);
  const [orders, setOrders] = useState([]);
  const [paging, setPaging] = useState({ page: 1, totalPages: 0, totalItems: 0 });
  const [form, setForm] = useState(INITIAL_FORM);
  const [filters, setFilters] = useState({ status: "", ticketType: "", page: 1, size: 10 });
  const [detail, setDetail] = useState(null);
  const [report, setReport] = useState(null);
  const [busy, setBusy] = useState(false);
  const [banner, setBanner] = useState(null);

  const feedback = useRef(null);
  const requestId = useRef(0);

  useEffect(() => {
    if (detail || banner) feedback.current?.scrollIntoView({ block: "nearest" });
  }, [detail, banner]);

  async function refreshList(nextFilters = filters) {
    const current = ++requestId.current;
    try {
      const [healthData, ordersData] = await Promise.all([fetchHealth(), fetchOrders(nextFilters)]);
      if (current !== requestId.current) return;
      setToday(healthData.today);
      setOrders(ordersData.orders);
      setPaging({ page: ordersData.page, totalPages: ordersData.totalPages, totalItems: ordersData.totalItems });
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  useEffect(() => {
    refreshList();
    fetchEvents()
      .then((data) => setEvents(data.events))
      .catch((err) => setBanner({ type: "err", text: err.message }));
  }, []);

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createOrder({ ...form, eventId: Number(form.eventId || events[0]?.id), quantity: Number(form.quantity) });
      setBanner({ type: "ok", text: `Đã tạo đơn #${data.order.id}` });
      setForm(INITIAL_FORM);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleReport(event) {
    event.preventDefault();
    const { from, to } = event.target.elements;
    try {
      setReport(await fetchReport(from.value, to.value));
      setBanner(null);
    } catch (err) {
      setReport(null);
      setBanner({ type: "err", text: err.message });
    }
  }

  async function showDetail(id) {
    try {
      setDetail(await fetchDetail(id));
      setBanner(null);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleAction(id, action, payload) {
    try {
      setBusy(true);
      const data = await updateOrder(id, action, payload);
      setReport(null);
      if (action === "add-tickets") {
        setDetail(data);
        setBanner({ type: "ok", text: `Đã thêm vé cho đơn #${id}. Phí ${money(data.fee)}` });
      } else {
        setDetail(null);
        const order = data.order;
        const message = action === "pay"
          ? `Đơn #${id} đã thanh toán ${money(order.finalAmount)}, giảm ${money(order.discount)}`
          : `Đã huỷ đơn #${id}` + (order.refundAmount ? `, hoàn ${money(order.refundAmount)}` : "");
        setBanner({ type: "ok", text: message });
      }
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    } finally {
      setBusy(false);
    }
  }

  function changeFilter(field, value) {
    const next = { ...filters, [field]: value, page: field === "page" ? value : 1 };
    setDetail(null);
    setFilters(next);
    refreshList(next);
  }

  return (
    <div>
      <h1>EventTix</h1>
      <div className="meta">Quản lý đơn vé sự kiện · Ngày hệ thống: {today}</div>

      <div className="card">
        <h3>Tạo đơn vé</h3>
        <form className="form-grid" onSubmit={handleCreate}>
          <select value={form.eventId || events[0]?.id || ""} onChange={(e) => setForm({ ...form, eventId: e.target.value })}>
            {events.map((item) => (
              <option key={item.id} value={item.id}>
                {item.name} ({item.eventDate})
              </option>
            ))}
          </select>
          <input
            placeholder="Tên khách"
            value={form.customerName}
            onChange={(e) => setForm({ ...form, customerName: e.target.value })}
          />
          <span />
          <select value={form.ticketType} onChange={(e) => setForm({ ...form, ticketType: e.target.value })}>
            <option value="STANDARD">STANDARD</option>
            <option value="VIP">VIP</option>
          </select>
          <label>
            Số vé <input type="number" min="1" max="6" value={form.quantity} onChange={(e) => setForm({ ...form, quantity: e.target.value })} />
          </label>
          <button type="submit" disabled={!events.length}>Tạo đơn</button>
        </form>
      </div>

      <div className="card">
        <h3>Báo cáo bán vé</h3>
        <form className="filter-row" onSubmit={handleReport} onChange={() => setReport(null)}>
          <label>Từ ngày <input type="date" name="from" required /></label>
          <label>Đến ngày <input type="date" name="to" required /></label>
          <button>Xem báo cáo</button>
        </form>
        {report && (
          <div className="report">
            <span>Đã thanh toán <b>{report.paidOrders} đơn</b></span>
            <span>Dùng mã <b>{report.discountedOrders} đơn</b></span>
            <span>Tỷ lệ <b>{report.discountRate}%</b></span>
            <span>Doanh thu <b>{money(report.revenue)}</b></span>
          </div>
        )}
      </div>

      <div className="card">
        <h3>Danh sách đơn</h3>
        <div className="filter-row">
          <select value={filters.status} onChange={(e) => changeFilter("status", e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            {Object.entries(STATUS_LABELS).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
          <select aria-label="Loại vé" value={filters.ticketType} onChange={(e) => changeFilter("ticketType", e.target.value)}>
            <option value="">Tất cả loại vé</option>
            <option>STANDARD</option>
            <option>VIP</option>
          </select>
          <label>
            Số đơn mỗi trang{" "}
            <select value={filters.size} onChange={(e) => changeFilter("size", Number(e.target.value))}>
              <option value={5}>5</option>
              <option value={10}>10</option>
              <option value={20}>20</option>
            </select>
          </label>
        </div>
        <div ref={feedback} />
        {banner && <div role="status" className={`banner ${banner.type}`}>{banner.text}</div>}
        {detail && (
          <section className="detail" key={detail.order.id}>
            <button className="secondary close" onClick={() => setDetail(null)}>Đóng</button>
            <h3>Đơn #{detail.order.id} · {detail.order.customerName}</h3>
            <form className="filter-row" onSubmit={(e) => {
              e.preventDefault();
              handleAction(detail.order.id, "add-tickets", { addedTickets: Number(e.target.elements.count.value) });
            }}>
              <label>Số vé thêm <input name="count" type="number" min="1" max="6" defaultValue="1" required /></label>
              <button disabled={busy || detail.order.status !== "PENDING"}>Xác nhận thêm vé</button>
            </form>
            {detail.order.status === "PENDING" && (
              <form className="filter-row" onSubmit={(e) => {
                e.preventDefault();
                handleAction(detail.order.id, "pay", { discountCode: e.target.elements.code.value });
              }}>
                <label>Mã giảm giá <input name="code" placeholder="Không bắt buộc" /></label>
                <button disabled={busy}>Xác nhận thanh toán</button>
              </form>
            )}
            {detail.order.status === "PAID" && <p>Thực thu {money(detail.order.finalAmount)} · Giảm {money(detail.order.discount)}</p>}
            {detail.order.refundAmount > 0 && <p>Đã hoàn {money(detail.order.refundAmount)}</p>}
            <strong>Lịch sử thêm vé</strong>
            {detail.history.length === 0 && <p>Chưa có bản ghi.</p>}
            {detail.history.map(item => (
              <p key={item.id}>{item.createdAt} · {item.oldQuantity} → {item.newQuantity} vé (+{item.addedTickets}) · {money(item.fee)}</p>
            ))}
          </section>
        )}
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>ID</th><th>Sự kiện</th><th>Ngày</th><th>Khách</th><th>Loại vé</th><th>Số vé</th><th>Tạm tính</th><th>Trạng thái</th><th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {orders.map((order) => (
                <tr key={order.id}>
                  <td>{order.id}</td>
                  <td>{order.event?.name}{order.event?.rescheduled && " (đổi giờ)"}</td>
                  <td>{order.event?.eventDate}</td>
                  <td>{order.customerName}</td>
                  <td>{order.ticketType}</td>
                  <td>{order.quantity}</td>
                  <td>{money(order.ticketAmount + order.addedFee)}</td>
                  <td>{STATUS_LABELS[order.status] || order.status}</td>
                  <td>
                    <button disabled={busy} onClick={() => showDetail(order.id)}>{order.status === "PENDING" ? "Thêm vé / Thanh toán / Lịch sử" : "Lịch sử"}</button>
                    <button disabled={busy || order.status === "CANCELLED" || (order.status === "PAID" && !order.event.rescheduled)} className="secondary" onClick={() => handleAction(order.id, "cancel")}>Huỷ</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <div className="filter-row pager">
          <button className="secondary" disabled={paging.page <= 1} onClick={() => changeFilter("page", paging.page - 1)}>
            Trang trước
          </button>
          <span>
            Trang {paging.totalPages ? paging.page : 0}/{paging.totalPages} · {paging.totalItems} đơn
          </span>
          <button className="secondary" disabled={paging.page >= paging.totalPages} onClick={() => changeFilter("page", paging.page + 1)}>
            Trang sau
          </button>
        </div>
      </div>
    </div>
  );
}
