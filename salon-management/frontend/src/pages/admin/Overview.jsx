import { useEffect, useMemo, useRef, useState } from "react";
import { Chart, registerables } from "chart.js";
import { localDate } from "../../lib/salon.js";
import { customerCount, paymentDay, sumBy } from "../../lib/adminData.js";
import { Empty, PageHeading, money, shortDate, shortTime, useAdmin } from "./ui.jsx";

Chart.register(...registerables);

const COLORS = {
  primary: "#c56d58",
  primaryLight: "rgba(197, 109, 88, 0.13)",
  green: "#5da985",
  yellow: "#e9bc57",
  red: "#e27668",
  purple: "#8873ce",
  blue: "#5598cc",
  gold: "#d5a74e"
};
const METHOD_COLORS = [COLORS.purple, COLORS.blue, COLORS.green, COLORS.yellow, COLORS.primary, "#a2aab5"];
const FONT = { family: "'DM Sans', sans-serif", size: 10 };

function ChartCanvas({ type, data, label, cutout }) {
  const canvas = useRef(null);
  useEffect(() => {
    const chart = new Chart(canvas.current, {
      type,
      data,
      options: {
        maintainAspectRatio: false,
        responsive: true,
        cutout,
        plugins: {
          legend: { display: false, labels: { font: FONT, color: "#65756e" } },
          tooltip: { titleFont: FONT, bodyFont: FONT }
        },
        scales: type === "doughnut" ? {} : {
          y: {
            beginAtZero: true,
            ticks: { font: FONT, color: "#a6aca1", callback: value => Number(value).toLocaleString("en-RW") },
            grid: { color: "#eff0eb" }
          },
          x: { ticks: { font: FONT, color: "#a6aca1" }, grid: { display: false } }
        }
      }
    });
    return () => chart.destroy();
  }, [type, JSON.stringify(data), cutout]);
  return <div className={`chart-box ${type === "doughnut" ? "donut-chart-box" : "revenue-chart-box"}`}><canvas ref={canvas} role="img" aria-label={label} /></div>;
}

function PeriodChange({ current, previous }) {
  if (!previous) return <span className="overview-change is-neutral">No prior data</span>;
  const change = ((current - previous) / previous) * 100;
  const positive = change >= 0;
  return (
    <span className={`overview-change${positive ? " is-positive" : " is-negative"}`}>
      <span aria-hidden="true">{positive ? "↑" : "↓"}</span> {Math.abs(change).toFixed(1)}%
    </span>
  );
}

const dateFrom = (date, offset) => {
  const next = new Date(`${date}T12:00:00`);
  next.setDate(next.getDate() + offset);
  return localDate(next);
};

function getServiceName(item, services) {
  return item.serviceName || services.find(service => service.id === item.serviceId)?.name || "Salon service";
}

