import unittest

from vendor_shell import render_shell


def _html(current: str = "/vendor/dashboard", unread: int = 2) -> str:
    return render_shell(
        title="North Hub",
        body="<h1>Your daily business edge.</h1>",
        shop="North Hub",
        logo="https://example.com/logo.png",
        current=current,
        unread=unread,
        warning="",
        extra_scripts="",
        search="",
    )


class VendorShellTest(unittest.TestCase):
    def test_shell_has_dealer_navigation_and_no_adminlte(self):
        page = _html()
        self.assertIn('class="dealer"', page)
        self.assertIn('aria-label="Dealer"', page)
        self.assertIn('aria-label="Primary"', page)
        self.assertIn("/api/vendor/dashboard", page)
        self.assertIn("/api/vendor/search_products", page)
        self.assertIn("/api/vendor/add_product", page)
        self.assertIn("/api/vendor/messages", page)
        self.assertIn("/api/vendor/profile", page)
        self.assertIn("North Hub", page)
        self.assertIn(">2<", page)
        self.assertNotIn("adminlte", page.lower())
        self.assertNotIn("home-orbit", page)
        self.assertIn('data-screen="home"', page)

    def test_market_and_messages_mark_the_current_screen(self):
        market = _html("/vendor/search_products", unread=0)
        self.assertIn('data-screen="market"', market)
        self.assertIn('href="/api/vendor/search_products" aria-current="page"', market)
        messages = _html("/api/vendor/messages")
        self.assertIn('data-screen="messages"', messages)
        self.assertIn('href="/api/vendor/messages" aria-current="page"', messages)
        lot = _html("/vendor/lot/340", unread=0)
        self.assertIn('data-screen="market"', lot)

    def test_shop_name_is_escaped(self):
        page = render_shell(
            title="<Shop>",
            body="ok",
            shop="<Shop>",
            logo='https://example.com/x.png" onerror="alert(1)',
            current="/vendor/dashboard",
            unread=0,
            warning="",
            extra_scripts="",
            search='"><script>',
        )
        self.assertNotIn("<Shop>", page)
        self.assertIn("&lt;Shop&gt;", page)
        self.assertNotIn('onerror="alert(1)"', page)
        self.assertNotIn('"><script>', page)


if __name__ == "__main__":
    unittest.main()
