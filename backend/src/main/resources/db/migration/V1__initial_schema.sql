CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "vector";

CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    username VARCHAR(100) UNIQUE NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) DEFAULT 'ANALYST' CHECK (role IN ('ADMIN', 'ANALYST', 'VIEWER')),
    department VARCHAR(100),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE projects (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name VARCHAR(255) NOT NULL,
    description TEXT,
    git_url VARCHAR(500),
    upload_path VARCHAR(500),
    source_type VARCHAR(50) CHECK (source_type IN ('GIT', 'JAR', 'SOURCE')),
    status VARCHAR(50) DEFAULT 'CREATED' CHECK (status IN ('CREATED', 'ANALYZING', 'COMPLETED', 'FAILED')),
    target_database VARCHAR(50),
    target_os VARCHAR(50),
    target_chip VARCHAR(50),
    java_version VARCHAR(20),
    created_by UUID REFERENCES users(id),
    updated_by UUID REFERENCES users(id),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE analysis_tasks (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    project_id UUID REFERENCES projects(id) ON DELETE CASCADE,
    task_type VARCHAR(50) NOT NULL CHECK (task_type IN ('DEPENDENCY', 'CODE', 'SQL', 'HARDWARE')),
    status VARCHAR(50) DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'RUNNING', 'COMPLETED', 'FAILED', 'CANCELLED')),
    progress INTEGER DEFAULT 0,
    error_message TEXT,
    retry_count INTEGER DEFAULT 0,
    result_summary JSONB,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    started_at TIMESTAMP,
    completed_at TIMESTAMP
);

CREATE TABLE analysis_results (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    task_id UUID REFERENCES analysis_tasks(id) ON DELETE CASCADE,
    file_path VARCHAR(500),
    line_number INTEGER,
    column_number INTEGER,
    issue_type VARCHAR(100),
    issue_category VARCHAR(50) CHECK (issue_category IN ('DEPENDENCY', 'CODE', 'SQL', 'CONFIG')),
    severity VARCHAR(20) CHECK (severity IN ('HIGH', 'MEDIUM', 'LOW')),
    original_code TEXT,
    transformed_code TEXT,
    suggestion TEXT,
    metadata JSONB,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID REFERENCES users(id),
    action VARCHAR(100) NOT NULL,
    resource_type VARCHAR(50),
    resource_id UUID,
    request_ip VARCHAR(50),
    user_agent TEXT,
    status VARCHAR(20) CHECK (status IN ('SUCCESS', 'FAILURE')),
    details JSONB,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_projects_status ON projects(status);
CREATE INDEX idx_projects_created_by ON projects(created_by);
CREATE INDEX idx_tasks_project ON analysis_tasks(project_id);
CREATE INDEX idx_tasks_status ON analysis_tasks(status);
CREATE INDEX idx_results_task ON analysis_results(task_id);
CREATE INDEX idx_results_severity ON analysis_results(severity);
CREATE INDEX idx_audit_user ON audit_logs(user_id);
CREATE INDEX idx_audit_action ON audit_logs(action);
CREATE INDEX idx_audit_created ON audit_logs(created_at);
