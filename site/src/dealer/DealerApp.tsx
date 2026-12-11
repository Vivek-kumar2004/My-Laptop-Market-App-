import { useEffect, useMemo, useState, type FormEvent } from "react";
import { Link } from "react-router-dom";
import {
  CATEGORIES,
  type Conversation,
  type ChatLine,
  type Lot,
  type RequirementGroup,
  type Session,
  addStock,
  fetchChat,
  fetchConversations,
  fetchLots,
  fetchMyLots,
  fetchRequirements,
  fetchSheet,
  login,
  postRequirement,
  readSession,
  saveGst,
  sendChat,
  whatsAppShare,
  writeSession,
  youtubeId,
} from "./tradeApi";

type Screen =
  | "home"
  | "market"
  | "sell"
  | "shorts"
  | "profile"
  | "messages"
  | "stock"
  | "requirements"
  | "verify"
  | "saved"
  | "fav"
  | "lot"
  | "chat";

const TABS: { id: Screen; label: string; sell?: boolean }[] = [
  { id: "home", label: "Home" },
  { id: "market", label: "Market" },
  { id: "sell", label: "Sell", sell: true },
  { id: "shorts", label: "Shorts" },
  { id: "profile", label: "Profile" },
];

const SAVED_KEY = "mlm_saved_lots";
const FAV_KEY = "mlm_fav_dealers";

function loadIds(key: string) {
  try {
    const parsed = JSON.parse(localStorage.getItem(key) || "[]") as number[];
    return Array.isArray(parsed) ? parsed.filter((id) => Number.isFinite(id)) : [];
  } catch {
    return [];
  }
}

