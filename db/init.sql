-- Enable the pgvector extension
CREATE EXTENSION IF NOT EXISTS vector;

-- Table to store authorized devices
CREATE TABLE IF NOT EXISTS devices (
    id VARCHAR(50) PRIMARY KEY,
    description VARCHAR(255),
    allowed_ip VARCHAR(50),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Table to store known users/employees
CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    employee_id VARCHAR(50) UNIQUE,
    department VARCHAR(100),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Table to store face embeddings for users (128 dimensions for standard models like FaceNet)
CREATE TABLE IF NOT EXISTS face_embeddings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    embedding vector(128) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Create an index for faster similarity search (L2 distance or inner product)
CREATE INDEX ON face_embeddings USING ivfflat (embedding vector_l2_ops) WITH (lists = 100);

-- Table to log all face events received from devices
CREATE TABLE IF NOT EXISTS face_events (
    id UUID PRIMARY KEY,
    device_id VARCHAR(50) REFERENCES devices(id),
    matched_user_id UUID REFERENCES users(id),
    confidence_score FLOAT,
    device_timestamp TIMESTAMP WITH TIME ZONE NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    image_path VARCHAR(255),
    status VARCHAR(50) NOT NULL -- PENDING, MATCHED, UNKNOWN, ERROR
);

-- Insert a test device
INSERT INTO devices (id, description, allowed_ip) VALUES ('hik-cam-001', 'Main Entrance Camera', '0.0.0.0/0') ON CONFLICT DO NOTHING;
