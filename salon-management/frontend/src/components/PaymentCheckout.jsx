import { useCallback, useEffect, useRef, useState } from "react";
import { beginPayment, cacheAppointment, cachePayment, getPaymentMode, getPaymentStatus } from "../lib/api.js";
import { formatPrice } from "../lib/salon.js";

export default function PaymentCheckout({ appointment, method, phone, amount = appointment.servicePrice, autoStart = true, onPaid }) {
  const [payment, setPayment] = useState(null);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [demoMode, setDemoMode] = useState(null);
  const [modeError, setModeError] = useState("");
  const onPaidRef = useRef(onPaid);
  const appointmentRef = useRef(appointment);
  onPaidRef.current = onPaid;
  appointmentRef.current = appointment;

  const acceptStatus = useCallback(latest => {
    setPayment(current => ({ ...current, ...latest }));
    if (latest.status === "SUCCESSFUL") {
      cachePayment(latest);
      const currentAppointment = appointmentRef.current;
      cacheAppointment({ ...currentAppointment, status: latest.appointmentStatus }, currentAppointment.localCustomerId);
      onPaidRef.current?.(latest);
    }
  }, []);

  const start = useCallback(async () => {
    setError("");
    setBusy(true);
    try {
      const started = await beginPayment({ appointmentId: appointment.id, method, phone });
      setPayment(started);
      if (started.status === "SUCCESSFUL" || started.status === "DEMO_SUCCESSFUL") acceptStatus(started);
    } catch (requestError) {
      setError(requestError.message || "Could not start the mobile-money payment.");
    } finally {
      setBusy(false);
    }
  }, [acceptStatus, appointment.id, method, phone]);

  useEffect(() => {
    let cancelled = false;
    getPaymentMode().then(mode => {
      if (!cancelled) setDemoMode(Boolean(mode.demo));
    }).catch(requestError => {
      if (!cancelled) setModeError(requestError.message || "Could not check the payment mode.");
    });
    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    if (autoStart && demoMode === false) start();
  }, [autoStart, demoMode, start]);

  useEffect(() => {
    if (!payment?.id || !payment.accessToken || payment.status !== "PENDING") return undefined;
    let cancelled = false;
    let timer;
    let checks = 0;
    const poll = () => {
      if (checks >= 30 || cancelled) return;
      timer = setTimeout(async () => {
        checks += 1;
        try {
          const latest = await getPaymentStatus(payment.id, payment.accessToken);
          if (cancelled) return;
          acceptStatus(latest);
          if (latest.status === "PENDING") poll();
        } catch (requestError) {
          if (cancelled) return;
          setError(requestError.message || "Payment status could not be checked. Retrying shortly.");
          poll();
        }
      }, 4000);
    };
    poll();
    return () => {
      cancelled = true;
      clearTimeout(timer);
    };
  }, [acceptStatus, payment?.accessToken, payment?.id, payment?.status]);

  const checkNow = async () => {
    if (!payment?.id || !payment.accessToken) return;
    setError("");
    setBusy(true);
    try {
      acceptStatus(await getPaymentStatus(payment.id, payment.accessToken));
    } catch (requestError) {
      setError(requestError.message || "Payment status could not be checked.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <section className="payment-checkout" aria-live="polite">
      {payment?.status === "DEMO_SUCCESSFUL" ? (
        <p className="form-message" role="status">
          🧪 Demo payment completed. No real money was charged, and this simulation does not confirm the appointment or count as revenue.
        </p>
      ) : payment?.status === "SUCCESSFUL" ? (
        <p className="form-message" role="status">
          ✅ Payment received and verified.
          {payment.appointmentStatus === "confirmed"
            ? " Your booking is confirmed."
            : ` Appointment status: ${payment.appointmentStatus}. Contact the salon if you need help.`}
        </p>
      ) : payment?.status === "PENDING" ? (
        <>
          <p className="form-message" role="status">
            📲 Approve the {method} payment request on {phone}. The system will mark it paid automatically after provider confirmation.
          </p>
          <p className="form-note">Amount: {formatPrice(payment.amount)} · Status: Waiting for payment</p>
          <button type="button" className="btn btn-outline" onClick={checkNow} disabled={busy}>
            {busy ? "Checking…" : "Check payment status"}
          </button>
        </>
      ) : (
        <>
          {demoMode === true && (
            <p className="form-note" role="status">
              Demo mode is active. No provider request will be sent, no real money will be charged, and the simulation will not confirm this appointment.
            </p>
          )}
          {modeError && <p className="form-message is-error" role="alert">{modeError}</p>}
          {payment?.status === "FAILED" && (
            <p className="form-message is-error" role="alert">{payment.message || "Payment was not completed. You can try again."}</p>
          )}
          {error && <p className="form-message is-error" role="alert">{error}</p>}
          <button type="button" className="btn btn-primary" onClick={start} disabled={busy || demoMode === null || Boolean(modeError)}>
            {busy
              ? "Starting payment…"
              : demoMode === null
                ? "Checking payment mode…"
              : demoMode === true
                ? "Simulate demo payment"
                : `Pay ${formatPrice(amount)} with ${method}`}
          </button>
        </>
      )}
      {payment?.status === "PENDING" && error && <p className="form-message is-error" role="alert">{error}</p>}
      {payment?.status === "PENDING" && <p className="form-note">If the request is still pending after two minutes, check again. Do not retry while a request is pending.</p>}
    </section>
  );
}
