-- Staff-to-Service Assignment Management System migration
-- Safely creates the many-to-many join table between existing stylists and salon_services tables.

CREATE TABLE IF NOT EXISTS staff_services (
    id UUID PRIMARY KEY,
    staff_id UUID NOT NULL REFERENCES stylists(id) ON DELETE CASCADE,
    service_id UUID NOT NULL REFERENCES salon_services(id) ON DELETE CASCADE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_staff_services_staff_service UNIQUE (staff_id, service_id)
);

CREATE INDEX IF NOT EXISTS idx_staff_services_staff_id ON staff_services (staff_id);
CREATE INDEX IF NOT EXISTS idx_staff_services_service_id ON staff_services (service_id);
