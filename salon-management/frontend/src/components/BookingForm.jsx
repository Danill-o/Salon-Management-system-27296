import { useEffect, useMemo, useState } from "react";
import { KEYS } from "../lib/storage.js";
import {
  appointmentQrPayload, commitBooking, formatDate, formatPrice, formatTime, getBookableServices, getSettings,
  getStylistsForService, localDate, slotGrid
} from "../lib/salon.js";
import { fetchAvailability, fetchStylistsForService, isBackendId } from "../lib/api.js";
import { PAYMENT_CHOICES, PHONE_HINT, normalizeRwandaPhone } from "../lib/rwanda.js";
import { useLang } from "../lib/i18n.jsx";
import QrCode from "./QrCode.jsx";
import PaymentCheckout from "./PaymentCheckout.jsx";

function readPending() {
  try { return JSON.parse(sessionStorage.getItem(KEYS.pendingBooking) || "null"); } catch { return null; }
}

export default function BookingForm({ customer, version, bookingRequest, onNeedLogin }) {
  const services = useMemo(getBookableServices, [version]);
  const [form, setForm] = useState(() => {
    const pending = readPending();
    return {
      serviceId: pending?.serviceId || "",
      stylist: pending?.stylist || "",
      date: pending?.date && pending.date >= localDate() ? pending.date : localDate(),
      time: pending?.time || "",
      customerName: pending?.customerName || "",
      customerPhone: pending?.customerPhone || "",
      paymentMethod: PAYMENT_CHOICES.includes(pending?.paymentMethod) && pending.paymentMethod !== "Cash"
        ? pending.paymentMethod
        : "MTN Mobile Money"
    };
  });
  const [message, setMessage] = useState(null);
  const [busy, setBusy] = useState(false);
  const [tick, setTick] = useState(0);
  const [backendTimes, setBackendTimes] = useState(null);
  const [confirmed, setConfirmed] = useState(null);
  const [paymentComplete, setPaymentComplete] = useState(false);
  const { t } = useLang();
  const branches = useMemo(() => getSettings().branches || [], [version]);

  const set = (field, value) => setForm(current => ({ ...current, [field]: value }));

  useEffect(() => {
    if (!customer) return;
    setForm(current => ({
      ...current,
      customerName: current.customerName || customer.name,
      customerPhone: current.customerPhone || customer.phone
    }));
  }, [customer]);

  useEffect(() => {
    if (bookingRequest?.serviceId) setForm(current => ({ ...current, serviceId: bookingRequest.serviceId }));
  }, [bookingRequest]);

  const service = services.find(item => item.id === form.serviceId);
  const [stylists, setStylists] = useState(() => getStylistsForService(form.serviceId));

  useEffect(() => {
    if (!form.serviceId) {
      setStylists([]);
      return;
    }
    const localFallback = getStylistsForService(form.serviceId);
    setStylists(localFallback);
    if (!isBackendId(form.serviceId)) return;
    let cancelled = false;
    fetchStylistsForService(form.serviceId)
      .then(remote => {
        if (!cancelled && Array.isArray(remote)) setStylists(remote);
      })
      .catch(() => {
        if (!cancelled) setStylists(localFallback);
      });
    return () => { cancelled = true; };
  }, [form.serviceId, version]);

  useEffect(() => {
    if (!form.stylist) return;
    if (form.stylist === "any") {
      if (stylists.length === 0) setForm(current => ({ ...current, stylist: "", time: "" }));
      return;
    }
    if (!stylists.some(person => person.name === form.stylist)) {
      setForm(current => ({ ...current, stylist: "", time: "" }));
    }
  }, [stylists, form.stylist]);
  useEffect(() => {
    if (!service?.id || !form.stylist || !form.date || !isBackendId(service.id)) {
      setBackendTimes(null);
      return;
    }
    const targets = (form.stylist === "any"
      ? stylists
      : stylists.filter(person => person.name === form.stylist)
    ).filter(person => isBackendId(person.id));
    if (!targets.length) {
      setBackendTimes(null);
      return;
    }
    let cancelled = false;
    Promise.all(targets.map(person => fetchAvailability(service.id, person.id, form.date)))
      .then(results => {
        if (cancelled) return;
        const union = new Set();
        results.forEach(res => (res?.times || []).forEach(t => union.add(t)));
        setBackendTimes(union);
      })
      .catch(() => {
        if (!cancelled) setBackendTimes(null);
      });
    return () => { cancelled = true; };
  }, [service?.id, form.stylist, form.date, stylists, version, tick]);

  const grid = useMemo(() => {
    if (!service || !form.stylist) return [];
    const baseGrid = slotGrid({ service, stylist: form.stylist, date: form.date });
    if (!backendTimes) return baseGrid;
    return baseGrid.map(slot => (
      slot.status === "available" && !backendTimes.has(slot.time)
        ? { ...slot, status: "booked" }
        : slot
    ));
  }, [service, form.stylist, form.date, backendTimes, version, tick]);
  const times = grid.filter(slot => slot.status === "available").map(slot => slot.time);

  useEffect(() => {
    if (form.time && !times.includes(form.time)) set("time", "");
  }, [grid]);

  const submit = async event => {
    event.preventDefault();
    setMessage(null);
    if (!service || !form.stylist || !form.date || !form.time) {
      setMessage({ error: true, text: "Choose a service, stylist, date and an available time." });
      return;
    }
    const phone = normalizeRwandaPhone(form.customerPhone);
    if (!phone) {
      setMessage({ error: true, text: PHONE_HINT });
      return;
    }
    set("customerPhone", phone);
    try { sessionStorage.setItem(KEYS.pendingBooking, JSON.stringify(form)); }
    catch {
      setMessage({ error: true, text: "Your browser could not keep this booking. Enable session storage and try again." });
      return;
    }
    if (!customer) {
      onNeedLogin();
      return;
    }

    setBusy(true);
    try {
      const result = await commitBooking({ customer, service, draft: { ...form, customerPhone: phone } });
      if (result.status === "unavailable") {
        setTick(value => value + 1);
        setMessage({ error: true, text: "That time is no longer available. Choose another time or stylist." });
      } else if (result.status === "storage-error") {
        setMessage({ error: true, text: "Could not save your booking. Check browser storage settings and try again." });
      } else {
        try { sessionStorage.removeItem(KEYS.pendingBooking); } catch { /* storage disabled */ }
        setConfirmed(result.appointment);
        setPaymentComplete(false);
        setBusy(false);
        return;
      }
    } catch (error) {
      setMessage({ error: true, text: error.message || "The booking could not be saved. Please try again." });
    }
    setBusy(false);
  };

  if (confirmed) {
    return (
      <div className="booking-confirmed">
        <h3>{paymentComplete ? "✅ Appointment Confirmed" : "Appointment reserved — payment required"}</h3>
        <p><strong>{confirmed.customer}</strong> · {confirmed.serviceName}</p>
        <p>{confirmed.stylist} · {formatDate(confirmed.date)} · {formatTime(confirmed.time)}{confirmed.branch ? ` · ${confirmed.branch}` : ""}</p>
        <PaymentCheckout
          appointment={confirmed}
          method={form.paymentMethod}
          phone={form.customerPhone}
          onPaid={payment => setPaymentComplete(payment.appointmentStatus === "confirmed")}
        />
        {paymentComplete && (
          <>
            <QrCode value={appointmentQrPayload(confirmed)} size={180} label="Booking QR code" />
            <p className="form-note">{t("Show this QR code at the salon to check in.")}</p>
          </>
        )}
        <div className="booking-confirmed-actions">
          <a className="btn btn-primary" href="#/account">{t("View my appointments")}</a>
          <button type="button" className="btn btn-outline" onClick={() => { setConfirmed(null); setPaymentComplete(false); set("time", ""); }}>{t("Book another")}</button>
        </div>
      </div>
    );
  }

  const note = !service || !form.stylist
    ? "Choose a service, stylist and date to view available times."
    : times.length
      ? `${times.length} available start times for ${form.stylist === "any" ? "any stylist" : form.stylist}.`
      : "No times match this stylist's schedule. Try another date or stylist.";

  return (
    <form className="booking-form" onSubmit={submit}>
      <div className="field">
        <label htmlFor="booking-service">Service</label>
        <select id="booking-service" required value={form.serviceId} onChange={e => set("serviceId", e.target.value)}>
          <option value="">Select service</option>
          {services.map(item => (
            <option key={item.id} value={item.id}>{item.name} • {formatPrice(item.price)}</option>
          ))}
        </select>
      </div>
      <div className="field">
        <label htmlFor="booking-stylist">Stylist</label>
        <select id="booking-stylist" required value={form.stylist} disabled={!form.serviceId || !stylists.length} onChange={e => set("stylist", e.target.value)}>
          <option value="">{!form.serviceId ? "Choose a service first" : stylists.length ? "Select stylist" : "No stylists assigned to this service"}</option>
          {stylists.length > 0 && <option value="any">Any available stylist</option>}
          {stylists.map(person => <option key={person.id} value={person.name}>{person.name} — {person.specialty}</option>)}
        </select>
      </div>
      <div className="field">
        <label htmlFor="booking-date">Date</label>
        <input id="booking-date" type="date" required min={localDate()} value={form.date} onChange={e => set("date", e.target.value)} />
      </div>
      <div className="field full">
        <label>{t("Time")}</label>
        {grid.length ? (
          <div className="slot-grid" role="listbox" aria-label="Time slots">
            {grid.map(slot => (
              <button
                key={slot.time}
                type="button"
                role="option"
                aria-selected={form.time === slot.time}
                disabled={slot.status !== "available"}
                className={`slot slot-${slot.status}${form.time === slot.time ? " is-selected" : ""}`}
                onClick={() => set("time", slot.time)}
              >
                {formatTime(slot.time)} {slot.status === "available" ? "✅" : slot.status === "booked" ? "❌" : slot.status === "break" ? "☕" : ""}
                {slot.status === "booked" && <small>{t("Booked")}</small>}
                {slot.status === "break" && <small>{t("Break")}</small>}
              </button>
            ))}
          </div>
        ) : <p className="form-note">{t("Select a service, stylist and date first")}</p>}
      </div>
      {branches.length > 0 && (
        <div className="field">
          <label htmlFor="booking-branch">{t("Branch")}</label>
          <select id="booking-branch" value={form.branch || ""} onChange={e => set("branch", e.target.value)}>
            <option value="">{t("Select branch")}</option>
            {branches.map(b => <option key={b} value={b}>{b}</option>)}
          </select>
        </div>
      )}
      <div className="field">
        <label htmlFor="booking-pay">{t("Pay with")}</label>
        <select id="booking-pay" required value={form.paymentMethod} onChange={e => set("paymentMethod", e.target.value)}>
          {PAYMENT_CHOICES.filter(method => method !== "Cash").map(method => <option key={method} value={method}>{method}</option>)}
        </select>
      </div>
      <div className="field full">
        <label htmlFor="booking-notes">{t("Notes / preferences")}</label>
        <input id="booking-notes" maxLength={300} value={form.notes || ""} onChange={e => set("notes", e.target.value)} />
      </div>
      <div className="field">
        <label htmlFor="booking-name">Full name</label>
        <input id="booking-name" required minLength={2} autoComplete="name" value={form.customerName} onChange={e => set("customerName", e.target.value)} />
      </div>
      <div className="field">
        <label htmlFor="booking-phone">Phone</label>
        <input id="booking-phone" required type="tel" minLength={9} placeholder="+250 78X XXX XXX" autoComplete="tel" value={form.customerPhone} onChange={e => set("customerPhone", e.target.value)} />
      </div>
      {service && (
        <div className="full booking-service-preview" style={{
          display: "flex",
          justifyContent: "space-between",
          alignItems: "center",
          padding: "0.85rem 1.2rem",
          background: "var(--bg-subtle)",
          borderRadius: "10px",
          border: "1px solid var(--gold-border)",
          fontSize: "0.9rem"
        }}>
          <div>
            <strong style={{ color: "var(--brand-dark)" }}>{service.name}</strong>
            <span style={{ color: "var(--muted)", marginLeft: "8px" }}>· {service.duration} mins ({service.category || "Salon"})</span>
          </div>
          <strong style={{ color: "var(--brand)", fontSize: "1.05rem" }}>{formatPrice(service.price)}</strong>
        </div>
      )}
      <p className="form-note full">{note}</p>
      {message && <p className={`form-message full${message.error ? " is-error" : ""}`} role="status">{message.text}</p>}
      <div className="full" style={{ marginTop: "0.5rem" }}>
        <button className="btn btn-primary" type="submit" disabled={busy} style={{ width: "100%", justifyContent: "center", padding: "0.85rem 1.6rem" }}>
          {busy ? "Securing your appointment…" : customer ? "Book & Pay Now ↗" : "Sign in to Book & Pay ↗"}
        </button>
        {!customer && <span className="form-note" style={{ display: "block", marginTop: "8px", textAlign: "center" }}> You will be invited to sign in or create an account; your selections are kept.</span>}
      </div>
    </form>
  );
}
