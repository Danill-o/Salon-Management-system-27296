import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { Empty, PageHeading, Pill, money, useAdmin } from "./ui.jsx";
import {
  assignServicesToStaff,
  fetchStaffAssignments,
  isBackendId,
  removeStaffService,
  replaceStaffServices
} from "../../lib/api.js";

export default function StaffServiceAssignments() {
  const { staff, setStaff, services, showToast } = useAdmin();
  const [assignments, setAssignments] = useState([]);
  const [selectedStaffId, setSelectedStaffId] = useState("");
  const [checkedServiceIds, setCheckedServiceIds] = useState([]);
  const [searchQuery, setSearchQuery] = useState("");
  const [serviceFilter, setServiceFilter] = useState("all");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [feedback, setFeedback] = useState({ type: "", text: "" });
  const fallbackRef = useRef({ staff, services });
  fallbackRef.current = { staff, services };

  const syncContextStaff = useCallback(updatedRecords => {
    const byId = new Map(updatedRecords.map(item => [item.staffId, item.services.map(service => service.id)]));
    setStaff(current => current.map(person => (
      byId.has(person.id)
        ? { ...person, assignedServices: byId.get(person.id) }
        : person
    )));
  }, [setStaff]);

  const loadAssignments = useCallback(async () => {
    setLoading(true);
    try {
      const data = await fetchStaffAssignments();
      setAssignments(data);
      syncContextStaff(data);
      setSelectedStaffId(current => (
        current && data.some(item => item.staffId === current) ? current : data[0]?.staffId || ""
      ));
    } catch (error) {
      // Fallback to cached staff/services metadata if backend is unreachable
      const { staff: cachedStaff, services: cachedServices } = fallbackRef.current;
      const fallback = cachedStaff.map(person => ({
        staffId: person.id,
        staffName: person.name,
        specialty: person.specialty || "",
        phone: person.phone || "",
        avatar: person.avatar || "",
        rating: person.rating ?? 4.8,
        active: person.active !== false,
        accountEmail: person.accountEmail || "",
        services: (Array.isArray(person.assignedServices) ? person.assignedServices : [])
          .map(serviceId => cachedServices.find(item => item.id === serviceId))
          .filter(Boolean)
          .map(service => ({
            id: service.id,
            name: service.name,
            category: service.category,
            price: service.price,
            duration: service.duration,
            description: service.description,
            image: service.image,
            available: service.available !== false,
            assignedAt: null
          }))
      }));
      setAssignments(fallback);
      setSelectedStaffId(current => (
        current && fallback.some(item => item.staffId === current) ? current : fallback[0]?.staffId || ""
      ));
      setFeedback({ type: "error", text: error.message || "Could not load live assignments from the server." });
    } finally {
      setLoading(false);
    }
  }, [syncContextStaff]);

  useEffect(() => {
    loadAssignments();
  }, [loadAssignments]);

  const selectedStaff = useMemo(
    () => assignments.find(item => item.staffId === selectedStaffId) || null,
    [assignments, selectedStaffId]
  );

  useEffect(() => {
    if (!selectedStaff) {
      setCheckedServiceIds([]);
      return;
    }
    setCheckedServiceIds(selectedStaff.services.map(service => service.id));
  }, [selectedStaff]);

  const filteredStaff = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return assignments.filter(person => {
      const matchesName = !q
        || person.staffName.toLowerCase().includes(q)
        || String(person.specialty || "").toLowerCase().includes(q)
        || String(person.accountEmail || "").toLowerCase().includes(q);
      const matchesService = serviceFilter === "all"
        ? true
        : serviceFilter === "unassigned"
          ? person.services.length === 0
          : person.services.some(service => service.id === serviceFilter);
      return matchesName && matchesService;
    });
  }, [assignments, searchQuery, serviceFilter]);

  const assignedSet = useMemo(
    () => new Set((selectedStaff?.services || []).map(service => service.id)),
    [selectedStaff]
  );

  const newlyCheckedIds = useMemo(
    () => checkedServiceIds.filter(id => !assignedSet.has(id)),
    [checkedServiceIds, assignedSet]
  );

  const applyServerUpdate = updatedRecord => {
    const nextList = assignments.map(item => (
      item.staffId === updatedRecord.staffId ? updatedRecord : item
    ));
    setAssignments(nextList);
    syncContextStaff(nextList);
  };

  const toggleChecked = serviceId => {
    setCheckedServiceIds(current => (
      current.includes(serviceId)
        ? current.filter(id => id !== serviceId)
        : [...current, serviceId]
    ));
  };

  const handleAssignNew = async () => {
    if (!selectedStaff) return;
    if (!newlyCheckedIds.length) {
      setFeedback({ type: "error", text: "Select at least one unassigned service to add." });
      return;
    }
    if (!isBackendId(selectedStaff.staffId)) {
      setFeedback({ type: "error", text: "This stylist must be saved on the backend before assigning services." });
      return;
    }
    setSaving(true);
    setFeedback({ type: "", text: "" });
    try {
      const updated = await assignServicesToStaff(selectedStaff.staffId, newlyCheckedIds);
      applyServerUpdate(updated);
      const msg = `Assigned ${newlyCheckedIds.length} service${newlyCheckedIds.length === 1 ? "" : "s"} to ${selectedStaff.staffName}.`;
      setFeedback({ type: "success", text: msg });
      showToast(msg);
    } catch (error) {
      setFeedback({ type: "error", text: error.message || "Could not assign selected services." });
    } finally {
      setSaving(false);
    }
  };

  const handleReplaceAll = async () => {
    if (!selectedStaff) return;
    if (!isBackendId(selectedStaff.staffId)) {
      setFeedback({ type: "error", text: "This stylist must be saved on the backend before updating assignments." });
      return;
    }
    setSaving(true);
    setFeedback({ type: "", text: "" });
    try {
      const updated = await replaceStaffServices(selectedStaff.staffId, checkedServiceIds);
      applyServerUpdate(updated);
      const msg = checkedServiceIds.length
        ? `Updated ${selectedStaff.staffName}'s assigned services (${checkedServiceIds.length}).`
        : `Cleared all service assignments for ${selectedStaff.staffName}.`;
      setFeedback({ type: "success", text: msg });
      showToast(msg);
    } catch (error) {
      setFeedback({ type: "error", text: error.message || "Could not update service assignments." });
    } finally {
      setSaving(false);
    }
  };

  const handleQuickAssignSingle = async serviceId => {
    if (!selectedStaff) return;
    if (!isBackendId(selectedStaff.staffId)) {
      setFeedback({ type: "error", text: "This stylist must be saved on the backend before assigning services." });
      return;
    }
    setSaving(true);
    setFeedback({ type: "", text: "" });
    try {
      const updated = await assignServicesToStaff(selectedStaff.staffId, [serviceId]);
      applyServerUpdate(updated);
      const svcName = services.find(item => item.id === serviceId)?.name || "Service";
      const msg = `Assigned ${svcName} to ${selectedStaff.staffName}.`;
      setFeedback({ type: "success", text: msg });
      showToast(msg);
    } catch (error) {
      setFeedback({ type: "error", text: error.message || "Could not assign service." });
    } finally {
      setSaving(false);
    }
  };

  const handleRemove = async (staffId, staffName, serviceId, serviceName) => {
    if (!isBackendId(staffId)) {
      setFeedback({ type: "error", text: "This stylist must be saved on the backend before removing assignments." });
      return;
    }
    setSaving(true);
    setFeedback({ type: "", text: "" });
    try {
      const updated = await removeStaffService(staffId, serviceId);
      applyServerUpdate(updated);
      const msg = `Removed ${serviceName} from ${staffName}.`;
      setFeedback({ type: "success", text: msg });
      showToast(msg);
    } catch (error) {
      setFeedback({ type: "error", text: error.message || "Could not remove service assignment." });
    } finally {
      setSaving(false);
    }
  };

  const totalLinks = assignments.reduce((total, person) => total + person.services.length, 0);
  const unassignedCount = assignments.filter(person => person.services.length === 0).length;

  return (
    <div className="assignments-page">
      <PageHeading eyebrow="Staff & service catalog" title="Staff Service Assignments">
        Assign one or many salon services to each stylist. Customer booking and staff dashboards update from these assignments.
      </PageHeading>

      <div className="assignments-kpis">
        <div className="assignments-kpi">
          <span>Total Stylists</span>
          <strong>{assignments.length}</strong>
        </div>
        <div className="assignments-kpi">
          <span>Active Assignments</span>
          <strong>{totalLinks}</strong>
        </div>
        <div className="assignments-kpi">
          <span>Available Services</span>
          <strong>{services.filter(item => item.available !== false).length}</strong>
        </div>
        <div className="assignments-kpi">
          <span>Unassigned Staff</span>
          <strong>{unassignedCount}</strong>
        </div>
      </div>

      {feedback.text && (
        <div
          className={`assignments-alert ${feedback.type === "error" ? "is-error" : "is-success"}`}
          role={feedback.type === "error" ? "alert" : "status"}
        >
          <span>{feedback.text}</span>
          <button type="button" className="assignments-alert-close" onClick={() => setFeedback({ type: "", text: "" })} aria-label="Dismiss message">✕</button>
        </div>
      )}

      <div className="assignments-toolbar panel">
        <div className="field">
          <label htmlFor="assign-staff-search">Search staff by name</label>
          <input
            id="assign-staff-search"
            type="search"
            placeholder="Search stylist name, specialty or email..."
            value={searchQuery}
            onChange={e => setSearchQuery(e.target.value)}
          />
        </div>
        <div className="field">
          <label htmlFor="assign-service-filter">Filter by assigned service</label>
          <select id="assign-service-filter" value={serviceFilter} onChange={e => setServiceFilter(e.target.value)}>
            <option value="all">All services</option>
            <option value="unassigned">Unassigned staff only</option>
            {services.map(service => (
              <option key={service.id} value={service.id}>{service.name}</option>
            ))}
          </select>
        </div>
        <div className="assignments-toolbar-actions">
          <button type="button" className="btn btn-outline" onClick={loadAssignments} disabled={loading || saving}>
            {loading ? "Refreshing..." : "Refresh"}
          </button>
        </div>
      </div>

      <div className="assignments-grid">
        <section className="panel assignments-staff-panel">
          <div className="panel-head">
            <h2>Staff &amp; Stylists ({filteredStaff.length})</h2>
          </div>

          {loading ? (
            <Empty>Loading staff assignments...</Empty>
          ) : filteredStaff.length ? (
            <div className="assignments-staff-list">
              {filteredStaff.map(person => {
                const isSelected = person.staffId === selectedStaffId;
                return (
                  <article
                    key={person.staffId}
                    className={`assignments-staff-card${isSelected ? " is-selected" : ""}`}
                    onClick={() => setSelectedStaffId(person.staffId)}
                  >
                    <div className="assignments-staff-head">
                      <div>
                        <strong>{person.staffName}</strong>
                        <small>{person.specialty || "Salon Stylist"}{person.accountEmail ? ` · ${person.accountEmail}` : ""}</small>
                      </div>
                      <div className="assignments-staff-badges">
                        <Pill tone={person.active ? "ok" : "low"}>{person.active ? "Active" : "Inactive"}</Pill>
                        <span className="assignments-count-chip">
                          {person.services.length} service{person.services.length === 1 ? "" : "s"}
                        </span>
                      </div>
                    </div>

                    {person.services.length ? (
                      <div className="assignments-chip-list">
                        {person.services.map(service => (
                          <span className="assignments-service-chip" key={service.id}>
                            <span>{service.name}</span>
                            <button
                              type="button"
                              aria-label={`Remove ${service.name} from ${person.staffName}`}
                              title={`Remove ${service.name}`}
                              disabled={saving}
                              onClick={event => {
                                event.stopPropagation();
                                handleRemove(person.staffId, person.staffName, service.id, service.name);
                              }}
                            >
                              ×
                            </button>
                          </span>
                        ))}
                      </div>
                    ) : (
                      <p className="assignments-none">No services assigned yet. Select to assign.</p>
                    )}
                  </article>
                );
              })}
            </div>
          ) : (
            <Empty>No staff members match your search or service filter.</Empty>
          )}
        </section>

        <section className="panel assignments-editor-panel">
          {selectedStaff ? (
            <>
              <div className="assignments-editor-head">
                <div>
                  <span className="eyebrow">Selected Stylist</span>
                  <h2>{selectedStaff.staffName}</h2>
                  <p className="meta">
                    {selectedStaff.specialty || "Salon Stylist"} · {selectedStaff.services.length} currently assigned
                  </p>
                </div>
                <div className="btn-row">
                  <button
                    type="button"
                    className="btn btn-sm btn-outline"
                    disabled={saving}
                    onClick={() => setCheckedServiceIds(services.map(item => item.id))}
                  >
                    Select all
                  </button>
                  <button
                    type="button"
                    className="btn btn-sm btn-outline"
                    disabled={saving}
                    onClick={() => setCheckedServiceIds([])}
                  >
                    Clear selection
                  </button>
                </div>
              </div>

              <div className="assignments-subblock">
                <h3>Currently Assigned Services</h3>
                {selectedStaff.services.length ? (
                  <div className="assignments-assigned-list">
                    {selectedStaff.services.map(service => (
                      <div className="assignments-assigned-row" key={service.id}>
                        <div>
                          <strong>{service.name}</strong>
                          <small>{service.category} · {service.duration} min · {money(service.price)}</small>
                        </div>
                        <button
                          type="button"
                          className="btn btn-sm danger"
                          disabled={saving}
                          onClick={() => handleRemove(selectedStaff.staffId, selectedStaff.staffName, service.id, service.name)}
                        >
                          Remove
                        </button>
                      </div>
                    ))}
                  </div>
                ) : (
                  <p className="assignments-none">This stylist currently has no assigned services and will not appear in customer booking.</p>
                )}
              </div>

              <div className="assignments-subblock">
                <div className="assignments-subblock-head">
                  <h3>All Salon Services ({services.length})</h3>
                  <small>{checkedServiceIds.length} checked</small>
                </div>

                {services.length ? (
                  <div className="assignments-checklist">
                    {services.map(service => {
                      const isChecked = checkedServiceIds.includes(service.id);
                      const isAlreadyAssigned = assignedSet.has(service.id);
                      return (
                        <div className={`assignments-service-row${isChecked ? " is-checked" : ""}`} key={service.id}>
                          <label className="assignments-service-check">
                            <input
                              type="checkbox"
                              checked={isChecked}
                              disabled={saving}
                              onChange={() => toggleChecked(service.id)}
                            />
                            <div>
                              <strong>{service.name}</strong>
                              <small>
                                {service.category} · {service.duration} min · {money(service.price)}
                                {service.available === false ? " · Unavailable" : ""}
                              </small>
                            </div>
                          </label>
                          <div className="assignments-row-actions">
                            {isAlreadyAssigned ? (
                              <Pill tone="ok">Assigned</Pill>
                            ) : (
                              <button
                                type="button"
                                className="btn btn-sm"
                                disabled={saving}
                                onClick={() => handleQuickAssignSingle(service.id)}
                              >
                                + Assign
                              </button>
                            )}
                          </div>
                        </div>
                      );
                    })}
                  </div>
                ) : (
                  <Empty>No salon services found. Add services first.</Empty>
                )}
              </div>

              <div className="assignments-actions-bar">
                <button
                  type="button"
                  className="btn btn-gold"
                  disabled={saving || newlyCheckedIds.length === 0}
                  onClick={handleAssignNew}
                >
                  {saving ? "Saving..." : `Assign Newly Checked (${newlyCheckedIds.length})`}
                </button>
                <button
                  type="button"
                  className="btn btn-burgundy"
                  disabled={saving}
                  onClick={handleReplaceAll}
                >
                  {saving ? "Saving..." : "Save Full Assignment List"}
                </button>
              </div>
            </>
          ) : (
            <Empty>Select a staff member on the left to manage their assigned services.</Empty>
          )}
        </section>
      </div>
    </div>
  );
}
