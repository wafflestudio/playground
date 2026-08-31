-- 데모용 시드. 채점 엔진이 붙기 전까지 리스트/상세 UI 가 실제로 동작하는 것을
-- 보여주기 위한 데이터다. 실 채점 데이터가 쌓이기 시작하면 이 마이그레이션을
-- 되돌리거나(아래 DELETE), 무시해도 된다.
--   DELETE FROM submissions WHERE id LIKE 'SEED%';

-- 1) 전부 통과
INSERT INTO submissions
  (id, assignment, repository, actor, git_ref, commit_sha, run_id, run_attempt,
   status, tests_total, tests_passed, tests_failed, duration_ms, error_log, created_at, finished_at)
VALUES
  ('SEED0000000000000000000001', 'week3-linked-list', 'student-a/algo-hw', 'student-a',
   'refs/heads/main', 'a1b2c3d4e5f6071829304152637485960a1b2c3d', 1001, 1,
   'SUCCEEDED', 5, 5, 0, 3120, NULL,
   NOW(3) - INTERVAL 4 MINUTE, NOW(3) - INTERVAL 4 MINUTE);

INSERT INTO test_case_results (submission_id, class_name, test_name, passed, duration_ms, message, ordinal) VALUES
  ('SEED0000000000000000000001', 'LinkedListTest', 'append_단일_원소', 1, 40, NULL, 0),
  ('SEED0000000000000000000001', 'LinkedListTest', 'reverse_여러_원소', 1, 55, NULL, 1),
  ('SEED0000000000000000000001', 'LinkedListTest', 'reverse_빈_리스트', 1, 12, NULL, 2),
  ('SEED0000000000000000000001', 'LinkedListTest', 'remove_중간_원소', 1, 33, NULL, 3),
  ('SEED0000000000000000000001', 'PerformanceTest', 'insert_10만건_1초이내', 1, 880, NULL, 4);

-- 2) 일부 실패
INSERT INTO submissions
  (id, assignment, repository, actor, git_ref, commit_sha, run_id, run_attempt,
   status, tests_total, tests_passed, tests_failed, duration_ms, error_log, created_at, finished_at)
VALUES
  ('SEED0000000000000000000002', 'week3-linked-list', 'student-b/algo-hw', 'student-b',
   'refs/heads/main', 'b2c3d4e5f6071829304152637485960a1b2c3d4e', 1002, 1,
   'TESTS_FAILED', 5, 3, 2, 2740, NULL,
   NOW(3) - INTERVAL 2 MINUTE, NOW(3) - INTERVAL 2 MINUTE);

INSERT INTO test_case_results (submission_id, class_name, test_name, passed, duration_ms, message, ordinal) VALUES
  ('SEED0000000000000000000002', 'LinkedListTest', 'append_단일_원소', 1, 41, NULL, 0),
  ('SEED0000000000000000000002', 'LinkedListTest', 'reverse_여러_원소', 1, 52, NULL, 1),
  ('SEED0000000000000000000002', 'LinkedListTest', 'reverse_빈_리스트', 0, 8,
   'expected: <[]> but was: <null>\n\tat LinkedListTest.reverse_빈_리스트(LinkedListTest.kt:47)', 2),
  ('SEED0000000000000000000002', 'LinkedListTest', 'remove_중간_원소', 1, 30, NULL, 3),
  ('SEED0000000000000000000002', 'PerformanceTest', 'insert_10만건_1초이내', 0, 1600,
   'org.opentest4j.AssertionFailedError: 1600ms > 1000ms\n\tat PerformanceTest.insert_10만건_1초이내(PerformanceTest.kt:21)', 4);

-- 3) 컴파일 에러 (0점)
INSERT INTO submissions
  (id, assignment, repository, actor, git_ref, commit_sha, run_id, run_attempt,
   status, tests_total, tests_passed, tests_failed, duration_ms, error_log, created_at, finished_at)
VALUES
  ('SEED0000000000000000000003', 'week3-linked-list', 'student-c/algo-hw', 'student-c',
   'refs/heads/main', 'c3d4e5f6071829304152637485960a1b2c3d4e5f', 1003, 1,
   'COMPILE_ERROR', NULL, NULL, NULL, 1180,
   'e: src/main/kotlin/LinkedList.kt:34:18 Unresolved reference: prev\ne: src/main/kotlin/LinkedList.kt:41:9 Type mismatch: inferred type is Node? but Node was expected\n\n> Task :compileKotlin FAILED',
   NOW(3) - INTERVAL 1 MINUTE, NOW(3) - INTERVAL 1 MINUTE);