export function DealerApp() {
  const [screen, setScreen] = useState<Screen>("home");
  const [menu, setMenu] = useState(false);
  const [session, setSession] = useState<Session | null>(() => readSession());
  const [lots, setLots] = useState<Lot[]>([]);
  const [mine, setMine] = useState<Lot[]>([]);
  const [requirements, setRequirements] = useState<RequirementGroup[]>([]);
  const [conversations, setConversations] = useState<Conversation[]>([]);
  const [query, setQuery] = useState("");
  const [saved, setSaved] = useState<number[]>(() => loadIds(SAVED_KEY));
  const [favs, setFavs] = useState<number[]>(() => loadIds(FAV_KEY));
  const [active, setActive] = useState<Lot | null>(null);
  const [contact, setContact] = useState<{ id: number; name: string } | null>(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);

  const unread = conversations.reduce((sum, row) => sum + (row.unread_count || 0), 0);

  useEffect(() => {
    let stop = false;
    (async () => {
      try {
        const [live, needs] = await Promise.all([fetchLots(), fetchRequirements()]);
        if (stop) return;
        setLots(live);
        setRequirements(needs);
        setError("");
      } catch (reason) {
        if (!stop) setError(reason instanceof Error ? reason.message : "Could not load live stock");
      } finally {
        if (!stop) setLoading(false);
      }
    })();
    return () => {
      stop = true;
    };
  }, []);

  useEffect(() => {
    if (!session) {
      setConversations([]);
      setMine([]);
      return;
    }
    let stop = false;
    let baseline = false;
    let previous = 0;
    const tick = async () => {
      try {
        const [rows, own] = await Promise.all([fetchConversations(session.id), fetchMyLots(session.id)]);
        if (stop) return;
        setConversations(rows);
        setMine(own);
        const total = rows.reduce((sum, row) => sum + (row.unread_count || 0), 0);
        if (baseline && total > previous && typeof Notification !== "undefined") {
          const newest = rows.find((row) => row.unread_count > 0);
          if (Notification.permission === "granted") {
            new Notification(newest?.contact_name || "New message", {
              body: newest?.last_message || "You have a new message",
            });
          } else if (Notification.permission === "default") {
            void Notification.requestPermission();
          }
        }
        baseline = true;
        previous = total;
      } catch {
        /* keep the last inbox */
      }
    };
    void tick();
    const timer = window.setInterval(() => void tick(), 15000);
    return () => {
      stop = true;
      window.clearInterval(timer);
    };
  }, [session]);

  const filtered = useMemo(() => {
    const needle = query.trim().toLowerCase();
    if (!needle) return lots;
    return lots.filter((lot) =>
      [lot.name, lot.category, lot.city, lot.vendorName, lot.description].join(" ").toLowerCase().includes(needle),
    );
  }, [lots, query]);

  const shorts = lots.filter((lot) => youtubeId(lot.youtube));

  function openLot(lot: Lot) {
    setActive(lot);
    setScreen("lot");
  }

  function toggleSaved(id: number) {
    setSaved((current) => {
      const next = current.includes(id) ? current.filter((item) => item !== id) : [id, ...current];
      localStorage.setItem(SAVED_KEY, JSON.stringify(next));
      return next;
    });
  }

  function toggleFav(lot: Lot) {
    if (!lot.vendorId) return;
    setFavs((current) => {
      const next = current.includes(lot.vendorId) ? current.filter((item) => item !== lot.vendorId) : [lot.vendorId, ...current];
      localStorage.setItem(FAV_KEY, JSON.stringify(next));
      return next;
    });
  }

  function go(next: Screen) {
    setMenu(false);
    setScreen(next);
  }

  function signOut() {
    writeSession(null);
    setSession(null);
    setMenu(false);
    setScreen("home");
  }

  const visible =
    screen === "saved" ? filtered.filter((lot) => saved.includes(lot.id)) : screen === "market" || screen === "home" ? filtered : lots;

  return (
    <div className="min-h-screen bg-[#F4F7FB] text-[#0F172A]">
      <div className="mx-auto grid min-h-screen w-full max-w-[1240px] md:grid-cols-[232px_minmax(0,1fr)]">
        <aside className="sticky top-0 hidden h-screen flex-col border-r border-[#E2E8F0] bg-white px-3 py-5 md:flex">
          <Link to="/" className="px-3 text-[15px] font-bold tracking-tight">
            My Laptop Market
          </Link>
          <p className="px-3 pt-1 text-xs text-[#64748B]">{session?.shopName || "Dealer desk"}</p>
          <nav className="mt-6 grid gap-1" aria-label="Dealer">
            {TABS.map((tab) => (
              <NavButton key={tab.id} active={screen === tab.id} sell={tab.sell} onClick={() => go(tab.id)}>
                {tab.label}
              </NavButton>
            ))}
            <div className="my-3 h-px bg-[#E2E8F0]" />
            <NavButton active={screen === "messages"} badge={unread} onClick={() => go("messages")}>
              Messages
            </NavButton>
            <NavButton active={screen === "stock"} onClick={() => go("stock")}>
              My stock
            </NavButton>
            <NavButton active={screen === "requirements"} onClick={() => go("requirements")}>
              Requirements
            </NavButton>
            <NavButton active={screen === "verify"} onClick={() => go("verify")}>
              Partner verification
            </NavButton>
            <NavButton active={screen === "fav"} onClick={() => go("fav")}>
              Fav dealers
            </NavButton>
            <NavButton active={screen === "saved"} onClick={() => go("saved")}>
              Saved
            </NavButton>
          </nav>
          <div className="mt-auto grid gap-2 px-2">
            {session ? (
              <button type="button" onClick={signOut} className="rounded-xl px-3 py-2 text-left text-sm font-semibold text-[#EF4444]">
                Log out
              </button>
            ) : null}
            <Link to="/" className="rounded-xl px-3 py-2 text-sm font-semibold text-[#64748B]">
              Marketing site
            </Link>
          </div>
        </aside>

        <div className="flex min-w-0 flex-col">
          <header className="sticky top-0 z-20 flex items-center gap-2 border-b border-[#E2E8F0] bg-white/95 px-3 py-2 backdrop-blur md:px-6">
            <button
              type="button"
              className="relative grid h-11 w-11 place-items-center rounded-full hover:bg-[#F1F5F9] md:hidden"
              aria-label="Menu"
              onClick={() => setMenu(true)}
            >
              <span className="block h-0.5 w-4 bg-current shadow-[0_5px_0_currentColor,0_-5px_0_currentColor]" />
              {unread > 0 ? <i className="absolute right-2 top-2 h-2.5 w-2.5 rounded-full bg-[#EF4444]" /> : null}
            </button>
            <div className="min-w-0 flex-1">
              <p className="truncate text-sm font-bold">My Laptop Market</p>
              <p className="truncate text-[11px] text-[#64748B]">{session ? session.shopName : "B2B only"}</p>
            </div>
            <button type="button" onClick={() => go("saved")} className="rounded-full px-3 py-2 text-xs font-semibold text-[#2563EB]">
              Saved
            </button>
          </header>

          <main className="flex-1 px-4 py-4 pb-28 md:px-6 md:pb-8">
            {error ? <p className="mb-3 rounded-xl bg-[#FEF2F2] px-3 py-2 text-sm text-[#B91C1C]">{error}</p> : null}
            {loading && screen !== "sell" && screen !== "profile" ? <p className="text-sm text-[#64748B]">Loading live stock…</p> : null}

            {screen === "home" ? (
              <Home
                session={session}
                query={query}
                onQuery={setQuery}
                pending={loading}
                lots={visible.slice(0, 12)}
                requirements={requirements.slice(0, 4)}
                onLot={openLot}
                onShorts={() => go("shorts")}
                onMarket={() => go("market")}
                onPost={() => go("requirements")}
              />
            ) : null}
            {screen === "market" || screen === "saved" ? (
              <LotGrid
                title={screen === "saved" ? "Saved lots" : "Market"}
                lots={visible}
                saved={saved}
                onLot={openLot}
                onSave={toggleSaved}
                query={query}
                onQuery={setQuery}
              />
            ) : null}
            {screen === "sell" ? <Sell session={session} onNeedLogin={() => go("profile")} onListed={() => go("stock")} /> : null}
            {screen === "shorts" ? <Shorts lots={shorts} onLot={openLot} /> : null}
            {screen === "profile" ? (
              <Profile session={session} onSession={setSession} unread={unread} onOpen={go} />
            ) : null}
            {screen === "messages" ? (
              <Messages
                session={session}
                rows={conversations}
                onOpen={(row) => {
                  setContact({ id: row.contact_id, name: row.contact_name });
                  setScreen("chat");
                }}
                onNeedLogin={() => go("profile")}
              />
            ) : null}
            {screen === "chat" && contact && session ? (
              <Chat
                session={session}
                contact={contact}
                onBack={() => go("messages")}
              />
            ) : null}
            {screen === "stock" ? (
              <MyStock session={session} lots={mine} onLot={openLot} onSell={() => go("sell")} onNeedLogin={() => go("profile")} />
            ) : null}
            {screen === "requirements" ? (
              <Requirements session={session} rows={requirements} onNeedLogin={() => go("profile")} onPosted={setRequirements} />
            ) : null}
            {screen === "verify" ? (
              <Verify session={session} onSession={setSession} onNeedLogin={() => go("profile")} />
            ) : null}
            {screen === "fav" ? (
              <LotGrid
                title="Favourite dealers"
                lots={lots.filter((lot) => favs.includes(lot.vendorId))}
                saved={saved}
                onLot={openLot}
                onSave={toggleSaved}
              />
            ) : null}
            {screen === "lot" && active ? (
              <LotDetail
                lot={active}
                saved={saved.includes(active.id)}
                fav={favs.includes(active.vendorId)}
                session={session}
                onBack={() => go("market")}
                onSave={() => toggleSaved(active.id)}
                onFav={() => toggleFav(active)}
                onMessage={() => {
                  setContact({ id: active.vendorId, name: active.vendorName });
                  setScreen("chat");
                }}
              />
            ) : null}
          </main>
        </div>
      </div>

      <nav className="fixed inset-x-0 bottom-0 z-30 grid grid-cols-5 border-t border-[#E2E8F0] bg-white px-1 py-1 md:hidden" aria-label="Primary">
        {TABS.map((tab) => (
          <button
            key={tab.id}
            type="button"
            onClick={() => go(tab.id)}
            className={`rounded-xl py-2 text-[11px] font-bold ${tab.sell ? "text-[#2563EB]" : screen === tab.id ? "text-[#0F172A]" : "text-[#94A3B8]"}`}
          >
            {tab.label}
          </button>
        ))}
      </nav>

      {menu ? (
        <button type="button" className="fixed inset-0 z-40 bg-[#0F172A]/60 md:hidden" aria-label="Close menu" onClick={() => setMenu(false)}>
          <span
            className="absolute left-0 top-0 flex h-full w-[min(100%,320px)] flex-col bg-white p-5 text-left"
            onClick={(event) => event.stopPropagation()}
          >
            <strong className="text-xl">Menu</strong>
            <span className="text-sm text-[#64748B]">{session?.shopName || "Log in from Profile"}</span>
            <span className="mt-4 grid gap-1">
              <MenuLink badge={unread} onClick={() => go("messages")}>Messages</MenuLink>
              <MenuLink onClick={() => go("stock")}>My stock</MenuLink>
              <MenuLink onClick={() => go("requirements")}>Requirements</MenuLink>
              <MenuLink onClick={() => go("verify")}>Partner verification</MenuLink>
              <MenuLink onClick={() => go("fav")}>Fav dealers</MenuLink>
            </span>
            {session ? (
              <button type="button" onClick={signOut} className="mt-auto text-left font-semibold text-[#EF4444]">
                Log out
              </button>
            ) : null}
          </span>
        </button>
      ) : null}
    </div>
  );
}

