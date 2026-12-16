import { useEffect, useState, useMemo } from "react";
import { getBookableServices, getStylistsForService, availableTimes, updateAppointment } from "../lib/salon.js";
import { fetchStylistsForService, isBackendId } from "../lib/api.js";

export default function RescheduleDialog({ appointment, onClose, onDone }) {
  const service = getBookableServices().find(s => s.id === appointment.serviceId);
  const [date, setDate] = useState(appointment.date);
  const [stylist, setStylist] = useState(appointment.stylist);
  const [time, setTime] = useState(appointment.time);
  const [stylists, setStylists] = useState(() => getStylistsForService(appointment.serviceId));
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    const localFallback = getStylistsForService(appointment.serviceId);
    setStylists(localFallback);
    if (!isBackendId(appointment.serviceId)) return;
    let cancelled = false;
    fetchStylistsForService(appointment.serviceId)
      .then(remote => {
        if (!cancelled && Array.isArray(remote)) setStylists(remote);
      })
      .catch(() => {
        if (!cancelled) setStylists(localFallback);
      });
    return () => { cancelled = true; };
  }, [appointment.serviceId]);

  const times = useMemo(() => {
    return availableTimes({ service, stylist, date, exceptId: appointment.id });
  }, [service, stylist, date, appointment.id]);

  const submit = async () => {
    if (!date || !time || !stylist) return;
    const updated = {
      ...appointment,
      date,
      time,
      stylist,
      status: "booked",
      updatedAt: new Date().toISOString()
    };
    setBusy(true);
    setError("");
    try {
      const ok = await updateAppointment(updated);
      if (ok) onDone();
      else setError("This appointment could not be found. Refresh and try again.");
    } catch (requestError) {
      setError(requestError.message || "Could not reschedule. Please try again.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="dialog">
      <h2>Reschedule Appointment</h2>
      <label>
        Date
        <input type="date" value={date} onChange={e => setDate(e.target.value)} />
      </label>
      <label>
        Stylist
        <select value={stylist} onChange={e => setStylist(e.target.value)}>
          {stylists.length > 0 && <option value="any">Any available</option>}
          {stylists.map(st => (
            <option key={st.id} value={st.name}>{st.name}</option>
          ))}
        </select>
      </label>
      <label>
        Time
        <select value={time} onChange={e => setTime(e.target.value)}>
          {times.map(t => (
            <option key={t} value={t}>{t}</option>
          ))}
        </select>
      </label>
      {error && <p className="form-message is-error" role="alert">{error}</p>}
      <div className="dialog-actions">
        <button onClick={onClose}>Cancel</button>
        <button onClick={submit} disabled={busy}>{busy ? "Saving…" : "Save"}</button>
      </div>
    </div>
  );
}

