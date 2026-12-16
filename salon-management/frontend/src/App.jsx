import { Suspense, lazy, useCallback, useEffect, useState } from "react";
import { currentCustomer, logoutCustomer } from "./lib/auth.js";
import { KEYS } from "./lib/storage.js";
import { getBookableServices, getSettings } from "./lib/salon.js";
import { seedSampleData } from "./lib/sampleData.js";
import { navigate, scrollToSection, useHashRoute, useStorageVersion } from "./hooks.js";
import Home from "./pages/Home.jsx";
import Account from "./pages/Account.jsx";
import { useLang } from "./lib/i18n.jsx";
import { whatsappLink } from "./lib/rwanda.js";
import { syncBackendData } from "./lib/api.js";

// Ensure comprehensive realistic sample data is seeded for all dashboards
seedSampleData();

const Admin = lazy(() => import("./pages/admin/AdminApp.jsx"));
const Stylist = lazy(() => import("./pages/Stylist.jsx"));

const NAV = [
  ["top", "Home"],
  ["services", "Services"],
  ["stylists", "Our Stylists"],
  ["gallery", "Gallery"],
  ["offers", "Offers"],
  ["reviews", "Reviews"],
  ["contact", "Contact Us"]
];

export default function App() {
  const route = useHashRoute();
  const { lang, setLang, t } = useLang();
  const version = useStorageVersion();
  const [customer, setCustomer] = useState(currentCustomer);
  const [menuOpen, setMenuOpen] = useState(false);
  const [bookingRequest, setBookingRequest] = useState(null);
  const [newsletterEmail, setNewsletterEmail] = useState("");
  const [newsletterMessage, setNewsletterMessage] = useState("");
  const settings = getSettings();
  const onAccount = route.path === "account";

  const [authOpen, setAuthOpen] = useState(false);
  const [backendError, setBackendError] = useState("");

  const connectBackend = useCallback(async () => {
    try {
      await syncBackendData();
      setBackendError("");
    } catch (error) {
      setBackendError(error.message || "Could not load salon data from the backend.");
    }
  }, []);

  useEffect(() => {
    connectBackend();
  }, [connectBackend]);

  const backendNotice = backendError && (
    <div role="alert" style={{ padding: "10px 16px", background: "#fff4e5", color: "#704214", textAlign: "center", fontSize: "0.9rem" }}>
      Backend unavailable; browser data is shown. {backendError}{" "}
      <button type="button" className="link-btn" onClick={connectBackend}>Retry</button>
    </div>
  );

  // Close dropdown when clicking outside
  useEffect(() => {
    if (!authOpen) return;
    const close = e => {
      if (!e.target.closest(".auth-dropdown-wrap")) setAuthOpen(false);
    };
    window.addEventListener("click", close);
    return () => window.removeEventListener("click", close);
  }, [authOpen]);

  const goSection = useCallback(id => {
    setMenuOpen(false);
    setAuthOpen(false);
    if (window.location.hash.replace(/^#\/?/, "").startsWith("account")) navigate("");
    window.setTimeout(() => scrollToSection(id), 60);
  }, []);

  // Preselects service and navigates directly to the integrated Customer Portal booking page
  const startBooking = useCallback(serviceId => {
    const services = getBookableServices();
    const id = services.some(service => service.id === serviceId) ? serviceId : services[0]?.id || "";
    setMenuOpen(false);
    setAuthOpen(false);
    try {
      sessionStorage.setItem(KEYS.pendingBooking, JSON.stringify({ serviceId: id }));
    } catch { /* storage disabled */ }
    setBookingRequest({ serviceId: id, nonce: Date.now() });
    navigate("account");
  }, []);

  const onAuthenticated = useCallback(user => {
    setCustomer(user);
    navigate("account");
  }, []);

  const onLogout = useCallback(() => {
    logoutCustomer();
    setCustomer(null);
  }, []);

  const subscribeToNewsletter = event => {
    event.preventDefault();
    if (!settings.email) {
      setNewsletterMessage("Newsletter sign-up is not configured yet. Please contact the salon.");
      return;
    }
    const subject = encodeURIComponent("Salon newsletter subscription");
    const body = encodeURIComponent(`Please add ${newsletterEmail} to the salon newsletter.`);
    window.location.href = `mailto:${settings.email}?subject=${subject}&body=${body}`;
    setNewsletterMessage("Your email app is ready to send the subscription request.");
  };

  if (route.path === "admin" || route.path === "stylist") {
    return (
      <>
        {backendNotice}
        <Suspense fallback={<p className="route-loading" role="status">Loading…</p>}>
          {route.path === "admin" ? <Admin /> : <Stylist />}
        </Suspense>
      </>
    );
  }

  return (
    <>
      {backendNotice}
      {route.path !== "account" && ( <header className="site-header">
        <div className="container header-row">
          <a className="brand" href="#/" onClick={() => setMenuOpen(false)} aria-label={`${settings.name} home`}>
            <span className="brand-mark">S</span>
            <span className="brand-name">SALON <i>MANAGEMENT</i></span>
          </a>
          <button
            type="button"
            className="menu-btn"
            aria-expanded={menuOpen}
            aria-controls="main-nav"
            aria-label="Toggle navigation menu"
            onClick={() => setMenuOpen(open => !open)}
          >
            <span /><span /><span />
          </button>
          <nav id="main-nav" className={`main-nav${menuOpen ? " is-open" : ""}`} aria-label="Main navigation">
            {NAV.map(([id, label]) => (
              <button key={id} type="button" className="nav-link" onClick={() => goSection(id)}>{t(label)}</button>
            ))}
            <button type="button" className="btn btn-primary" onClick={() => startBooking()}>{t("BOOK APPOINTMENT")} ↗</button>
            <div className="auth-dropdown-wrap" style={{ position: "relative" }}>
              <button
                type="button"
                className={`btn btn-outline${onAccount ? " is-active" : ""}`}
                aria-expanded={authOpen}
                onClick={() => setAuthOpen(open => !open)}
              >
                <span>{customer?.name ? customer.name.split(" ")[0] : (customer ? t("My Account") : t("LOGIN / ACCOUNT"))}</span> <span style={{ fontSize: "0.75rem", opacity: 0.8 }}>▾</span>
              </button>
              {authOpen && (
                <div className="auth-dropdown-menu" style={{
                  position: "absolute",
                  top: "calc(100% + 8px)",
                  right: 0,
                  minWidth: "220px",
                  background: "#ffffff",
                  border: "1px solid var(--line-strong)",
                  borderRadius: "14px",
                  boxShadow: "var(--shadow-lg)",
                  padding: "0.5rem",
                  zIndex: 100,
                  display: "grid",
                  gap: "4px"
                }}>
                  <a
                    href="#/account"
                    className="auth-dropdown-item"
                    onClick={() => { setAuthOpen(false); setMenuOpen(false); }}
                    style={{
                      display: "flex",
                      alignItems: "center",
                      gap: "10px",
                      padding: "0.6rem 0.8rem",
                      borderRadius: "8px",
                      color: "var(--brand-dark)",
                      fontSize: "0.86rem",
                      fontWeight: 600,
                      textDecoration: "none"
                    }}
                  >
                    <span>👤</span> {customer ? "My Account" : "Customer Login / Register"}
                  </a>
                  <a
                    href="#/stylist"
                    className="auth-dropdown-item"
                    onClick={() => { setAuthOpen(false); setMenuOpen(false); }}
                    style={{
                      display: "flex",
                      alignItems: "center",
                      gap: "10px",
                      padding: "0.6rem 0.8rem",
                      borderRadius: "8px",
                      color: "var(--brand-dark)",
                      fontSize: "0.86rem",
                      fontWeight: 600,
                      textDecoration: "none"
                    }}
                  >
                    <span>✂️</span> Staff Portal
                  </a>
                  <a
                    href="#/admin"
                    className="auth-dropdown-item"
                    onClick={() => { setAuthOpen(false); setMenuOpen(false); }}
                    style={{
                      display: "flex",
                      alignItems: "center",
                      gap: "10px",
                      padding: "0.6rem 0.8rem",
                      borderRadius: "8px",
                      color: "var(--brand-dark)",
                      fontSize: "0.86rem",
                      fontWeight: 600,
                      textDecoration: "none"
                    }}
                  >
                    <span>⚙️</span> Admin Workspace
                  </a>
                  {customer && (
                    <button
                      type="button"
                      onClick={() => { onLogout(); setAuthOpen(false); }}
                      style={{
                        display: "flex",
                        alignItems: "center",
                        gap: "10px",
                        padding: "0.6rem 0.8rem",
                        borderRadius: "8px",
                        color: "#a3342a",
                        fontSize: "0.86rem",
                        fontWeight: 600,
                        background: "none",
                        border: 0,
                        cursor: "pointer",
                        width: "100%",
                        textAlign: "left"
                      }}
                    >
                      <span>🚪</span> Sign Out
                    </button>
                  )}
                </div>
              )}
            </div>
          </nav>
        </div>
      </header> )}

      <main>
        {onAccount ? (
          <Account
            customer={customer}
            version={version}
            onAuthenticated={onAuthenticated}
            onCustomerChange={setCustomer}
            onLogout={onLogout}
            onBook={startBooking}
            initialServiceId={bookingRequest?.serviceId}
          />
        ) : (
          <Home
            customer={customer}
            version={version}
            bookingRequest={bookingRequest}
            onBook={startBooking}
            onNeedLogin={() => navigate("account")}
          />
        )}
      </main>

      {!(route.path === "account" && customer) && (
        <footer className="site-footer">
          <div className="footer-photo-band" aria-hidden="true" />
          <div className="container footer-main">
            <section className="footer-about" aria-label="About Salon Management">
              <a className="footer-brand" href="#/" onClick={() => goSection("top")} aria-label={`${settings.name} home`}>
                <span className="footer-brand-mark">S</span>
                <span className="footer-brand-copy">
                  <strong>{settings.name}</strong>
                  <small>BEAUTY · STYLE · CONFIDENCE</small>
                </span>
              </a>
              <h2>Book. Manage. Feel beautiful.</h2>
              <p>Your complete salon experience, with thoughtful care and talented beauty professionals in Kigali.</p>
              <div className="footer-socials" aria-label="Contact us">
                {whatsappLink(settings.whatsapp || settings.phone) && (
                  <a href={whatsappLink(settings.whatsapp || settings.phone, "Hello! I would like to know more about the salon.")} aria-label="WhatsApp the salon" target="_blank" rel="noopener noreferrer">WA</a>
                )}
                {settings.email && <a href={`mailto:${settings.email}`} aria-label="Email the salon">@</a>}
              </div>
            </section>

            <nav className="footer-column" aria-label="Quick links">
              <h3><span aria-hidden="true">✂</span> Quick Links</h3>
              <button type="button" onClick={() => goSection("top")}>Home</button>
              <button type="button" onClick={() => startBooking()}>Book an Appointment</button>
              <button type="button" onClick={() => goSection("services")}>Our Services</button>
              <button type="button" onClick={() => goSection("about")}>About Us</button>
              <button type="button" onClick={() => goSection("contact")}>Contact Us</button>
            </nav>

            <nav className="footer-column" aria-label="Support">
              <h3><span aria-hidden="true">◉</span> Support</h3>
              <button type="button" onClick={() => goSection("faq")}>Help &amp; FAQs</button>
              <a href="#/stylist">{t("Staff Portal")}</a>
              <a href="#/admin">{t("Admin Workspace")}</a>
              {settings.email && <a href={`mailto:${settings.email}?subject=Salon%20support`}>Contact Support</a>}
            </nav>

            <section className="footer-contact" aria-label="Contact and newsletter">
              <h3><span aria-hidden="true">✉</span> Contact Us</h3>
              <p><span aria-hidden="true">⌖</span> Kigali, Rwanda</p>
              {settings.email && <a href={`mailto:${settings.email}`}><span aria-hidden="true">✉</span> {settings.email}</a>}
              {settings.phone && <a href={`tel:${settings.phone.replace(/\s+/g, "")}`}><span aria-hidden="true">☎</span> {settings.phone}</a>}
              <h4>Stay in the loop</h4>
              <form className="footer-newsletter" onSubmit={subscribeToNewsletter}>
                <label className="visually-hidden" htmlFor="footer-newsletter-email">Your email address</label>
                <input
                  id="footer-newsletter-email"
                  type="email"
                  placeholder="Your email address"
                  value={newsletterEmail}
                  onChange={event => { setNewsletterEmail(event.target.value); setNewsletterMessage(""); }}
                  required
                />
                <button type="submit" aria-label="Subscribe to salon updates">→</button>
              </form>
              {newsletterMessage && <p className="footer-newsletter-message" role="status">{newsletterMessage}</p>}
            </section>
          </div>
          <div className="container footer-bottom">
            <span>© {new Date().getFullYear()} {settings.name}. {t("All rights reserved.")}</span>
          </div>
        </footer>
      )}
    </>
  );
}