function NavButton({
  children,
  active,
  sell,
  badge,
  onClick,
}: {
  children: string;
  active?: boolean;
  sell?: boolean;
  badge?: number;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`flex items-center justify-between rounded-xl px-3 py-2.5 text-left text-sm font-semibold ${
        sell ? "text-[#2563EB]" : active ? "bg-[#EFF6FF] text-[#1D4ED8]" : "text-[#334155] hover:bg-[#F8FAFC]"
      }`}
    >
      {children}
      {badge ? <em className="rounded-full bg-[#EF4444] px-1.5 text-[10px] font-bold not-italic text-white">{badge > 9 ? "9+" : badge}</em> : null}
    </button>
  );
}

function MenuLink({ children, badge, onClick }: { children: string; badge?: number; onClick: () => void }) {
  return (
    <button type="button" onClick={onClick} className="flex items-center justify-between rounded-xl px-2 py-3 text-left text-base font-semibold">
      {children}
      {badge ? <em className="rounded-full bg-[#EF4444] px-2 py-0.5 text-xs font-bold not-italic text-white">{badge > 9 ? "9+" : badge}</em> : null}
    </button>
  );
}

function Home({
  session,
  query,
  onQuery,
  lots,
  pending,
  requirements,
  onLot,
  onShorts,
  onMarket,
  onPost,
}: {
  session: Session | null;
  query: string;
  onQuery: (value: string) => void;
  lots: Lot[];
  pending?: boolean;
  requirements: RequirementGroup[];
  onLot: (lot: Lot) => void;
  onShorts: () => void;
  onMarket: () => void;
  onPost: () => void;
}) {
  return (
    <div className="grid gap-4">
      <div>
        <p className="text-sm text-[#64748B]">{session ? `Good to see you, ${session.shopName}` : "Good morning"}</p>
        <h1 className="text-2xl font-bold tracking-tight sm:text-3xl">Your daily business edge.</h1>
      </div>
      <input
        value={query}
        onChange={(event) => onQuery(event.target.value)}
        placeholder="Search laptops, brand, CPU, city"
        className="h-12 w-full rounded-2xl border border-[#E2E8F0] bg-white px-4 text-sm outline-none focus:border-[#2563EB]"
      />
      <button type="button" onClick={onShorts} className="flex items-center justify-between rounded-2xl bg-white px-4 py-3 text-left font-semibold shadow-sm">
        Shorts <span className="text-[#2563EB]">Open</span>
      </button>
      <div className="flex items-end justify-between gap-3">
        <h2 className="text-lg font-bold">New lots near you</h2>
        <button type="button" onClick={onMarket} className="text-sm font-semibold text-[#2563EB]">
          All lots
        </button>
      </div>
      <LotGrid lots={lots} onLot={onLot} pending={pending} />
      <div className="flex items-end justify-between">
        <h2 className="text-lg font-bold">Hot requirements</h2>
        <button type="button" onClick={onPost} className="text-sm font-semibold text-[#2563EB]">
          Post yours
        </button>
      </div>
      <div className="grid gap-2 sm:grid-cols-2">
        {requirements.map((item) => (
          <article key={item.title} className="rounded-2xl bg-white p-4 shadow-sm">
            <h3 className="font-bold">{item.title}</h3>
            <p className="mt-1 text-sm text-[#64748B]">
              {item.category} · {item.quantity || "Any"} units · {item.count} dealer{item.count === 1 ? "" : "s"}
            </p>
          </article>
        ))}
      </div>
    </div>
  );
}

