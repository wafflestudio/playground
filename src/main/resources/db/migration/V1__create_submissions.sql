-- 제출 1건 = 한 워크플로우 실행이 보낸 채점 요청.
-- 채점 결과 요약(status, tests_*)은 비정규화해서 리스트 조회를 한 방에 끝낸다.
CREATE TABLE submissions (
    id            CHAR(26)     NOT NULL,          -- ULID
    assignment    VARCHAR(64)  NOT NULL,
    repository    VARCHAR(255) NOT NULL,          -- "owner/repo"
    actor         VARCHAR(100) NOT NULL,
    git_ref       VARCHAR(255) NOT NULL,
    commit_sha    CHAR(40)     NOT NULL,
    run_id        BIGINT       NOT NULL,
    run_attempt   INT          NOT NULL,

    -- RECEIVED: 접수만 됨(채점 전) / SUCCEEDED / TESTS_FAILED / COMPILE_ERROR / ERROR
    status        VARCHAR(20)  NOT NULL,
    tests_total   INT          NULL,
    tests_passed  INT          NULL,
    tests_failed  INT          NULL,
    duration_ms   INT          NULL,
    error_log     MEDIUMTEXT   NULL,              -- 컴파일/실행 에러 전문

    created_at    DATETIME(3)  NOT NULL,
    finished_at   DATETIME(3)  NULL,

    PRIMARY KEY (id),
    -- 워크플로우 재실행 시 같은 커밋을 중복 채점하지 않도록
    UNIQUE KEY uk_idem (repository, commit_sha, run_id, run_attempt),
    KEY idx_recent (created_at),
    KEY idx_repo (repository, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 개별 테스트 케이스 결과. 상세 페이지에서만 로드한다.
CREATE TABLE test_case_results (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    submission_id CHAR(26)     NOT NULL,
    class_name    VARCHAR(255) NOT NULL,
    test_name     VARCHAR(255) NOT NULL,
    passed        BOOLEAN      NOT NULL,
    duration_ms   INT          NULL,
    message       TEXT         NULL,              -- 실패 시 assertion 메시지 / 스택트레이스
    ordinal       INT          NOT NULL,          -- 원래 실행 순서 보존

    PRIMARY KEY (id),
    KEY idx_submission (submission_id, ordinal),
    CONSTRAINT fk_tcr_submission FOREIGN KEY (submission_id)
        REFERENCES submissions (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
