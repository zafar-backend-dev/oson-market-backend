-- Existing schema installations already contain this table.
CREATE TABLE IF NOT EXISTS system_settings (
    key varchar(120) PRIMARY KEY,
    value jsonb,
    updated_at timestamptz
);
