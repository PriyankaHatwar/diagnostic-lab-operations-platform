-- ==========================================
-- 1. ORGANIZATIONS
-- ==========================================

CREATE TABLE organizations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    code VARCHAR(50) NOT NULL,
    email VARCHAR(254),
    phone VARCHAR(20),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_organizations PRIMARY KEY (id),
    CONSTRAINT uk_organizations_code UNIQUE (code),
    CONSTRAINT chk_organizations_status
        CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

-- ==========================================
-- 2. BRANCHES
-- ==========================================

CREATE TABLE branches (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    code VARCHAR(50) NOT NULL,
    address_line1 VARCHAR(200),
    address_line2 VARCHAR(200),
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    pincode VARCHAR(10),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_branches PRIMARY KEY (id),

    CONSTRAINT uk_branches_org_id_id
        UNIQUE (organization_id, id),

    CONSTRAINT uk_branches_org_code
        UNIQUE (organization_id, code),

    CONSTRAINT fk_branches_organization
        FOREIGN KEY (organization_id)
        REFERENCES organizations (id)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT,

    CONSTRAINT chk_branches_status
        CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

-- ==========================================
-- 3. USERS
-- ==========================================

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    email_verified_at DATETIME(6),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),

    CONSTRAINT chk_users_status
        CHECK (status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED'))
);
     
-- ==========================================
-- 4. ROLES
-- ==========================================

CREATE TABLE roles (

    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL,
    description VARCHAR(255),

    CONSTRAINT pk_roles PRIMARY KEY (id),
    CONSTRAINT uk_roles_name UNIQUE (name)
);
-- ==========================================
-- 5. PERMISSIONS
-- ==========================================

CREATE TABLE permissions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(100) NOT NULL,
    description VARCHAR(255),

    CONSTRAINT pk_permissions PRIMARY KEY (id),
    CONSTRAINT uk_permissions_code UNIQUE (code)
);
-- ==========================================
-- 6. ROLE PERMISSIONS
-- ==========================================

