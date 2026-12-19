-- Safe database cleanup for removing obsolete Rent-to-Own columns from vehicle_programs (MySQL 8.4)
ALTER TABLE vehicle_programs
    DROP COLUMN rent_to_own_eligible,
    DROP COLUMN estimated_purchase_price,
    DROP COLUMN ownership_transfer_eligible;
