ALTER TABLE sp_user
    ADD COLUMN company_id UUID DEFAULT NULL,
    ADD CONSTRAINT fk_user_company
    FOREIGN KEY (company_id) REFERENCES sp_company (id);

CREATE INDEX idx_user_company_id ON sp_user (company_id);