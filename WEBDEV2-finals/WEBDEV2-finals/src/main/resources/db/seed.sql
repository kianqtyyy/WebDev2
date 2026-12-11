-- Non-sensitive domain seed data for clean MySQL initialization
-- User accounts (clinic_manager, clinic_reader) are provisioned separately via environment-configured bootstrap.

INSERT INTO owners (full_name, email, phone) VALUES
    ('Maria Santos', 'maria.santos@example.com', '09171112233'),
    ('Carlo Mendoza', 'carlo.mendoza@example.com', '09184445566'),
    ('Liza Gomez', 'liza.gomez@example.com', '09197778899');

INSERT INTO pet (microchip_number, name, species, breed, visit_count, owner_id)
SELECT 'MC-1001', 'Buddy', 'Dog', 'Golden Retriever', 0, id FROM owners WHERE email = 'maria.santos@example.com'
UNION ALL
SELECT 'MC-1002', 'Mochi', 'Cat', 'Siamese', 0, id FROM owners WHERE email = 'carlo.mendoza@example.com'
UNION ALL
SELECT 'MC-1003', 'Bruno', 'Dog', 'Beagle', 0, id FROM owners WHERE email = 'liza.gomez@example.com';

INSERT INTO veterinarians (license_number, full_name, specialization, available_slots) VALUES
    ('VET-101', 'Dr. Elena Ramos', 'Small Animals', 5),
    ('VET-102', 'Dr. Marco Silva', 'Surgery & Diagnostics', 5),
    ('VET-103', 'Dr. Nina Velasco', 'Preventive Care', 5);

INSERT INTO appointments (pet_id, vet_id, appointment_date, reason, status)
SELECT p.id, v.id, '2026-11-20', 'Annual Vaccination', 'SCHEDULED'
FROM pet p, veterinarians v
WHERE p.microchip_number = 'MC-1001' AND v.license_number = 'VET-101'
UNION ALL
SELECT p.id, v.id, '2026-11-21', 'Dental Checkup', 'CONFIRMED'
FROM pet p, veterinarians v
WHERE p.microchip_number = 'MC-1002' AND v.license_number = 'VET-102'
UNION ALL
SELECT p.id, v.id, '2026-11-22', 'Skin Allergy Follow-up', 'COMPLETED'
FROM pet p, veterinarians v
WHERE p.microchip_number = 'MC-1003' AND v.license_number = 'VET-101';