CREATE TABLE role_permissions (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,

    CONSTRAINT pk_role_permissions
        PRIMARY KEY (role_id, permission_id),

    CONSTRAINT fk_role_permissions_role
        FOREIGN KEY (role_id)
        REFERENCES roles (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_role_permissions_permission
        FOREIGN KEY (permission_id)
        REFERENCES permissions (id)
        ON DELETE RESTRICT
);
-- ==========================================
-- 7. ORGANIZATION MEMBERSHIPS
-- ==========================================

CREATE TABLE organization_memberships (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    joined_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_organization_memberships
        PRIMARY KEY (id),

    CONSTRAINT uk_memberships_org_id_id
        UNIQUE (organization_id, id),

    CONSTRAINT uk_memberships_org_user
        UNIQUE (organization_id, user_id),

    CONSTRAINT fk_memberships_organization
        FOREIGN KEY (organization_id)
        REFERENCES organizations (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_memberships_user
        FOREIGN KEY (user_id)
        REFERENCES users (id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_memberships_status
        CHECK (status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED'))
);
-- ==========================================
-- 8. MEMBERSHIP ROLES
-- ==========================================

CREATE TABLE membership_roles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    membership_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,

    CONSTRAINT pk_membership_roles
        PRIMARY KEY (id),

    CONSTRAINT uk_membership_roles
        UNIQUE (membership_id, role_id),

    CONSTRAINT fk_membership_roles_membership
        FOREIGN KEY (membership_id)
        REFERENCES organization_memberships (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_membership_roles_role
        FOREIGN KEY (role_id)
        REFERENCES roles (id)
        ON DELETE RESTRICT
);
-- ==========================================
-- 9. BRANCH ROLE ASSIGNMENTS
-- ==========================================

CREATE TABLE branch_role_assignments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    membership_id BIGINT NOT NULL,
    branch_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_branch_role_assignments
        PRIMARY KEY (id),

    CONSTRAINT uk_branch_role_assignments
        UNIQUE (membership_id, branch_id, role_id),

    CONSTRAINT fk_branch_roles_membership
        FOREIGN KEY (organization_id, membership_id)
        REFERENCES organization_memberships (organization_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_branch_roles_branch
        FOREIGN KEY (organization_id, branch_id)
        REFERENCES branches (organization_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_branch_roles_role
        FOREIGN KEY (role_id)
        REFERENCES roles (id)
        ON DELETE RESTRICT
);
-- ==========================================
-- 10. PATIENTS
-- ==========================================

CREATE TABLE patients (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    patient_code VARCHAR(50) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100),
    date_of_birth DATE,
    gender VARCHAR(20),
    phone VARCHAR(20),
    email VARCHAR(150),
    address VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_patients
        PRIMARY KEY (id),

    CONSTRAINT uk_patients_org_id_id
        UNIQUE (organization_id, id),

    CONSTRAINT uk_patients_org_code
        UNIQUE (organization_id, patient_code),

    CONSTRAINT fk_patients_organization
        FOREIGN KEY (organization_id)
        REFERENCES organizations (id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_patients_status
        CHECK (status IN ('ACTIVE', 'INACTIVE'))
);
-- ==========================================
-- 11. TESTS
-- ==========================================

CREATE TABLE tests (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    test_code VARCHAR(50) NOT NULL,
    test_name VARCHAR(150) NOT NULL,
    description VARCHAR(500),
    price DECIMAL(12,2) NOT NULL,
    sample_type VARCHAR(50) NOT NULL,
    turnaround_time_hours INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_tests
        PRIMARY KEY (id),

    CONSTRAINT uk_tests_org_id_id
        UNIQUE (organization_id, id),

    CONSTRAINT uk_tests_org_code
        UNIQUE (organization_id, test_code),

    CONSTRAINT fk_tests_organization
        FOREIGN KEY (organization_id)
        REFERENCES organizations (id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_tests_price
        CHECK (price >= 0),

    CONSTRAINT chk_tests_turnaround
        CHECK (turnaround_time_hours > 0),

    CONSTRAINT chk_tests_status
        CHECK (status IN ('ACTIVE', 'INACTIVE'))
);
-- ==========================================
-- 12. TEST ORDERS
-- ==========================================

CREATE TABLE test_orders (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    branch_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    order_number VARCHAR(50) NOT NULL,
    order_date DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    status VARCHAR(30) NOT NULL DEFAULT 'CREATED',
    total_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_test_orders
        PRIMARY KEY (id),

    CONSTRAINT uk_test_orders_org_id_id
        UNIQUE (organization_id, id),

    CONSTRAINT uk_test_orders_org_number
        UNIQUE (organization_id, order_number),

    CONSTRAINT fk_test_orders_branch
        FOREIGN KEY (organization_id, branch_id)
        REFERENCES branches (organization_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_test_orders_patient
        FOREIGN KEY (organization_id, patient_id)
        REFERENCES patients (organization_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_test_orders_total
        CHECK (total_amount >= 0),

    CONSTRAINT chk_test_orders_status
        CHECK (status IN (
            'CREATED',
            'CONFIRMED',
            'IN_PROGRESS',
            'COMPLETED',
            'CANCELLED'
        ))
);
-- ==========================================
-- 13. ORDER TESTS
-- ==========================================

CREATE TABLE order_tests (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    test_id BIGINT NOT NULL,
    test_name_snapshot VARCHAR(150) NOT NULL,
    unit_price DECIMAL(12,2) NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    subtotal DECIMAL(12,2) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_order_tests
        PRIMARY KEY (id),

    CONSTRAINT uk_order_tests_org_id_id
        UNIQUE (organization_id, id),

    CONSTRAINT uk_order_tests_org_order_id_id
        UNIQUE (organization_id, order_id, id),

    CONSTRAINT uk_order_tests_order_test
        UNIQUE (order_id, test_id),

    CONSTRAINT fk_order_tests_order
        FOREIGN KEY (organization_id, order_id)
        REFERENCES test_orders (organization_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_order_tests_test
        FOREIGN KEY (organization_id, test_id)
        REFERENCES tests (organization_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_order_tests_price
        CHECK (unit_price >= 0),

    CONSTRAINT chk_order_tests_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_order_tests_subtotal
    CHECK (subtotal = unit_price * quantity),

    CONSTRAINT chk_order_tests_status
        CHECK (status IN (
            'PENDING',
            'PROCESSING',
            'RESULT_ENTERED',
            'VERIFIED',
            'CANCELLED'
        ))
);
-- ==========================================
-- 14. SAMPLES
-- ==========================================

CREATE TABLE samples (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    sample_code VARCHAR(50) NOT NULL,
    sample_type VARCHAR(50) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'COLLECTED',
    collected_at DATETIME(6),
    accessioned_at DATETIME(6),
    rejection_reason VARCHAR(500),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_samples
        PRIMARY KEY (id),

    CONSTRAINT uk_samples_org_id_id
        UNIQUE (organization_id, id),

    CONSTRAINT uk_samples_org_order_id_id
        UNIQUE (organization_id, order_id, id),

    CONSTRAINT uk_samples_org_sample_code
        UNIQUE (organization_id, sample_code),

    CONSTRAINT fk_samples_order
        FOREIGN KEY (organization_id, order_id)
        REFERENCES test_orders (organization_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_samples_status
        CHECK (status IN (
            'COLLECTED',
            'ACCESSIONED',
            'IN_PROCESS',
            'REJECTED',
            'CANCELLED'
        ))
);
-- ==========================================
-- 15. SAMPLE ORDER TESTS
-- ==========================================

CREATE TABLE sample_order_tests (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    sample_id BIGINT NOT NULL,
    order_test_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_sample_order_tests
        PRIMARY KEY (id),

    CONSTRAINT uk_sample_order_tests
    UNIQUE (organization_id, sample_id, order_test_id),
    
    CONSTRAINT fk_sample_order_tests_sample
        FOREIGN KEY (organization_id, order_id, sample_id)
        REFERENCES samples (organization_id, order_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_sample_order_tests_order_test
        FOREIGN KEY (organization_id, order_id, order_test_id)
        REFERENCES order_tests (organization_id, order_id, id)
        ON DELETE RESTRICT
);
-- ==========================================
-- 16. TEST RESULTS
-- ==========================================

CREATE TABLE test_results (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    order_test_id BIGINT NOT NULL,
    result_status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    entered_by BIGINT NOT NULL,
    verified_by BIGINT,
    verified_at DATETIME(6),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_test_results
        PRIMARY KEY (id),

    CONSTRAINT uk_test_results_org_id_id
        UNIQUE (organization_id, id),

    CONSTRAINT uk_test_results_order_test
        UNIQUE (organization_id, order_test_id),

    CONSTRAINT fk_test_results_order_test
        FOREIGN KEY (organization_id, order_test_id)
        REFERENCES order_tests (organization_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_test_results_entered_by
        FOREIGN KEY (entered_by)
        REFERENCES users (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_test_results_verified_by
        FOREIGN KEY (verified_by)
        REFERENCES users (id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_test_results_status
        CHECK (result_status IN (
            'DRAFT',
            'ENTERED',
            'VERIFIED',
            'CORRECTED'
        ))
);
-- ==========================================
-- 17. RESULT DETAILS
-- ==========================================

CREATE TABLE result_details (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    test_result_id BIGINT NOT NULL,
    parameter_code VARCHAR(50) NOT NULL,
    parameter_name VARCHAR(100) NOT NULL,
    result_value VARCHAR(100) NOT NULL,
    unit VARCHAR(30),
    reference_range VARCHAR(100),
    flag VARCHAR(20),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_result_details
        PRIMARY KEY (id),
        
    CONSTRAINT uk_result_details_parameter
    UNIQUE (organization_id, test_result_id, parameter_code), 
       
    CONSTRAINT uk_result_details_org_id
    UNIQUE (organization_id, id),   

    CONSTRAINT fk_result_details_test_result
        FOREIGN KEY (organization_id, test_result_id)
        REFERENCES test_results (organization_id, id)
        ON DELETE RESTRICT
);
-- ==========================================
-- 18. RESULT HISTORY
-- ==========================================

CREATE TABLE result_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    test_result_id BIGINT NOT NULL,
    old_result_payload JSON,
    new_result_payload JSON NOT NULL,
    change_reason VARCHAR(500) NOT NULL,
    changed_by BIGINT NOT NULL,
    changed_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_result_history
        PRIMARY KEY (id),

    CONSTRAINT fk_result_history_test_result
        FOREIGN KEY (organization_id, test_result_id)
        REFERENCES test_results (organization_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_result_history_user
        FOREIGN KEY (changed_by)
        REFERENCES users (id)
        ON DELETE RESTRICT
);
-- ==========================================
-- 19. REPORTS
-- ==========================================

CREATE TABLE reports (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    version INT NOT NULL DEFAULT 1,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    released_by BIGINT,
    released_at DATETIME(6),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_reports
        PRIMARY KEY (id),

    CONSTRAINT uk_reports_org_id_id
        UNIQUE (organization_id, id),

    CONSTRAINT uk_reports_org_order_id_id
        UNIQUE (organization_id, order_id, id),

    CONSTRAINT uk_reports_order_version
        UNIQUE (organization_id, order_id, version),

    CONSTRAINT fk_reports_order
        FOREIGN KEY (organization_id, order_id)
        REFERENCES test_orders (organization_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_reports_released_by
        FOREIGN KEY (released_by)
        REFERENCES users (id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_reports_version
        CHECK (version > 0),

    CONSTRAINT chk_reports_status
        CHECK (status IN (
            'DRAFT',
            'RELEASED',
            'SUPERSEDED',
            'CANCELLED'
        ))
);
-- ==========================================
-- 20. REPORT RESULT SNAPSHOTS
-- ==========================================

CREATE TABLE report_result_snapshots (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    report_id BIGINT NOT NULL,
    order_test_id BIGINT NOT NULL,
    test_name_snapshot VARCHAR(150) NOT NULL,
    result_payload JSON NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_report_result_snapshots
        PRIMARY KEY (id),

    CONSTRAINT uk_report_snapshot_test
    UNIQUE (organization_id, report_id, order_test_id),
    
    CONSTRAINT fk_report_snapshots_report
        FOREIGN KEY (organization_id, order_id, report_id)
        REFERENCES reports (organization_id, order_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_report_snapshots_order_test
        FOREIGN KEY (organization_id, order_id, order_test_id)
        REFERENCES order_tests (organization_id, order_id, id)
        ON DELETE RESTRICT
);
-- ==========================================
-- 21. NOTIFICATIONS
-- ==========================================

CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    report_id BIGINT,
    recipient VARCHAR(254) NOT NULL,
    channel VARCHAR(20) NOT NULL,
    notification_type VARCHAR(50) NOT NULL,
    subject VARCHAR(200),
    message TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    idempotency_key VARCHAR(100) NOT NULL,
    scheduled_at DATETIME(6),
    sent_at DATETIME(6),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_notifications
        PRIMARY KEY (id),

    CONSTRAINT uk_notifications_org_id_id
        UNIQUE (organization_id, id),

    CONSTRAINT uk_notifications_idempotency
        UNIQUE (organization_id, idempotency_key),

    CONSTRAINT fk_notifications_organization
        FOREIGN KEY (organization_id)
        REFERENCES organizations (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_notifications_report
        FOREIGN KEY (organization_id, report_id)
        REFERENCES reports (organization_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_notifications_channel
        CHECK (channel IN ('EMAIL', 'SMS')),

    CONSTRAINT chk_notifications_status
        CHECK (status IN (
            'PENDING',
            'PROCESSING',
            'SENT',
            'FAILED',
            'CANCELLED'
        ))
);
-- ==========================================
-- 22. NOTIFICATION ATTEMPTS
-- ==========================================

CREATE TABLE notification_attempts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    notification_id BIGINT NOT NULL,
    attempt_number INT NOT NULL,
    status VARCHAR(20) NOT NULL,
    provider_response VARCHAR(1000),
    attempted_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    next_retry_at DATETIME(6),

    CONSTRAINT pk_notification_attempts
        PRIMARY KEY (id),

    CONSTRAINT uk_notification_attempt_number
    UNIQUE (organization_id, notification_id, attempt_number),
    
    CONSTRAINT fk_notification_attempts_notification
        FOREIGN KEY (organization_id, notification_id)
        REFERENCES notifications (organization_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_notification_attempt_number
        CHECK (attempt_number > 0),

    CONSTRAINT chk_notification_attempt_status
        CHECK (status IN ('SUCCESS', 'FAILED'))
);
-- ==========================================
-- 23. AUDIT LOGS
-- ==========================================

CREATE TABLE audit_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT,
    actor_user_id BIGINT,
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id BIGINT,
    old_values JSON,
    new_values JSON,
    ip_address VARCHAR(45),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_audit_logs
        PRIMARY KEY (id),

    CONSTRAINT fk_audit_logs_organization
        FOREIGN KEY (organization_id)
        REFERENCES organizations (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_audit_logs_user
        FOREIGN KEY (actor_user_id)
        REFERENCES users (id)
        ON DELETE RESTRICT
);
-- ==========================================
-- 24. REFRESH TOKENS
-- ==========================================

CREATE TABLE refresh_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    token_hash CHAR(64) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    revoked_at DATETIME(6),
    replaced_by_token_id BIGINT,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_refresh_tokens
        PRIMARY KEY (id),

    CONSTRAINT uk_refresh_tokens_hash
        UNIQUE (token_hash),

    CONSTRAINT uk_refresh_tokens_user_id
        UNIQUE (user_id, id),

    CONSTRAINT fk_refresh_tokens_user
        FOREIGN KEY (user_id)
        REFERENCES users (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_refresh_tokens_replacement
        FOREIGN KEY (user_id, replaced_by_token_id)
        REFERENCES refresh_tokens (user_id, id)
        ON DELETE RESTRICT
);

CREATE INDEX idx_refresh_tokens_expiry
    ON refresh_tokens (expires_at);
    
    -- ==========================================
-- 25. LOGIN ATTEMPTS
-- ==========================================

CREATE TABLE login_attempts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT,
    identifier VARCHAR(254) NOT NULL,
    ip_address VARCHAR(45),
    success BOOLEAN NOT NULL DEFAULT FALSE,
    attempted_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_login_attempts
        PRIMARY KEY (id),

    CONSTRAINT fk_login_attempts_user
        FOREIGN KEY (user_id)
        REFERENCES users (id)
        ON DELETE RESTRICT
);