function LotGrid({
  title,
  lots,
  saved,
  onLot,
  onSave,
  query,
  onQuery,
  pending,
}: {
  title?: string;
  lots: Lot[];
  saved?: number[];
  onLot: (lot: Lot) => void;
  onSave?: (id: number) => void;
  query?: string;
  onQuery?: (value: string) => void;
  pending?: boolean;
}) {
  return (
    <section>
      {title ? <h1 className="mb-3 text-2xl font-bold">{title}</h1> : null}
      {onQuery ? (
        <input
          value={query || ""}
          onChange={(event) => onQuery(event.target.value)}
          placeholder="Search this stock"
          className="mb-3 h-11 w-full rounded-2xl border border-[#E2E8F0] bg-white px-4 text-sm outline-none focus:border-[#2563EB]"
        />
      ) : null}
      {lots.length === 0 && !pending ? <p className="text-sm text-[#64748B]">No stock matches this view.</p> : null}
      <div className="grid grid-cols-1 gap-3 min-[520px]:grid-cols-2 xl:grid-cols-3">
        {lots.map((lot) => (
          <article key={lot.id} className="flex flex-col overflow-hidden rounded-2xl bg-white shadow-sm">
            <button type="button" onClick={() => onLot(lot)} className="block text-left">
              <div className="aspect-[4/3] bg-[#E2E8F0]">
                {lot.image ? <img src={lot.image} alt="" className="h-full w-full object-cover" /> : null}
              </div>
              <div className="p-3">
                <p className="text-[11px] font-bold uppercase tracking-wide text-[#2563EB]">{lot.category}</p>
                <h3 className="mt-1 line-clamp-2 font-bold">{lot.name}</h3>
                <p className="mt-1 text-xs text-[#64748B]">
                  {lot.city}
                  {lot.listed ? ` · ${lot.listed}` : ""}
                </p>
                <p className="mt-2 text-sm font-semibold">
                  {lot.vendorName} {lot.verified ? <span className="text-[#16A34A]">Verified</span> : null}
                </p>
                <p className="text-sm">
                  ₹{lot.price.toLocaleString("en-IN")} · {lot.stock} in stock
                  {lot.status !== 1 ? <span className="ml-1 text-[#B45309]">Inactive</span> : null}
                </p>
              </div>
            </button>
            {onSave ? (
              <button type="button" onClick={() => onSave(lot.id)} className="border-t border-[#F1F5F9] px-3 py-2 text-left text-xs font-semibold text-[#2563EB]">
                {saved?.includes(lot.id) ? "Saved" : "Save"}
              </button>
            ) : null}
          </article>
        ))}
      </div>
    </section>
  );
}

function Shorts({ lots, onLot }: { lots: Lot[]; onLot: (lot: Lot) => void }) {
  return (
    <div>
      <h1 className="text-2xl font-bold">Shorts</h1>
      <p className="mt-1 text-sm text-[#64748B]">Product videos from live dealer stock.</p>
      {lots.length === 0 ? <p className="mt-4 text-sm text-[#64748B]">No shorts yet.</p> : null}
      <div className="mt-4 grid gap-4 md:grid-cols-2 xl:grid-cols-3">
        {lots.map((lot) => {
          const id = youtubeId(lot.youtube);
          return (
            <article key={lot.id} className="overflow-hidden rounded-2xl bg-white shadow-sm">
              <div className="aspect-[9/16] max-h-[70vh] bg-black">
                <iframe
                  title={lot.name}
                  src={`https://www.youtube.com/embed/${id}`}
                  className="h-full w-full"
                  allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
                  allowFullScreen
                />
              </div>
              <button type="button" onClick={() => onLot(lot)} className="block w-full px-3 py-3 text-left">
                <strong>{lot.name}</strong>
                <span className="mt-1 block text-xs text-[#64748B]">{lot.vendorName}</span>
              </button>
            </article>
          );
        })}
      </div>
    </div>
  );
}

