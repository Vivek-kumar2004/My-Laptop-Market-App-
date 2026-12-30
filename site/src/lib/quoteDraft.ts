export type QuoteDraft = {
  productId: string;
  name: string;
  business: string;
  phone: string;
  quantity: number;
  confirmed: boolean;
};

const QUOTE_DRAFT_KEY = "mlm-quote-draft";

export function readQuoteDraft(): QuoteDraft | null {
  try {
    const raw = localStorage.getItem(QUOTE_DRAFT_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<QuoteDraft>;
    if (!parsed.productId) return null;
    return {
      productId: String(parsed.productId),
      name: String(parsed.name ?? ""),
      business: String(parsed.business ?? ""),
      phone: String(parsed.phone ?? ""),
      quantity: Number(parsed.quantity) || 1,
      confirmed: Boolean(parsed.confirmed),
    };
  } catch {
    return null;
  }
}

export function saveQuoteDraft(draft: QuoteDraft) {
  try {
    localStorage.setItem(QUOTE_DRAFT_KEY, JSON.stringify(draft));
  } catch {
    /* storage can be blocked */
  }
}

export function clearQuoteDraft() {
  try {
    localStorage.removeItem(QUOTE_DRAFT_KEY);
  } catch {
    /* storage can be blocked */
  }
}
