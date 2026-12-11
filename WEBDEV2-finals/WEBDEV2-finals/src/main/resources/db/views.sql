-- Read-only reporting view combining appointment, pet, owner, and veterinarian details

CREATE OR REPLACE VIEW v_appointment_summary AS
SELECT
    a.id AS appointment_id,
    a.appointment_date,
    a.status,
    a.reason,
    p.id AS pet_id,
    p.name AS pet_name,
    p.species,
    o.full_name AS owner_name,
    v.id AS vet_id,
    v.full_name AS vet_name,
    v.available_slots AS vet_available_slots
FROM appointments a
INNER JOIN pet p ON a.pet_id = p.id
LEFT JOIN owners o ON p.owner_id = o.id
INNER JOIN veterinarians v ON a.vet_id = v.id;