function Sell({ session, onNeedLogin, onListed }: { session: Session | null; onNeedLogin: () => void; onListed: () => void }) {
  const [name, setName] = useState("");
  const [category, setCategory] = useState(CATEGORIES[0]);
  const [quantity, setQuantity] = useState("");
  const [price, setPrice] = useState("");
  const [condition, setCondition] = useState("Refurbished");
  const [description, setDescription] = useState("");
  const [youtube, setYoutube] = useState("");
  const [photo, setPhoto] = useState<File | null>(null);
  const [sheet, setSheet] = useState<File | null>(null);
  const [busy, setBusy] = useState(false);
  const [note, setNote] = useState("");

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (!session) {
      onNeedLogin();
      return;
    }
    setBusy(true);
    setNote("");
    try {
      const details = condition ? `Condition: ${condition}\n\n${description}` : description;
      await addStock({
        vendorId: session.id,
        name,
        category,
        description: details,
        price,
        stock: quantity,
        youtube,
        photo,
        sheet,
      });
      setName("");
      setQuantity("");
      setPrice("");
      setDescription("");
      setYoutube("");
      setPhoto(null);
      setSheet(null);
      onListed();
    } catch (reason) {
      setNote(reason instanceof Error ? reason.message : "Could not list this stock");
    } finally {
      setBusy(false);
    }
  }

  if (!session) return <NeedLogin onLogin={onNeedLogin} title="Sell stock" />;

  return (
    <form onSubmit={(event) => void submit(event)} className="mx-auto grid max-w-2xl gap-3">
      <h1 className="text-2xl font-bold">Sell stock</h1>
      <p className="text-sm text-[#64748B]">Tell buyers what you have in stock. The Sell action stays blue, same as the app.</p>
      <Field label="Product name" value={name} onChange={setName} placeholder="HP EliteBook 840 G7" />
      <div className="grid gap-3 sm:grid-cols-2">
        <Field label="Stock quantity" value={quantity} onChange={setQuantity} placeholder="50" />
        <label className="grid gap-1 text-sm font-semibold">
          Category
          <select value={category} onChange={(event) => setCategory(event.target.value)} className="h-11 rounded-xl border border-[#E2E8F0] bg-white px-3 font-medium">
            {CATEGORIES.map((item) => (
              <option key={item}>{item}</option>
            ))}
          </select>
        </label>
      </div>
      <Field label="Selling price" value={price} onChange={setPrice} placeholder="35000" />
      <Field label="Condition" value={condition} onChange={setCondition} placeholder="Refurbished" />
      <label className="grid gap-1 text-sm font-semibold">
        Description
        <textarea value={description} onChange={(event) => setDescription(event.target.value)} rows={4} className="rounded-xl border border-[#E2E8F0] px-3 py-2 font-medium" placeholder="CPU, RAM, SSD, battery, adapter" />
      </label>
      <Field label="Shorts link" value={youtube} onChange={setYoutube} placeholder="https://youtube.com/shorts/..." />
      <label className="grid gap-1 text-sm font-semibold">
        Photo
        <input type="file" accept="image/*" onChange={(event) => setPhoto(event.target.files?.[0] || null)} />
      </label>
      <label className="grid gap-1 text-sm font-semibold">
        Excel stock sheet
        <input type="file" accept=".xlsx,.xls" onChange={(event) => setSheet(event.target.files?.[0] || null)} />
      </label>
      {note ? <p className="text-sm text-[#B91C1C]">{note}</p> : null}
      <button type="submit" disabled={busy} className="h-12 rounded-2xl bg-[#2563EB] text-sm font-bold text-white disabled:opacity-60">
        {busy ? "Listing…" : "List stock"}
      </button>
    </form>
  );
}

function Field({ label, value, onChange, placeholder }: { label: string; value: string; onChange: (value: string) => void; placeholder?: string }) {
  return (
    <label className="grid gap-1 text-sm font-semibold">
      {label}
      <input value={value} placeholder={placeholder} onChange={(event) => onChange(event.target.value)} className="h-11 rounded-xl border border-[#E2E8F0] bg-white px-3 font-medium" />
    </label>
  );
}

