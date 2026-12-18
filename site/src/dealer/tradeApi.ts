export const TRADE_API = "https://asia-south1-mylaptopmarket-app.cloudfunctions.net/api";

export const CATEGORIES = ["Laptops", "Desktop", "TFT/Screen", "Server", "Storage", "Accessories", "Graphics Card"];

export type Session = {
  id: number;
  shopName: string;
  username: string;
  city: string;
  mobile: string;
  gstin: string;
  gstVerified: boolean;
};

export type Lot = {
  id: number;
  name: string;
  category: string;
  description: string;
  price: number;
  stock: number;
  status: number;
  listed: string;
  image: string;
  youtube: string;
  sheet: boolean;
  vendorId: number;
  vendorName: string;
  city: string;
  phone: string;
  verified: boolean;
};

export type Conversation = {
  contact_id: number;
  contact_name: string;
  last_message: string;
  last_message_time: string;
  unread_count: number;
};

export type ChatLine = {
  id: number;
  sender_id: number;
  message: string;
  created_at: string;
};

export type RequirementGroup = {
  title: string;
  category: string;
  quantity: number;
  description: string;
  count: number;
};

const SESSION_KEY = "mlm_web_session";

export function readSession(): Session | null {
  try {
    const raw = localStorage.getItem(SESSION_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Session;
    return parsed?.id ? parsed : null;
  } catch {
    return null;
  }
}

export function writeSession(session: Session | null) {
  if (!session) localStorage.removeItem(SESSION_KEY);
  else localStorage.setItem(SESSION_KEY, JSON.stringify(session));
}

function text(value: unknown) {
  return value == null ? "" : String(value).trim();
}

export function youtubeId(value: string) {
  const match = value.match(/(?:youtube\.com\/(?:watch\?v=|embed\/|shorts\/|v\/)|youtu\.be\/)([a-zA-Z0-9_-]{11})/);
  return match?.[1] ?? "";
}

export function formatListed(value: string) {
  const day = value.slice(0, 10);
  if (!/^\d{4}-\d{2}-\d{2}$/.test(day)) return value ? "Listed" : "";
  const date = new Date(`${day}T00:00:00`);
  if (Number.isNaN(date.getTime())) return "";
  return `Listed ${date.toLocaleDateString("en-IN", { day: "numeric", month: "short", year: "numeric" })}`;
}

export function mapLot(row: Record<string, unknown>): Lot {
  const images = Array.isArray(row.image_urls) ? row.image_urls.map(text).filter(Boolean) : [];
  const price = Number(row.price) || 0;
  return {
    id: Number(row.id) || 0,
    name: text(row.product_name) || "Listing",
    category: text(row.category) || "Laptops",
    description: text(row.description),
    price,
    stock: Number(row.stock) || 0,
    status: Number(row.status ?? 1),
    listed: formatListed(text(row.stock_date) || text(row.created_at)),
    image: text(row.main_image) || images[0] || "",
    youtube: text(row.youtube_video),
    sheet: Boolean(row.has_stock_sheet),
    vendorId: Number(row.vendor_id) || 0,
    vendorName: text(row.vendor_name) || "Dealer",
    city: text(row.vendor_city) || text(row.vendor_location) || "India",
    phone: text(row.vendor_number),
    verified: row.vendor_shop_trusted === true || Number(row.vendor_gst_verified) === 1,
  };
}

async function getJson<T>(path: string): Promise<T> {
  const res = await fetch(`${TRADE_API}${path}`);
  if (!res.ok) throw new Error(`Request failed (${res.status})`);
  return (await res.json()) as T;
}

export async function login(username: string, password: string): Promise<Session> {
  const res = await fetch(`${TRADE_API}/api/vendor/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, password }),
  });
  const data = (await res.json()) as {
    success?: boolean;
    message?: string;
    vendor?: Record<string, unknown>;
  };
  if (!data.success || !data.vendor) throw new Error(data.message || "Login failed");
  const vendor = data.vendor;
  return {
    id: Number(vendor.id) || 0,
    shopName: text(vendor.shop_name) || text(vendor.username) || "Dealer",
    username: text(vendor.username),
    city: text(vendor.location) || "India",
    mobile: text(vendor.mobile),
    gstin: text(vendor.gstin),
    gstVerified: vendor.gst_verified === true || vendor.shop_trusted === true,
  };
}

export async function fetchLots(): Promise<Lot[]> {
  const data = await getJson<{ data?: Record<string, unknown>[] }>("/api/searchProducts");
  return (data.data || []).map(mapLot).filter((lot) => lot.id > 0);
}

export async function fetchMyLots(vendorId: number): Promise<Lot[]> {
  const data = await getJson<{ data?: Record<string, unknown>[] }>(`/api/vendor_products/${vendorId}`);
  return (data.data || []).map(mapLot).filter((lot) => lot.id > 0);
}

export async function fetchConversations(vendorId: number): Promise<Conversation[]> {
  const data = await getJson<{ conversations?: Conversation[] }>(`/api/messages/conversations/${vendorId}`);
  return data.conversations || [];
}

export async function fetchChat(vendorId: number, contactId: number): Promise<ChatLine[]> {
  const data = await getJson<{ messages?: ChatLine[] }>(`/api/messages/chat/${vendorId}/${contactId}`);
  return data.messages || [];
}

export async function sendChat(senderId: number, receiverId: number, message: string) {
  const res = await fetch(`${TRADE_API}/api/messages/send`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ sender_id: senderId, receiver_id: receiverId, message }),
  });
  const data = (await res.json()) as { success?: boolean; message?: string };
  if (!data.success) throw new Error(typeof data.message === "string" ? data.message : "Message was not sent");
}

export async function fetchRequirements(): Promise<RequirementGroup[]> {
  const data = await getJson<{ data?: RequirementGroup[] }>("/api/requirements");
  return data.data || [];
}

export async function postRequirement(vendorId: number, title: string, category: string, quantity: string, description: string) {
  const res = await fetch(`${TRADE_API}/api/requirements`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ vendor_id: vendorId, title, category, quantity, description }),
  });
  const data = (await res.json()) as { status?: boolean; message?: string };
  if (!data.status) throw new Error(data.message || "Could not post the requirement");
}

export async function saveGst(vendorId: number, gstin: string) {
  const res = await fetch(`${TRADE_API}/api/vendor/shop_trust`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ vendor_id: vendorId, gstin }),
  });
  const data = (await res.json()) as { success?: boolean; message?: string; vendor?: Record<string, unknown> };
  if (!data.success) throw new Error(data.message || "Could not save GST");
  return {
    message: data.message || "Saved",
    gstVerified: data.vendor?.gst_verified === true || data.vendor?.shop_trusted === true,
    gstin: text(data.vendor?.gstin) || gstin,
  };
}

export async function addStock(input: {
  vendorId: number;
  name: string;
  category: string;
  description: string;
  price: string;
  stock: string;
  youtube: string;
  photo: File | null;
  sheet: File | null;
}) {
  const body = new FormData();
  body.set("vendor_id", String(input.vendorId));
  body.set("product_name", input.name);
  body.set("category", input.category);
  body.set("description", input.description);
  body.set("price", input.price);
  body.set("stock", input.stock);
  body.set("youtube_video", input.youtube);
  body.set("status", "1");
  if (input.photo) body.append("images[]", input.photo);
  const res = await fetch(`${TRADE_API}/api/products/add`, { method: "POST", body });
  const data = (await res.json()) as { status?: boolean; message?: string; data?: { id?: number } };
  if (!data.status || !data.data?.id) throw new Error(data.message || "Could not list this stock");
  if (input.sheet) {
    const sheet = new FormData();
    sheet.set("vendor_id", String(input.vendorId));
    sheet.set("file", input.sheet);
    const sheetRes = await fetch(`${TRADE_API}/api/products/${data.data.id}/stock-sheet`, { method: "POST", body: sheet });
    const sheetData = (await sheetRes.json()) as { status?: boolean; message?: string };
    if (!sheetData.status) throw new Error(sheetData.message || "Stock was listed, but the Excel sheet was not saved");
  }
  return data.data.id;
}

export async function fetchSheet(productId: number, vendorId: number) {
  const res = await fetch(`${TRADE_API}/api/products/${productId}/stock-sheet?vendor_id=${vendorId}`);
  const data = (await res.json()) as { status?: boolean; message?: string; headers?: string[]; rows?: string[][] };
  if (!data.status) throw new Error(data.message || "Could not open the stock sheet");
  return { headers: data.headers || [], rows: data.rows || [] };
}

export function whatsAppShare(lot: Lot) {
  const link = `https://mylaptopmarket.com/product.html?id=${lot.id}`;
  const text = `${lot.name} — ${lot.stock} units${lot.price ? `, ₹${lot.price.toLocaleString("en-IN")}` : ""}\n${link}`;
  return `https://wa.me/?text=${encodeURIComponent(text)}`;
}
