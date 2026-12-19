CREATE TABLE documents (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    display_name VARCHAR(255) NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    mime_type    VARCHAR(100),
    file_size    BIGINT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_documents_display_name CHECK (length(trim(display_name)) > 0),
    CONSTRAINT ck_documents_storage_path CHECK (length(trim(storage_path)) > 0),
    CONSTRAINT ck_documents_file_size CHECK (file_size IS NULL OR file_size >= 0)
);

CREATE INDEX idx_documents_owner ON documents(owner_id);