function Profile({
  session,
  onSession,
  unread,
  onOpen,
}: {
  session: Session | null;
  onSession: (session: Session | null) => void;
  unread: number;
  onOpen: (screen: Screen) => void;
}) {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [note, setNote] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setNote("");
    try {
      const next = await login(username, password);
      writeSession(next);
      onSession(next);
      setPassword("");
    } catch (reason) {
      setNote(reason instanceof Error ? reason.message : "Login failed");
    } finally {
      setBusy(false);
    }
  }

  if (!session) {
    return (
      <form onSubmit={(event) => void submit(event)} className="mx-auto grid max-w-md gap-3">
        <h1 className="text-2xl font-bold">Dealer login</h1>
        <p className="text-sm text-[#64748B]">Same account as the Android and iOS apps.</p>
        <Field label="Username" value={username} onChange={setUsername} />
        <label className="grid gap-1 text-sm font-semibold">
          Password
          <input type="password" value={password} onChange={(event) => setPassword(event.target.value)} className="h-11 rounded-xl border border-[#E2E8F0] px-3 font-medium" />
        </label>
        {note ? <p className="text-sm text-[#B91C1C]">{note}</p> : null}
        <button type="submit" disabled={busy} className="h-12 rounded-2xl bg-[#2563EB] font-bold text-white">
          {busy ? "Signing in…" : "Log in"}
        </button>
        <a className="text-sm font-semibold text-[#2563EB]" href="https://mylaptopmarket.com/api/vendor/register">
          Create account
        </a>
        <a className="text-sm font-semibold text-[#2563EB]" href="https://mylaptopmarket.com/api/vendor/google-auth">
          Continue with Google
        </a>
      </form>
    );
  }

  return (
    <div className="grid gap-3">
      <h1 className="text-2xl font-bold">{session.shopName}</h1>
      <p className="text-sm text-[#64748B]">
        {session.city}
        {session.gstVerified ? " · GST verified" : " · GST not verified yet"}
      </p>
      <div className="grid gap-2 sm:grid-cols-2">
        <MenuLink badge={unread} onClick={() => onOpen("messages")}>Messages</MenuLink>
        <MenuLink onClick={() => onOpen("stock")}>My stock</MenuLink>
        <MenuLink onClick={() => onOpen("requirements")}>Requirements</MenuLink>
        <MenuLink onClick={() => onOpen("verify")}>Partner verification</MenuLink>
      </div>
      <button
        type="button"
        onClick={() => {
          writeSession(null);
          onSession(null);
        }}
        className="justify-self-start font-semibold text-[#EF4444]"
      >
        Log out
      </button>
    </div>
  );
}

function Messages({
  session,
  rows,
  onOpen,
  onNeedLogin,
}: {
  session: Session | null;
  rows: Conversation[];
  onOpen: (row: Conversation) => void;
  onNeedLogin: () => void;
}) {
  if (!session) return <NeedLogin onLogin={onNeedLogin} title="Messages" />;
  return (
    <div>
      <h1 className="text-2xl font-bold">Messages</h1>
      {rows.length === 0 ? <p className="mt-3 text-sm text-[#64748B]">No messages yet.</p> : null}
      <ul className="mt-3 grid gap-2">
        {rows.map((row) => (
          <li key={row.contact_id}>
            <button type="button" onClick={() => onOpen(row)} className="flex w-full items-center gap-3 rounded-2xl bg-white px-4 py-3 text-left shadow-sm">
              <span className="min-w-0 flex-1">
                <strong className={row.unread_count > 0 ? "text-[#0F172A]" : ""}>{row.contact_name}</strong>
                <span className={`mt-0.5 block truncate text-sm ${row.unread_count > 0 ? "font-semibold text-[#0F172A]" : "text-[#64748B]"}`}>
                  {row.last_message || "No message yet"}
                </span>
              </span>
              {row.unread_count > 0 ? (
                <em className="rounded-full bg-[#EF4444] px-2 py-0.5 text-xs font-bold not-italic text-white">{row.unread_count}</em>
              ) : null}
            </button>
          </li>
        ))}
      </ul>
    </div>
  );
}

function Chat({ session, contact, onBack }: { session: Session; contact: { id: number; name: string }; onBack: () => void }) {
  const [lines, setLines] = useState<ChatLine[]>([]);
  const [draft, setDraft] = useState("");
  const [note, setNote] = useState("");

  useEffect(() => {
    let stop = false;
    const load = () => {
      fetchChat(session.id, contact.id)
        .then((rows) => {
          if (!stop) setLines(rows);
        })
        .catch(() => undefined);
    };
    load();
    const timer = window.setInterval(load, 4000);
    return () => {
      stop = true;
      window.clearInterval(timer);
    };
  }, [session.id, contact.id]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    const message = draft.trim();
    if (!message) return;
    try {
      await sendChat(session.id, contact.id, message);
      setDraft("");
      setLines(await fetchChat(session.id, contact.id));
      setNote("");
    } catch (reason) {
      setNote(reason instanceof Error ? reason.message : "Message was not sent");
    }
  }

  return (
    <div className="mx-auto flex min-h-[60vh] max-w-2xl flex-col">
      <button type="button" onClick={onBack} className="mb-2 text-sm font-semibold text-[#2563EB]">
        Back
      </button>
      <h1 className="text-xl font-bold">{contact.name}</h1>
      <div className="mt-3 flex flex-1 flex-col gap-2">
        {lines.map((line) => {
          const mine = line.sender_id === session.id;
          return (
            <p key={line.id} className={`max-w-[80%] rounded-2xl px-3 py-2 text-sm ${mine ? "self-end bg-[#2563EB] text-white" : "self-start bg-white"}`}>
              {line.message}
            </p>
          );
        })}
      </div>
      <form onSubmit={(event) => void submit(event)} className="mt-3 flex gap-2">
        <input value={draft} onChange={(event) => setDraft(event.target.value)} placeholder="Type a message" className="h-11 flex-1 rounded-xl border border-[#E2E8F0] px-3" />
        <button className="rounded-xl bg-[#2563EB] px-4 text-sm font-bold text-white">Send</button>
      </form>
      {note ? <p className="mt-2 text-sm text-[#B91C1C]">{note}</p> : null}
    </div>
  );
}

