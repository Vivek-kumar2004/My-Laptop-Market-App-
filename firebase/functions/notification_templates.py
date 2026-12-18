from __future__ import annotations


TEMPLATES = {
    "first_lot": {
        "en": [
            ("📦 Ready to sell your stock?", "Upload your first lot and connect with dealers across India."),
            ("💻 Have laptops in stock?", "List your available stock and start receiving enquiries."),
            ("🚀 Start selling today!", "Showcase your inventory to buyers on My Laptop Market."),
        ],
        "hi": [
            ("📦 अपना स्टॉक बेचने के लिए तैयार हैं?", "अपना पहला लॉट अपलोड करें और पूरे भारत के डीलरों से जुड़ें।"),
            ("💻 स्टॉक में लैपटॉप हैं?", "अपना उपलब्ध स्टॉक लिस्ट करें और पूछताछ पाना शुरू करें।"),
            ("🚀 आज ही बेचना शुरू करें!", "My Laptop Market पर खरीदारों को अपनी इन्वेंटरी दिखाएँ।"),
        ],
    },
    "first_requirement": {
        "en": [
            ("🔍 Looking for stock?", "Post your requirement and let suppliers contact you."),
            ("💻 What are you looking to buy?", "Share your requirement and receive offers from dealers."),
            ("📢 Let sellers know what you need", "Post your buying requirement on My Laptop Market."),
        ],
        "hi": [
            ("🔍 स्टॉक की तलाश है?", "अपनी ज़रूरत पोस्ट करें ताकि सप्लायर आपसे संपर्क कर सकें।"),
            ("💻 आप क्या खरीदना चाहते हैं?", "अपनी ज़रूरत साझा करें और डीलरों से ऑफ़र पाएँ।"),
            ("📢 विक्रेताओं को बताएँ कि आपको क्या चाहिए", "My Laptop Market पर अपनी खरीद ज़रूरत पोस्ट करें।"),
        ],
    },
    "unread_reminder": {
        "en": [("💬 You have {count} unread messages", "Dealers are waiting for your response. Check your inbox.")],
        "hi": [("💬 आपके {count} अपठित संदेश हैं", "डीलर आपके जवाब का इंतज़ार कर रहे हैं। अपना इनबॉक्स देखें।")],
    },
    "daily_summary": {
        "en": [("📊 Today's Market Update", "{lotCount} new lots and {requirementCount} new requirements were posted today. Explore the market.")],
        "hi": [("📊 आज का मार्केट अपडेट", "आज {lotCount} नए लॉट और {requirementCount} नई ज़रूरतें पोस्ट हुईं। मार्केट देखें।")],
    },
    "match_stock": {
        "en": [("🎯 Your requirement has a match!", "{quantity} units of {productName} are now available.")],
        "hi": [("🎯 आपकी ज़रूरत से मेल खाता स्टॉक मिला!", "{productName} की {quantity} यूनिट अब उपलब्ध हैं।")],
    },
    "match_buyer": {
        "en": [("🤝 A buyer needs your stock!", "A buyer is looking for {quantity} units of {productName}.")],
        "hi": [("🤝 एक खरीदार को आपका स्टॉक चाहिए!", "एक खरीदार {productName} की {quantity} यूनिट ढूँढ रहा है।")],
    },
}


def rotate_index(sent_count: int) -> int:
    return int(sent_count or 0) % 3


def _lang(language: str) -> str:
    return "hi" if str(language or "").lower().startswith("hi") else "en"


def render(kind: str, language: str, variant: int = 0, **fields) -> tuple[str, str]:
    lang = _lang(language)
    if kind == "chat":
        sender = str(fields.get("sender_name") or "Dealer")
        preview = str(fields.get("message_preview") or "").strip()
        if not preview:
            preview = "Sent you a message" if lang == "en" else "आपको एक संदेश भेजा"
        hide = bool(fields.get("hide_preview"))
        if hide:
            preview = "New message" if lang == "en" else "नया संदेश"
        return f"💬 {sender}", preview
    if kind == "new_lot":
        name = str(fields.get("product_name") or "Stock")
        quantity = int(fields.get("quantity") or 0)
        price = str(fields.get("price") or "").strip()
        city = str(fields.get("city") or "India")
        unit_word = "unit" if quantity == 1 else "units"
        if lang == "hi":
            title = f"🔥 नया लॉट: {name}"
            qty = f"{quantity} यूनिट" if quantity != 1 else "1 यूनिट"
            body = f"{qty} • {price} • {city}. विवरण देखने के लिए टैप करें." if price else f"{qty} • {city}. विवरण देखने के लिए टैप करें."
        else:
            title = f"🔥 New Lot: {name}"
            bits = [f"{quantity} {unit_word}"]
            if price:
                bits.append(price)
            bits.append(city)
            body = " • ".join(bits) + ". Tap to view details."
        return title, body
    if kind == "new_requirement":
        name = str(fields.get("product_name") or "stock")
        quantity = int(fields.get("quantity") or 0)
        city = str(fields.get("city") or "India")
        if lang == "hi":
            title = f"📢 खरीदार को चाहिए {name}"
            qty = f"{quantity} यूनिट" if quantity else "स्टॉक"
            body = f"{city} में {qty} चाहिए। क्या आप सप्लाई कर सकते हैं?"
        else:
            title = f"📢 Buyer Needs {name}"
            qty = f"{quantity} units" if quantity != 1 else "1 unit"
            if quantity <= 0:
                qty = "Stock"
            body = f"{qty} required in {city}. Can you supply them?"
        return title, body
    variants = TEMPLATES[kind][lang]
    title, body = variants[variant % len(variants)]
    return title.format(**fields), body.format(**fields)
