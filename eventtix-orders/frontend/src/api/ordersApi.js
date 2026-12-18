async function parseResponse(res) {
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(data.error || `Request failed (${res.status})`);
  }
  return data;
}

export async function fetchHealth() {
  return parseResponse(await fetch("/api/health"));
}

export async function fetchEvents() {
  return parseResponse(await fetch("/api/events"));
}

export async function fetchOrders({ status = "", ticketType = "", page = 1, size = 10 } = {}) {
  const params = new URLSearchParams();
  if (ticketType) params.set("ticketType", ticketType);
  if (status) params.set("status", status);
  params.set("page", String(page));
  params.set("size", String(size));
  return parseResponse(await fetch(`/api/orders?${params.toString()}`));
}

export async function createOrder(payload) {
  return parseResponse(
    await fetch("/api/orders", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    })
  );
}

export async function updateOrder(id, action, payload) {
  return parseResponse(await fetch(`/api/orders/${id}/${action}`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  }));
}

export async function fetchDetail(id) {
  return parseResponse(await fetch(`/api/orders/${id}`));
}

export async function fetchReport(from, to) {
  const params = new URLSearchParams({ from, to });
  return parseResponse(await fetch(`/api/orders/report?${params}`));
}