function MyStock({
  session,
  lots,
  onLot,
  onSell,
  onNeedLogin,
}: {
  session: Session | null;
  lots: Lot[];
  onLot: (lot: Lot) => void;
  onSell: () => void;
  onNeedLogin: () => void;
}) {
  if (!session) return <NeedLogin onLogin={onNeedLogin} title="My stock" />;
  return (
    <div>
      <div className="mb-3 flex items-center justify-between gap-3">
        <h1 className="text-2xl font-bold">My stock</h1>
        <button type="button" onClick={onSell} className="rounded-full bg-[#2563EB] px-4 py-2 text-sm font-bold text-white">
          Add stock
        </button>
      </div>
      <p className="mb-3 text-sm text-[#64748B]">Includes listings that are not currently active.</p>
      <LotGrid lots={lots} onLot={onLot} />
    </div>
  );
}

function Requirements({
  session,
  rows,
  onNeedLogin,
  onPosted,
}: {
  session: Session | null;
  rows: RequirementGroup[];
  onNeedLogin: () => void;
  onPosted: (rows: RequirementGroup[]) => void;
}) {
  const [title, setTitle] = useState("");
  const [category, setCategory] = useState(CATEGORIES[0]);
  const [quantity, setQuantity] = useState("");
  const [description, setDescription] = useState("");
  const [note, setNote] = useState("");

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (!session) {
      onNeedLogin();
      return;
    }
    try {
      await postRequirement(session.id, title, category, quantity, description);
      setTitle("");
      setQuantity("");
      setDescription("");
      setNote("Requirement posted.");
      onPosted(await fetchRequirements());
    } catch (reason) {
      setNote(reason instanceof Error ? reason.message : "Could not post");
    }
  }

  return (
    <div className="grid gap-4 lg:grid-cols-[minmax(0,1fr)_320px]">
      <div>
        <h1 className="text-2xl font-bold">Requirements</h1>
        <div className="mt-3 grid gap-2">
          {rows.map((item) => (
            <article key={`${item.title}-${item.category}`} className="rounded-2xl bg-white p-4 shadow-sm">
              <h2 className="font-bold">{item.title}</h2>
              <p className="text-sm text-[#64748B]">
                {item.category} · {item.quantity || "Any qty"} · {item.count} dealers
              </p>
            </article>
          ))}
        </div>
      </div>
      <form onSubmit={(event) => void submit(event)} className="grid h-fit gap-2 rounded-2xl bg-white p-4 shadow-sm">
        <h2 className="font-bold">Post a requirement</h2>
        <Field label="Title" value={title} onChange={setTitle} />
        <label className="grid gap-1 text-sm font-semibold">
          Category
          <select value={category} onChange={(event) => setCategory(event.target.value)} className="h-11 rounded-xl border border-[#E2E8F0] px-3">
            {CATEGORIES.map((item) => (
              <option key={item}>{item}</option>
            ))}
          </select>
        </label>
        <Field label="Quantity" value={quantity} onChange={setQuantity} />
        <label className="grid gap-1 text-sm font-semibold">
          Notes
          <textarea value={description} onChange={(event) => setDescription(event.target.value)} rows={3} className="rounded-xl border border-[#E2E8F0] px-3 py-2" />
        </label>
        {note ? <p className="text-sm">{note}</p> : null}
        <button className="h-11 rounded-xl bg-[#2563EB] text-sm font-bold text-white">Post</button>
      </form>
    </div>
  );
}

function Verify({
  session,
  onSession,
  onNeedLogin,
}: {
  session: Session | null;
  onSession: (session: Session) => void;
  onNeedLogin: () => void;
}) {
  const [gstin, setGstin] = useState(session?.gstin || "");
  const [note, setNote] = useState("");
  if (!session) return <NeedLogin onLogin={onNeedLogin} title="Partner verification" />;
  return (
    <form
      className="mx-auto grid max-w-lg gap-3"
      onSubmit={(event) => {
        event.preventDefault();
        void saveGst(session.id, gstin)
          .then((result) => {
            setNote(result.message);
            const next = { ...session, gstin: result.gstin, gstVerified: result.gstVerified };
            writeSession(next);
            onSession(next);
          })
          .catch((reason: unknown) => setNote(reason instanceof Error ? reason.message : "Could not save GST"));
      }}
    >
      <h1 className="text-2xl font-bold">Partner verification</h1>
      <p className="text-sm text-[#64748B]">The verified stamp appears when GST details are saved. A shop photo is optional.</p>
      <p className="text-sm font-semibold">{session.gstVerified ? "Verified" : "Not verified yet"}</p>
      <Field label="GSTIN" value={gstin} onChange={setGstin} placeholder="15-character GSTIN" />
      {note ? <p className="text-sm">{note}</p> : null}
      <button className="h-12 rounded-2xl bg-[#2563EB] font-bold text-white">Save GST</button>
    </form>
  );
}