export default function Overview() {
  const {
    appointments, payments, expenses, products, staff, services, accounts, adminCustomers, settings, goTo
  } = useAdmin();
  const [rangeDays, setRangeDays] = useState(7);
  const today = localDate();
  const startDate = dateFrom(today, 1 - rangeDays);
  const previousEnd = dateFrom(startDate, -1);
  const previousStart = dateFrom(previousEnd, 1 - rangeDays);
  const dates = useMemo(
    () => Array.from({ length: rangeDays }, (_, index) => dateFrom(startDate, index)),
    [rangeDays, startDate]
  );
  const rangeLabel = `Last ${rangeDays} days`;

  const rangePayments = payments.filter(payment => paymentDay(payment) >= startDate && paymentDay(payment) <= today);
  const previousPayments = payments.filter(payment => paymentDay(payment) >= previousStart && paymentDay(payment) <= previousEnd);
  const rangeAppointments = appointments.filter(item => item.date >= startDate && item.date <= today);
  const revenue = sumBy(rangePayments, payment => payment.amount);
  const previousRevenue = sumBy(previousPayments, payment => payment.amount);
  const sales = new Set(rangePayments.map(payment => payment.appointmentId || payment.id)).size;
  const previousSales = new Set(previousPayments.map(payment => payment.appointmentId || payment.id)).size;
  const averageOrder = sales ? Math.round(revenue / sales) : 0;
  const previousAverageOrder = previousSales ? Math.round(previousRevenue / previousSales) : 0;
  const clients = customerCount(appointments, accounts, adminCustomers);
  const lowStock = products.filter(product => Number(product.quantity) <= Number(product.reorderLevel));
  const rangeExpenses = expenses.filter(item => item.date >= startDate && item.date <= today);
  const expenseTotal = sumBy(rangeExpenses, item => item.amount);
  const completedAppointments = rangeAppointments.filter(item => item.status === "completed");
  const todayAppointments = appointments.filter(item => item.date === today);
  const serviceName = item => getServiceName(item, services);
  const appointmentById = new Map(appointments.map(item => [item.id, item]));
  const paymentRevenueByService = new Map();
  rangePayments.forEach(payment => {
    const appointment = appointmentById.get(payment.appointmentId);
    const name = payment.serviceName || (appointment && serviceName(appointment)) || "Salon service";
    paymentRevenueByService.set(name, (paymentRevenueByService.get(name) || 0) + Number(payment.amount || 0));
  });

  const popularServices = [...completedAppointments.reduce((map, item) => {
    const name = serviceName(item);
    const row = map.get(name) || { name, count: 0 };
    row.count += 1;
    map.set(name, row);
    return map;
  }, new Map()).values()]
    .sort((a, b) => b.count - a.count)
    .slice(0, 5);

  const recentSales = [...rangePayments]
    .sort((a, b) => String(b.createdAt || paymentDay(b)).localeCompare(String(a.createdAt || paymentDay(a))))
    .slice(0, 5);
  const paymentMethods = [...rangePayments.reduce((map, payment) => {
    const method = payment.method || "Other";
    map.set(method, (map.get(method) || 0) + Number(payment.amount || 0));
    return map;
  }, new Map()).entries()].sort((a, b) => b[1] - a[1]);
  const visiblePaymentMethods = paymentMethods.length > 4
    ? [...paymentMethods.slice(0, 3), ["Other", sumBy(paymentMethods.slice(3), ([, amount]) => amount)]]
    : paymentMethods;
  const methodTotal = sumBy(paymentMethods, ([, amount]) => amount);

  const todayStatus = [
    { label: "Completed", value: todayAppointments.filter(item => item.status === "completed").length, color: COLORS.green },
    { label: "Scheduled", value: todayAppointments.filter(item => ["booked", "confirmed", "in-progress"].includes(item.status)).length, color: COLORS.yellow },
    { label: "Cancelled", value: todayAppointments.filter(item => item.status === "cancelled").length, color: COLORS.red }
  ];
  const todayStatusTotal = sumBy(todayStatus, status => status.value);
  const revenueSeries = dates.map(date => sumBy(rangePayments.filter(payment => paymentDay(payment) === date), payment => payment.amount));
  const teamPerformance = staff.map(person => {
    const finished = completedAppointments.filter(item => item.stylist === person.name);
    const appointmentIds = new Set(finished.map(item => item.id));
    const collected = sumBy(rangePayments.filter(payment => appointmentIds.has(payment.appointmentId)), payment => payment.amount);
    return { ...person, completed: finished.length, revenue: collected };
  });

  const kpis = [
    {
      label: "Total revenue",
      value: money(revenue),
      icon: "↗",
      tone: "coral",
      change: <PeriodChange current={revenue} previous={previousRevenue} />,
      note: `vs previous ${rangeDays} days`
    },
    {
      label: "Total sales",
      value: sales.toLocaleString("en-RW"),
      icon: "▣",
      tone: "green",
      change: <PeriodChange current={sales} previous={previousSales} />,
      note: "Paid appointments"
    },
    {
      label: "Total clients",
      value: clients.toLocaleString("en-RW"),
      icon: "♧",
      tone: "blue",
      change: null,
      note: "Registered and appointment clients"
    },
    {
      label: "Avg. order value",
      value: money(averageOrder),
      icon: "R",
      tone: "gold",
      change: <PeriodChange current={averageOrder} previous={previousAverageOrder} />,
      note: "Per paid appointment"
    }
  ];

  return (
    <div className="admin-overview">
      <header className="overview-welcome">
        <div>
          <p className="overview-greeting">Welcome back 👋</p>
          <h1>{settings.name}</h1>
          <p className="overview-subtitle">Here&apos;s what&apos;s happening at your salon today.</p>
        </div>
        <div className="overview-toolbar">
          <label className="overview-range">
            <select aria-label="Dashboard date range" value={rangeDays} onChange={event => setRangeDays(Number(event.target.value))}>
              <option value={7}>Last 7 days</option>
              <option value={30}>Last 30 days</option>
            </select>
          </label>
          <span className="overview-date-badge">{new Date(`${today}T12:00:00`).toLocaleDateString("en-RW", { weekday: "short", month: "short", day: "numeric", year: "numeric" })}</span>
          <button type="button" className="overview-notifications" aria-label="View notifications" onClick={() => goTo("notifications")}>
            🔔
          </button>
        </div>
      </header>

      <section className="overview-kpis" aria-label="Salon performance summary">
        {kpis.map(item => (
          <article className="overview-kpi" key={item.label}>
            <div className="overview-kpi-heading">
              <span>{item.label}</span>
              {item.change}
            </div>
            <strong>{item.value}</strong>
            <div className="overview-kpi-footer">
              <span>{item.note}</span>
              <span className={`overview-kpi-icon ${item.tone}`} aria-hidden="true">{item.icon}</span>
            </div>
          </article>
        ))}
      </section>

      <div className="overview-main-grid">
        <section className="panel overview-panel overview-revenue">
          <div className="overview-panel-head">
            <div><h2>Revenue overview</h2><p>{rangeLabel} · {money(revenue)} received</p></div>
            <button type="button" className="link-btn" onClick={() => goTo("analytics")}>View analytics ↗</button>
          </div>
          <ChartCanvas
            label={`Daily revenue for the ${rangeDays}-day reporting period`}
            type="line"
            data={{
              labels: dates.map(date => new Date(`${date}T12:00:00`).toLocaleDateString("en-RW", { day: "numeric", month: "short" })),
              datasets: [{
                label: "Revenue (RWF)",
                data: revenueSeries,
                borderColor: COLORS.primary,
                backgroundColor: COLORS.primaryLight,
                fill: true,
                tension: 0.38,
                pointRadius: 3,
                pointHoverRadius: 5,
                pointBackgroundColor: "#fff",
                pointBorderColor: COLORS.primary,
                pointBorderWidth: 2
              }]
            }}
          />
        </section>

        <section className="panel overview-panel overview-today">
          <div className="overview-panel-head">
            <div><h2>Today&apos;s summary</h2><p>{todayStatusTotal} appointments</p></div>
            <button type="button" className="link-btn" onClick={() => goTo("appointments")}>Bookings ↗</button>
          </div>
          {todayStatusTotal ? (
            <div className="overview-donut-layout">
              <div className="overview-donut-wrap">
                <ChartCanvas
                  label="Today's appointments by status"
                  type="doughnut"
                  cutout="72%"
                  data={{
                    labels: todayStatus.map(status => status.label),
                    datasets: [{ data: todayStatus.map(status => status.value), backgroundColor: todayStatus.map(status => status.color), borderWidth: 0, hoverOffset: 4 }]
                  }}
                />
                <div className="overview-donut-center"><strong>{todayStatusTotal}</strong><span>Bookings</span></div>
              </div>
              <div className="overview-legend">
                {todayStatus.map(status => (
                  <div className="overview-legend-row" key={status.label}>
                    <span className="overview-legend-label"><i style={{ backgroundColor: status.color }} />{status.label}</span>
                    <strong>{status.value}</strong>
                    <small>{todayStatusTotal ? Math.round((status.value / todayStatusTotal) * 100) : 0}%</small>
                  </div>
                ))}
              </div>
            </div>
          ) : <Empty>No appointments scheduled today.</Empty>}
        </section>
      </div>

      <div className="overview-bottom-grid">
        <section className="panel overview-panel">
          <div className="overview-panel-head">
            <h2>Top services</h2>
            <button type="button" className="link-btn" onClick={() => goTo("services")}>View all ↗</button>
          </div>
          {popularServices.length ? (
            <div className="overview-service-list">
              {popularServices.map((item, index) => (
                <div className="overview-service-row" key={item.name}>
                  <span className="overview-rank">{index + 1}</span>
                  <span className={`overview-service-icon service-${index % 5}`} aria-hidden="true">✦</span>
                  <strong>{item.name}</strong>
                  <span>{item.count}</span>
                  <b>{money(paymentRevenueByService.get(item.name) || 0)}</b>
                </div>
              ))}
            </div>
          ) : <Empty>No completed services in this period.</Empty>}
        </section>

        <section className="panel overview-panel">
          <div className="overview-panel-head">
            <h2>Recent sales</h2>
            <button type="button" className="link-btn" onClick={() => goTo("payments")}>View all ↗</button>
          </div>
          {recentSales.length ? (
            <div className="overview-sales-list">
              {recentSales.map((payment, index) => {
                const appointment = appointmentById.get(payment.appointmentId);
                const name = payment.customerName || appointment?.customer || "Customer";
                return (
                  <div className="overview-sale-row" key={payment.id || index}>
                    <span className={`overview-sale-avatar avatar-${index % 5}`}>{name.trim().charAt(0).toUpperCase()}</span>
                    <div className="overview-sale-customer"><strong>{name}</strong><small>{payment.serviceName || (appointment && serviceName(appointment)) || "Salon service"}</small></div>
                    <div className="overview-sale-amount"><strong>{money(payment.amount)}</strong><small>{shortTime(String(payment.createdAt || "").slice(11, 16))}</small></div>
                  </div>
                );
              })}
            </div>
          ) : <Empty>No payments recorded in this period.</Empty>}
        </section>

        <section className="panel overview-panel">
          <div className="overview-panel-head">
            <div><h2>Payment methods</h2><p>{rangeLabel}</p></div>
            <button type="button" className="link-btn" onClick={() => goTo("payments")}>View all ↗</button>
          </div>
          {paymentMethods.length ? (
            <div className="overview-method-layout">
              <div className="overview-method-donut">
                <ChartCanvas
                  label="Revenue by payment method"
                  type="doughnut"
                  cutout="74%"
                  data={{
                    labels: paymentMethods.map(([method]) => method),
                    datasets: [{
                      data: paymentMethods.map(([, amount]) => amount),
                      backgroundColor: paymentMethods.map((_, index) => METHOD_COLORS[index % METHOD_COLORS.length]),
                      borderWidth: 0,
                      hoverOffset: 4
                    }]
                  }}
                />
                <div className="overview-method-center"><strong>{money(methodTotal)}</strong><span>Total</span></div>
              </div>
              <div className="overview-method-list">
                {visiblePaymentMethods.map(([method, amount], index) => (
                  <div className="overview-method-row" key={method}>
                    <span><i style={{ backgroundColor: METHOD_COLORS[index % METHOD_COLORS.length] }} />{method}</span>
                    <strong>{money(amount)}</strong>
                    <small>{methodTotal ? `${((amount / methodTotal) * 100).toFixed(0)}%` : "0%"}</small>
                  </div>
                ))}
              </div>
            </div>
          ) : <Empty>No payments recorded in this period.</Empty>}
        </section>
      </div>

      <section className="panel overview-panel overview-team">
        <div className="overview-panel-head">
          <div><h2>Team overview</h2><p>Completed services and received payments · {rangeLabel.toLowerCase()}</p></div>
          <button type="button" className="link-btn" onClick={() => goTo("staff")}>Manage team ↗</button>
        </div>
        {teamPerformance.length ? (
          <div className="overview-team-grid">
            {teamPerformance.map((person, index) => (
              <article className="overview-team-card" key={person.id || person.name}>
                <div className={`overview-team-avatar team-${index % 4}`}>{person.name.charAt(0).toUpperCase()}</div>
                <div className="overview-team-info"><strong>{person.name}</strong><small>{person.specialty || "Salon professional"}</small></div>
                <div className="overview-team-stat"><strong>{person.completed}</strong><small>completed</small></div>
                <div className="overview-team-stat"><strong>{money(person.revenue)}</strong><small>received</small></div>
              </article>
            ))}
          </div>
        ) : <Empty>No employees added yet.</Empty>}
      </section>

      <div className="overview-footer-shortcuts">
        <span>{rangeAppointments.length} bookings in this period</span>
        <span>{money(expenseTotal)} expenses in this period</span>
        <button type="button" onClick={() => goTo("inventory")}>{lowStock.length} low-stock products · Review inventory</button>
        <span>{shortDate(startDate)} — {shortDate(today)}</span>
      </div>
    </div>
  );
}