function LotDetail({
  lot,
  saved,
  fav,
  session,
  onBack,
  onSave,
  onFav,
  onMessage,
}: {
  lot: Lot;
  saved: boolean;
  fav: boolean;
  session: Session | null;
  onBack: () => void;
  onSave: () => void;
  onFav: () => void;
  onMessage: () => void;
}) {
  const [sheet, setSheet] = useState<{ headers: string[]; rows: string[][] } | null>(null);
  const [note, setNote] = useState("");
  const video = youtubeId(lot.youtube);
  return (
    <article className="mx-auto grid max-w-3xl gap-4">
      <button type="button" onClick={onBack} className="text-sm font-semibold text-[#2563EB]">
        Back
      </button>
      {lot.image ? <img src={lot.image} alt="" className="max-h-[420px] w-full rounded-2xl object-cover" /> : null}
      <div>
        <p className="text-xs font-bold uppercase text-[#2563EB]">{lot.category}</p>
        <h1 className="text-2xl font-bold">{lot.name}</h1>
        <p className="mt-1 text-sm text-[#64748B]">
          {lot.vendorName}
          {lot.verified ? " · Verified" : ""} · {lot.city}
          {lot.listed ? ` · ${lot.listed}` : ""}
        </p>
        <p className="mt-2 text-lg font-bold">
          ₹{lot.price.toLocaleString("en-IN")} · {lot.stock} in stock
        </p>
        {lot.description ? <p className="mt-3 whitespace-pre-wrap text-sm leading-6">{lot.description}</p> : null}
      </div>
      {video ? (
        <div>
          <h2 className="mb-2 font-bold">Shorts</h2>
          <div className="aspect-video overflow-hidden rounded-2xl bg-black">
            <iframe title="Shorts" src={`https://www.youtube.com/embed/${video}`} className="h-full w-full" allowFullScreen />
          </div>
        </div>
      ) : null}
      <div className="flex flex-wrap gap-2">
        <a href={whatsAppShare(lot)} target="_blank" rel="noreferrer" className="rounded-full bg-[#16A34A] px-4 py-2 text-sm font-bold text-white">
          Share on WhatsApp
        </a>
        <button type="button" onClick={onSave} className="rounded-full border border-[#CBD5E1] px-4 py-2 text-sm font-semibold">
          {saved ? "Saved" : "Save"}
        </button>
        <button type="button" onClick={onFav} className="rounded-full border border-[#CBD5E1] px-4 py-2 text-sm font-semibold">
          {fav ? "Favourite dealer" : "Fav dealer"}
        </button>
        {lot.phone ? (
          <a href={`tel:${lot.phone}`} className="rounded-full border border-[#CBD5E1] px-4 py-2 text-sm font-semibold">
            Call
          </a>
        ) : null}
        {session && lot.vendorId !== session.id ? (
          <button type="button" onClick={onMessage} className="rounded-full bg-[#2563EB] px-4 py-2 text-sm font-bold text-white">
            Message
          </button>
        ) : null}
        {lot.sheet && session ? (
          <button
            type="button"
            className="rounded-full border border-[#CBD5E1] px-4 py-2 text-sm font-semibold"
            onClick={() => {
              void fetchSheet(lot.id, session.id)
                .then((data) => setSheet({ headers: data.headers || [], rows: data.rows || [] }))
                .catch((reason: unknown) => setNote(reason instanceof Error ? reason.message : "Could not open the sheet"));
            }}
          >
            View stock sheet
          </button>
        ) : null}
      </div>
      {note ? <p className="text-sm text-[#B91C1C]">{note}</p> : null}
      {sheet ? (
        <div className="overflow-x-auto rounded-2xl bg-white">
          <table className="min-w-full text-left text-sm">
            <thead>
              <tr>
                {sheet.headers.map((cell) => (
                  <th key={cell} className="border-b px-3 py-2 font-semibold">
                    {cell}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {sheet.rows.map((row, index) => (
                <tr key={index}>
                  {row.map((cell, cellIndex) => (
                    <td key={cellIndex} className="border-b px-3 py-2">
                      {cell}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : null}
    </article>
  );
}

function NeedLogin({ title, onLogin }: { title: string; onLogin: () => void }) {
  return (
    <div className="grid gap-3">
      <h1 className="text-2xl font-bold">{title}</h1>
      <p className="text-sm text-[#64748B]">Log in with the same dealer account you use in the app.</p>
      <button type="button" onClick={onLogin} className="h-11 w-fit rounded-xl bg-[#2563EB] px-5 text-sm font-bold text-white">
        Log in
      </button>
    </div>
  );
}
