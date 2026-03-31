# Unit Test Report

## 1. Introduction
This report documents the testing work completed for the Thesis Management Tool project. The main objective of testing in this project is to confirm that critical logic behaves correctly under normal conditions, edge conditions, and failure conditions. The tested scope includes backend service logic, data validation utilities, persistence-related behavior, scheduler workflows, and a limited but relevant set of JavaFX startup/UI-adjacent behaviors.

The project relies on multiple operational components (database access, scheduling, CSV import/export, email handling, serial scanner integration, and JavaFX startup). Because of this, testing is essential not only for correctness but also for reliability and maintainability. In practical terms, the tests are designed to reduce the chance of runtime surprises, especially for date/time logic, backup behavior, data import robustness, and user/service workflows.

## 2. Test Strategy
The implemented strategy combines white-box unit testing and service-level integration testing. Unit tests are used where deterministic logic is available (for example, validators, DTO/filter classes, sort mapping, and utility behavior). Integration tests are used where correctness depends on interaction between components (for example, Hibernate + H2 queries, service orchestration, backup pipeline paths, and email workflow logic).

The testing stack is based on JUnit 5. Mockito is not currently used in this codebase; where dependency control was required, deterministic test seams and controlled subclass overrides were used instead. TestFX is also not currently used; JavaFX-related testing is handled through controlled startup tests and JavaFX runtime-safe execution patterns.

UI and non-UI logic are tested differently. Non-UI logic is tested with strict assertions around return values, state transitions, and exception/fallback behavior. JavaFX-related tests are narrower and focus on startup lifecycle, scene/stage wiring, and stability, because full GUI automation is inherently more fragile in CI environments.

## 3. Test Environment
The current test environment is designed to run on both Windows and Linux CI runners. The project is written in Java and built with Maven.

Environment profile used in this project:

- Operating Systems: Windows and Linux (CI matrix/runner support)
- Java Version: 21 (Temurin-based CI images and local setup)
- IDE: Visual Studio Code (workspace and test runner workflow)
- Build Tool: Maven (`pom.xml`-based build lifecycle)
- Test Framework: JUnit 5
- Coverage Tool: JaCoCo
- Data Layer for Tests: H2 in-memory database + Hibernate

Primary dependencies relevant to testing behavior include JavaFX, Hibernate ORM, H2, Jakarta Mail, PDFBox, and jSerialComm.

## 4. Test Coverage Analysis
Coverage has been evaluated with JaCoCo and interpreted across statement/instruction, branch, and method dimensions.

Current project-level snapshot from JaCoCo:

- Statement/Instruction coverage: 83.76%
- Branch coverage: 69.56%
- Method coverage: 94.63%

Statement coverage indicates that most executable code lines are exercised during test execution. Method coverage is high, which means most methods are invoked by tests at least once. Branch coverage is lower, which is normal in real projects because each conditional (`if/else`, switch variants, fallback blocks, exception branches, time-dependent branches, optional configuration paths) requires explicitly separate scenarios.

In this project, branch coverage is intentionally improved in high-risk service classes (backup scheduler, email flows, CSV import/export, QR scanner fallback paths, user flows). Good coverage here is not only a percentage target; it means that risky operational paths have explicit tests and predictable behavior under both expected and abnormal input.

## 5. Test Case Design Methodology
Test cases were designed using a practical white-box approach with boundary and edge analysis.

Boundary-value examples include date/time parsing, minimum-length keyword logic, retention thresholds, pagination limits, and validation constraints. Edge-case testing includes empty or null configuration values, missing files, malformed CSV lines, unknown identifiers, absent database rows, and scheduler fallback configurations.

Positive tests confirm expected behavior for valid flows (for example, successful CRUD operations, successful page queries, successful scheduler setup, successful export/import operations). Negative tests verify safety and fallback behavior (for example, invalid time strings, missing backup location, failed email-send path, duplicate/invalid user updates, unavailable serial ports). This balance provides stronger confidence than only testing successful outcomes.

For each major service, tests are intended to answer two practical questions: "What should happen when everything is configured correctly?" and "What should happen when a required input/resource is missing or invalid?"

## 6. Detailed Test Cases Table
The following 12 cases are representative examples drawn from implemented tests. They are shown in detail for readability in a formal report. They are not the entire test suite.

| Test ID | Class Name | Method Name | Description | Input | Expected Output | Actual Output | Status |
|---|---|---|---|---|---|---|---|
| TC-01 | ValidationUtilsTest | emailValidation_handlesValidAndInvalidValues | Verifies email validator accepts valid email and rejects malformed values. | `john.doe@example.com`, `john.doe@`, `""`, `null` | Valid email returns `true`; invalid/empty/null return `false`. | Matches expected validator behavior. | PASS |
| TC-02 | StudentServiceIT | save_find_search_count_page_and_delete_work | Confirms end-to-end student CRUD + search + paging behavior. | Two persisted students with distinct IDs/emails | Find/search/count/page return consistent data; delete reduces count. | Service operations complete with correct record counts and lookups. | PASS |
| TC-03 | ThesisServiceIT | fulltext_pagination_filters_count_and_sort_work | Validates thesis full-text/paging/filter/sort integration behavior. | Persisted thesis dataset with filter/sort criteria | Filtered and paginated results align with criteria and ordering. | Query outputs and counts match expected constraints. | PASS |
| TC-04 | BackupSchedulerServiceDeepIT | start_scheduler_handles_frequency_variants_and_invalid_time | Ensures scheduler supports daily/weekly/monthly and invalid-time fallback. | `backup_frequency` = Daily/Weekly/Monthly, `backup_time` = `bad-time` | Scheduler starts/stops safely; invalid time falls back to default behavior. | No unexpected exception; fallback path executed. | PASS |
| TC-05 | BackupSchedulerServiceAdditionalIT | perform_backup_handles_missing_location_and_invalid_retention | Tests backup failure handling for bad configuration. | Blank backup location; non-numeric retention value | Backup result is unsuccessful with error message, not crash. | Failure path returned structured result as expected. | PASS |
| TC-06 | CsvImportExportStressIT | import_handles_malformed_lines_and_reports_errors | Validates robustness when CSV contains malformed rows. | CSV with valid + malformed records | Valid records processed; malformed rows reported as errors. | Import completes and error tracking is populated correctly. | PASS |
| TC-07 | UserServiceResetFlowIT | resetPassword_updates_password_and_allows_login_with_new_value | Confirms reset flow updates credentials and login behavior. | Existing user with registered email; reset request | New password issued; old password no longer authenticates. | Authentication behavior changed exactly as intended. | PASS |
| TC-08 | UserServiceAdditionalIT | update_methods_for_missing_user_ids_return_false | Verifies graceful handling of missing IDs in update operations. | Nonexistent user ID values | Update methods return `false`; no hard failure. | All update methods failed safely as expected. | PASS |
| TC-09 | QRScannerServiceCoverageTest | connect_handles_not_found_open_failure_and_exception_paths | Tests scanner connect fallback behavior without physical hardware dependency. | Unknown port, forced open failure, simulated enumeration exception | Method returns `false`; status reflects failure mode. | Returned failure and status updates matched expected branches. | PASS |
| TC-10 | QRScannerServiceTest | decode_and_data_buffer_paths_work_without_javafx_runtime | Validates scanner data buffering and decode event handling. | Partial payload then newline-terminated payload | Data callback triggered only on completed payload; status transitions to ready. | Buffer and callback behavior matched design. | PASS |
| TC-11 | MainStartTest | start_initializes_database_sets_stage_and_wires_close_handler | Confirms JavaFX startup wiring and close handler linkage. | Stage startup via testable Main subclass | Stage configured, scheduler start invoked, close handler triggers stop path. | Lifecycle sequence executed as expected. | PASS |
| TC-12 | DatabaseIndexManagerIT | index_creation_verification_and_optimization_execute | Verifies index setup routines run safely and idempotently. | H2 schema and index initialization calls | Index creation/verification/analysis complete without fatal error. | Index workflow executed successfully in test DB context. | PASS |

## 7. Test Execution Results
Based on the latest consolidated Surefire/Failsafe XML results currently available in the workspace:

- Total executed tests: 127
- Passed tests: 125
- Failed tests: 0
- Errors: 0
- Skipped tests: 2
- Success rate: 98.43%

The skipped tests are expected optional hardware-dependent QR checks. Excluding intentionally skipped hardware checks, the automated software test suite is fully green in current runs.

For transparency, the full test inventory is larger than the detailed table above:

- Test classes with test methods: 59
- Discovered test methods in source (`@Test`): 113
- Executed tests in latest run (Surefire + Failsafe): 127

Complete class-and-method inventory is documented in [PROJECT_TEST_REPORT.txt](PROJECT_TEST_REPORT.txt).

## 8. Challenges and Limitations
The main technical challenge is stable testing of JavaFX and hardware-adjacent functionality under CI conditions. UI startup and lifecycle tests are included, but full UI interaction automation is intentionally limited to reduce instability and false negatives.

A second challenge is shared singleton state (especially scheduler services) during "run all" workflows. This was addressed through test isolation reset logic, but it remains an architectural area to monitor in long-running test sessions.

Another limitation is that physical serial device behavior cannot be guaranteed on all machines. Therefore, hardware tests are optional and isolated from deterministic CI paths. Similarly, branch coverage in some fallback-heavy methods may remain lower than line coverage unless every environmental branch is explicitly simulated.

## 9. Conclusion
The current testing implementation is substantial, technically grounded, and suitable for academic submission. The suite covers core service logic, validation behavior, scheduler reliability, backup/error handling, import/export robustness, and essential startup flows. The project currently demonstrates strong method and instruction coverage with meaningful branch-path testing in risk-heavy modules.

Overall confidence in system reliability is high for backend and service logic under tested scenarios. Recommended next improvements are controlled expansion of JavaFX controller tests, optional UI automation for selected critical flows, and gradual branch-coverage uplift for remaining fallback-only paths.

## 10. Full Test Inventory Appendix
To keep this submission self-contained, the complete class-and-method inventory is embedded below.

```text
PROJECT TEST REPORT
===================

This report lists all test classes and test methods currently present in src/test/java.
Descriptions are based on test method intent and current test implementation.

SUMMARY
-------
Test classes with @Test: 59
Total test methods: 113

PACKAGE: app
----------------------------------------
Class: MainMethodCoverageTest
File: src/test/java/app/MainMethodCoverageTest.java
Test methods and scope:
  - load_scene_style_and_stage_methods_execute_with_real_resources
    Scope: load scene style and stage methods execute with real resources.
  - scheduler_methods_execute_without_throwing
    Scope: scheduler methods execute without throwing.

Class: MainStartTest
File: src/test/java/app/MainStartTest.java
Test methods and scope:
  - start_initializes_database_sets_stage_and_wires_close_handler
    Scope: start initializes database sets stage and wires close handler.

Class: MainTest
File: src/test/java/app/MainTest.java
Test methods and scope:
  - initializeDatabase_executes_without_throwing
    Scope: initializeDatabase executes without throwing.


PACKAGE: app.config
----------------------------------------
Class: DatabaseConfigTest
File: src/test/java/app/config/DatabaseConfigTest.java
Test methods and scope:
  - class_is_instantiable
    Scope: class is instantiable.

Class: DatabaseIndexManagerCoverageTest
File: src/test/java/app/config/DatabaseIndexManagerCoverageTest.java
Test methods and scope:
  - executeIndex_handles_invalid_sql_path
    Scope: executeIndex handles invalid sql path.

Class: DatabaseIndexManagerIT
File: src/test/java/app/config/DatabaseIndexManagerIT.java
Test methods and scope:
  - index_creation_verification_and_optimization_execute
    Scope: index creation verification and optimization execute.

Class: HibernateUtilTest
File: src/test/java/app/config/HibernateUtilTest.java
Test methods and scope:
  - sessionFactory_and_session_opening_work
    Scope: sessionFactory and session opening work.

Class: LogManagerCoverageTest
File: src/test/java/app/config/LogManagerCoverageTest.java
Test methods and scope:
  - loggers_paths_and_clear_methods_work
    Scope: loggers paths and clear methods work.
  - demo_main_executes_without_exception
    Scope: demo main executes without exception.

Class: SessionManagerTest
File: src/test/java/app/config/SessionManagerTest.java
Test methods and scope:
  - singleton_login_logout_andCurrentUserAccess_work
    Scope: singleton login logout andCurrentUserAccess work.


PACKAGE: app.entities
----------------------------------------
Class: AppUserAdditionalTest
File: src/test/java/app/entities/AppUserAdditionalTest.java
Test methods and scope:
  - three_arg_constructor_sets_expected_fields
    Scope: three arg constructor sets expected fields.

Class: AppUserTest
File: src/test/java/app/entities/AppUserTest.java
Test methods and scope:
  - constructors_getters_setters_andToString_work
    Scope: constructors getters setters andToString work.

Class: ConfigTest
File: src/test/java/app/entities/ConfigTest.java
Test methods and scope:
  - constructors_getters_setters_andToString_work
    Scope: constructors getters setters andToString work.

Class: StudentTest
File: src/test/java/app/entities/StudentTest.java
Test methods and scope:
  - getters_setters_fullName_andToString_work
    Scope: getters setters fullName andToString work.

Class: ThesisTest
File: src/test/java/app/entities/ThesisTest.java
Test methods and scope:
  - constructor_defaults_properties_andToString_work
    Scope: constructor defaults properties andToString work.


PACKAGE: app.serial
----------------------------------------
Class: ScannerReaderTest
File: src/test/java/app/serial/ScannerReaderTest.java
Test methods and scope:
  - startScanning_no_ports_returns_without_crashing
    Scope: startScanning no ports returns without crashing.
  - startScanning_open_failure_sets_baud_and_skips_listener
    Scope: startScanning open failure sets baud and skips listener.
  - startScanning_open_success_adds_listener
    Scope: startScanning open success adds listener.
  - listener_factory_exposes_data_received_event_and_custom_handler
    Scope: listener factory exposes data received event and custom handler.
  - direct_helper_methods_execute_without_throwing
    Scope: direct helper methods execute without throwing.


PACKAGE: app.services
----------------------------------------
Class: BackupSchedulerServiceAdditionalIT
File: src/test/java/app/services/BackupSchedulerServiceAdditionalIT.java
Test methods and scope:
  - parse_time_period_and_initial_delay_internal_paths_work
    Scope: parse time period and initial delay internal paths work.
  - perform_backup_handles_missing_location_and_invalid_retention
    Scope: perform backup handles missing location and invalid retention.

Class: BackupSchedulerServiceDeepIT
File: src/test/java/app/services/BackupSchedulerServiceDeepIT.java
Test methods and scope:
  - private_backup_and_export_methods_work_with_real_files
    Scope: private backup and export methods work with real files.
  - clean_old_backups_deletes_prefixed_files_with_negative_retention
    Scope: clean old backups deletes prefixed files with negative retention.
  - perform_manual_backup_success_path_returns_backup_info
    Scope: perform manual backup success path returns backup info.
  - start_scheduler_handles_frequency_variants_and_invalid_time
    Scope: start scheduler handles frequency variants and invalid time.

Class: BackupSchedulerServiceIT
File: src/test/java/app/services/BackupSchedulerServiceIT.java
Test methods and scope:
  - manual_backup_and_scheduler_lifecycle_work_without_external_dependencies
    Scope: manual backup and scheduler lifecycle work without external dependencies.

Class: BackupSchedulerServicePathIT
File: src/test/java/app/services/BackupSchedulerServicePathIT.java
Test methods and scope:
  - backup_database_file_covers_missing_and_success_paths
    Scope: backup database file covers missing and success paths.
  - shutdown_is_idempotent_and_covers_multiple_invocations
    Scope: shutdown is idempotent and covers multiple invocations.
  - scheduled_backup_success_path_and_interrupted_shutdown_are_covered
    Scope: scheduled backup success path and interrupted shutdown are covered.
  - clean_old_backups_ioexception_and_shutdown_timeout_paths_are_covered
    Scope: clean old backups ioexception and shutdown timeout paths are covered.

Class: BackupSchedulerServiceScheduledIT
File: src/test/java/app/services/BackupSchedulerServiceScheduledIT.java
Test methods and scope:
  - scheduled_backup_method_handles_success_and_failure_paths_without_throwing
    Scope: scheduled backup method handles success and failure paths without throwing.

Class: ConfigServiceAdditionalIT
File: src/test/java/app/services/ConfigServiceAdditionalIT.java
Test methods and scope:
  - getAll_findById_save_delete_reload_and_warmup_paths_work
    Scope: getAll findById save delete reload and warmup paths work.
  - default_and_parse_fallback_branches_work
    Scope: default and parse fallback branches work.

Class: ConfigServiceDropdownAdditionalIT
File: src/test/java/app/services/ConfigServiceDropdownAdditionalIT.java
Test methods and scope:
  - dropdown_and_setting_helpers_cover_additional_branches
    Scope: dropdown and setting helpers cover additional branches.

Class: ConfigServiceIT
File: src/test/java/app/services/ConfigServiceIT.java
Test methods and scope:
  - set_get_save_and_clear_settings_work
    Scope: set get save and clear settings work.
  - dropdown_values_add_update_delete_and_deduplicate_work
    Scope: dropdown values add update delete and deduplicate work.

Class: CsvImportExportServiceIT
File: src/test/java/app/services/CsvImportExportServiceIT.java
Test methods and scope:
  - export_selected_and_combined_generate_valid_csv
    Scope: export selected and combined generate valid csv.
  - import_creates_updates_and_skips_duplicates
    Scope: import creates updates and skips duplicates.

Class: CsvImportExportStressIT
File: src/test/java/app/services/CsvImportExportStressIT.java
Test methods and scope:
  - import_large_csv_is_robust_and_within_practical_time
    Scope: import large csv is robust and within practical time.
  - export_large_csv_completes_and_contains_expected_volume
    Scope: export large csv completes and contains expected volume.
  - import_handles_malformed_lines_and_reports_errors
    Scope: import handles malformed lines and reports errors.

Class: DataInitializationServiceIT
File: src/test/java/app/services/DataInitializationServiceIT.java
Test methods and scope:
  - initializeDefaultData_createsAdmin_settings_and_dropdowns
    Scope: initializeDefaultData createsAdmin settings and dropdowns.

Class: DesktopNotificationServiceTest
File: src/test/java/app/services/DesktopNotificationServiceTest.java
Test methods and scope:
  - notify_methods_route_to_expected_notification_types
    Scope: notify methods route to expected notification types.

Class: EmailSchedulerServiceAdditionalTest
File: src/test/java/app/services/EmailSchedulerServiceAdditionalTest.java
Test methods and scope:
  - scheduler_internal_delay_parsing_and_count_paths_work
    Scope: scheduler internal delay parsing and count paths work.
  - check_and_send_emails_processes_all_categories_via_stubbed_dependencies
    Scope: check and send emails processes all categories via stubbed dependencies.

Class: EmailSchedulerServiceIT
File: src/test/java/app/services/EmailSchedulerServiceIT.java
Test methods and scope:
  - scheduler_start_stop_manual_check_and_counts_work
    Scope: scheduler start stop manual check and counts work.

Class: EmailServiceDeepIT
File: src/test/java/app/services/EmailServiceDeepIT.java
Test methods and scope:
  - no_email_address_and_template_file_paths_cover_failure_branches
    Scope: no email address and template file paths cover failure branches.
  - existing_non_pdf_template_and_direct_methods_cover_internal_call_paths
    Scope: existing non pdf template and direct methods cover internal call paths.

Class: EmailServiceInternalExecutionIT
File: src/test/java/app/services/EmailServiceInternalExecutionIT.java
Test methods and scope:
  - send_email_internal_covers_config_validation_success_attachment_and_failure_paths
    Scope: send email internal covers config validation success attachment and failure paths.

Class: EmailServiceInternalsTest
File: src/test/java/app/services/EmailServiceInternalsTest.java
Test methods and scope:
  - placeholder_replacement_and_pdf_helpers_cover_internal_paths
    Scope: placeholder replacement and pdf helpers cover internal paths.
  - test_email_with_template_handles_empty_and_missing_template_paths
    Scope: test email with template handles empty and missing template paths.
  - send_mail_message_default_and_pdf_acroform_paths_are_executed
    Scope: send mail message default and pdf acroform paths are executed.

Class: EmailServiceIT
File: src/test/java/app/services/EmailServiceIT.java
Test methods and scope:
  - disabled_or_missing_config_paths_return_expected_results
    Scope: disabled or missing config paths return expected results.
  - enabled_but_incomplete_smtp_config_fails_safely
    Scope: enabled but incomplete smtp config fails safely.
  - thesis_confirmation_methods_cover_enabled_and_direct_paths
    Scope: thesis confirmation methods cover enabled and direct paths.

Class: EmailServiceRoutingIT
File: src/test/java/app/services/EmailServiceRoutingIT.java
Test methods and scope:
  - backup_and_deadline_methods_follow_toggle_branches
    Scope: backup and deadline methods follow toggle branches.
  - registration_submission_and_direct_methods_cover_success_and_disabled_paths
    Scope: registration submission and direct methods cover success and disabled paths.
  - send_test_email_and_overload_paths_cover_success_and_failure_messages
    Scope: send test email and overload paths cover success and failure messages.

Class: FilterCriteriaCoverageTest
File: src/test/java/app/services/FilterCriteriaCoverageTest.java
Test methods and scope:
  - getters_setters_and_hasFilters_cover_all_fields
    Scope: getters setters and hasFilters cover all fields.

Class: FilterCriteriaTest
File: src/test/java/app/services/FilterCriteriaTest.java
Test methods and scope:
  - hasFilters_falseWhenAllFieldsNull
    Scope: hasFilters falseWhenAllFieldsNull.
  - hasFilters_trueWhenOneFilterSet
    Scope: hasFilters trueWhenOneFilterSet.
  - hasFilters_true_for_each_supported_filter_field
    Scope: hasFilters true for each supported filter field.

Class: FullTextSearchServiceIT
File: src/test/java/app/services/FullTextSearchServiceIT.java
Test methods and scope:
  - initialize_search_rebuild_and_stats_paths_work
    Scope: initialize search rebuild and stats paths work.

Class: OptimizedThesisServiceIT
File: src/test/java/app/services/OptimizedThesisServiceIT.java
Test methods and scope:
  - paginated_search_filters_sort_and_uniques_work
    Scope: paginated search filters sort and uniques work.
  - paginated_search_supports_boolean_date_and_sort_field_combinations
    Scope: paginated search supports boolean date and sort field combinations.

Class: QRScannerServiceAdditionalTest
File: src/test/java/app/services/QRScannerServiceAdditionalTest.java
Test methods and scope:
  - availability_connect_disconnect_and_status_paths_work_without_hardware
    Scope: availability connect disconnect and status paths work without hardware.

Class: QRScannerServiceCoverageTest
File: src/test/java/app/services/QRScannerServiceCoverageTest.java
Test methods and scope:
  - singleton_and_nonempty_port_list_paths_work
    Scope: singleton and nonempty port list paths work.
  - connect_success_path_including_formatted_port_name_and_existing_connection
    Scope: connect success path including formatted port name and existing connection.
  - connect_handles_not_found_open_failure_and_exception_paths
    Scope: connect handles not found open failure and exception paths.
  - disconnect_open_and_noop_paths_reset_state_correctly
    Scope: disconnect open and noop paths reset state correctly.
  - listener_and_data_buffer_paths_cover_callback_and_no_callback_branches
    Scope: listener and data buffer paths cover callback and no callback branches.
  - base_seam_wrappers_execute_without_requiring_real_hardware
    Scope: base seam wrappers execute without requiring real hardware.
  - decode_null_input_covers_exception_fallback_branches
    Scope: decode null input covers exception fallback branches.
  - base_runOnFxThread_and_getSerialPorts_execute_on_initialized_fx_runtime
    Scope: base runOnFxThread and getSerialPorts execute on initialized fx runtime.

Class: QRScannerServiceHardwareTest
File: src/test/java/app/services/QRScannerServiceHardwareTest.java
Test methods and scope:
  - reports_physical_serial_ports_when_hardware_tests_enabled
    Scope: reports physical serial ports when hardware tests enabled.
  - connects_to_configured_physical_scanner_port_when_available
    Scope: connects to configured physical scanner port when available.

Class: QRScannerServiceTest
File: src/test/java/app/services/QRScannerServiceTest.java
Test methods and scope:
  - decode_and_data_buffer_paths_work_without_javafx_runtime
    Scope: decode and data buffer paths work without javafx runtime.

Class: SearchResultTest
File: src/test/java/app/services/SearchResultTest.java
Test methods and scope:
  - paginationMetadata_isCalculatedCorrectly
    Scope: paginationMetadata isCalculatedCorrectly.
  - paginationMetadata_handlesFirstAndLastPage
    Scope: paginationMetadata handlesFirstAndLastPage.

Class: StudentServiceAdditionalIT
File: src/test/java/app/services/StudentServiceAdditionalIT.java
Test methods and scope:
  - count_and_getPage_cover_keyword_and_default_sort_branches
    Scope: count and getPage cover keyword and default sort branches.

Class: StudentServiceIT
File: src/test/java/app/services/StudentServiceIT.java
Test methods and scope:
  - save_find_search_count_page_and_delete_work
    Scope: save find search count page and delete work.

Class: StudentServiceMapSortFieldTest
File: src/test/java/app/services/StudentServiceMapSortFieldTest.java
Test methods and scope:
  - mapSortField_covers_all_declared_ui_mappings
    Scope: mapSortField covers all declared ui mappings.

Class: StudentServiceMoreIT
File: src/test/java/app/services/StudentServiceMoreIT.java
Test methods and scope:
  - getAll_findById_and_missing_lookup_paths_work
    Scope: getAll findById and missing lookup paths work.

Class: ThesisSearchFilterTest
File: src/test/java/app/services/ThesisSearchFilterTest.java
Test methods and scope:
  - hasActiveFilters_falseByDefault
    Scope: hasActiveFilters falseByDefault.
  - hasActiveFilters_trueWhenAnyFilterPresent
    Scope: hasActiveFilters trueWhenAnyFilterPresent.
  - sortingDefaults_areStable
    Scope: sortingDefaults areStable.
  - hasActiveFilters_true_for_each_supported_filter_field
    Scope: hasActiveFilters true for each supported filter field.

Class: ThesisServiceFilterCoverageIT
File: src/test/java/app/services/ThesisServiceFilterCoverageIT.java
Test methods and scope:
  - advanced_filter_conditions_cover_multiple_query_branches
    Scope: advanced filter conditions cover multiple query branches.

Class: ThesisServiceIT
File: src/test/java/app/services/ThesisServiceIT.java
Test methods and scope:
  - crud_lookup_and_basic_search_methods_work
    Scope: crud lookup and basic search methods work.
  - fulltext_pagination_filters_count_and_sort_work
    Scope: fulltext pagination filters count and sort work.
  - emailFlags_dashboard_upcoming_overdue_and_dateRange_work
    Scope: emailFlags dashboard upcoming overdue and dateRange work.

Class: ThesisServiceMapSortFieldTest
File: src/test/java/app/services/ThesisServiceMapSortFieldTest.java
Test methods and scope:
  - mapSortField_covers_all_declared_ui_mappings
    Scope: mapSortField covers all declared ui mappings.

Class: UserServiceAdditionalIT
File: src/test/java/app/services/UserServiceAdditionalIT.java
Test methods and scope:
  - update_methods_for_missing_user_ids_return_false
    Scope: update methods for missing user ids return false.
  - resetPassword_throws_for_unknown_or_unconfigured_email
    Scope: resetPassword throws for unknown or unconfigured email.

Class: UserServiceIT
File: src/test/java/app/services/UserServiceIT.java
Test methods and scope:
  - register_authenticate_changePassword_and_query_methods_work
    Scope: register authenticate changePassword and query methods work.
  - update_username_email_and_password_work_with_uniqueness_checks
    Scope: update username email and password work with uniqueness checks.

Class: UserServiceMoreIT
File: src/test/java/app/services/UserServiceMoreIT.java
Test methods and scope:
  - update_delete_and_lookup_edge_paths_work
    Scope: update delete and lookup edge paths work.

Class: UserServiceResetFlowIT
File: src/test/java/app/services/UserServiceResetFlowIT.java
Test methods and scope:
  - resetPassword_updates_password_and_allows_login_with_new_value
    Scope: resetPassword updates password and allows login with new value.
  - resetPassword_throws_when_provided_email_does_not_match_registered_email
    Scope: resetPassword throws when provided email does not match registered email.
  - resetPassword_throws_wrapped_message_when_email_send_fails
    Scope: resetPassword throws wrapped message when email send fails.


PACKAGE: app.ui.history
----------------------------------------
Class: EditHistoryManagerTest
File: src/test/java/app/ui/history/EditHistoryManagerTest.java
Test methods and scope:
  - execute_undo_redo_and_descriptions_work
    Scope: execute undo redo and descriptions work.
  - clear_and_capacity_limits_behaveAsExpected
    Scope: clear and capacity limits behaveAsExpected.

Class: FieldEditCommandTest
File: src/test/java/app/ui/history/FieldEditCommandTest.java
Test methods and scope:
  - execute_and_undo_applyValues_andDescription
    Scope: execute and undo applyValues andDescription.
  - execute_and_undo_workWithoutUpdateCallback
    Scope: execute and undo workWithoutUpdateCallback.


PACKAGE: app.utils
----------------------------------------
Class: ValidationUtilsAdditionalTest
File: src/test/java/app/utils/ValidationUtilsAdditionalTest.java
Test methods and scope:
  - phone_name_alnum_and_postal_validations_cover_remaining_paths
    Scope: phone name alnum and postal validations cover remaining paths.

Class: ValidationUtilsTest
File: src/test/java/app/utils/ValidationUtilsTest.java
Test methods and scope:
  - sanitize_removesControlAndInvisibleCharacters
    Scope: sanitize removesControlAndInvisibleCharacters.
  - sanitizeEmail_trimsLowersAndRemovesSpaces
    Scope: sanitizeEmail trimsLowersAndRemovesSpaces.
  - emailValidation_handlesValidAndInvalidValues
    Scope: emailValidation handlesValidAndInvalidValues.
  - studentIdValidation_supportsUnicodeAndRejectsShort
    Scope: studentIdValidation supportsUnicodeAndRejectsShort.
  - dateValidation_checksPastFutureAndRanges
    Scope: dateValidation checksPastFutureAndRanges.
  - thesisAndTextValidation_appliesLengthRules
    Scope: thesisAndTextValidation appliesLengthRules.


NOTES
-----
- Integration tests (IT) cover service/database interactions with H2/Hibernate.
- Unit tests cover utility logic, entities, mapper/sort helpers, and branch edges.
- QR scanner tests are split into deterministic no-hardware tests and optional hardware checks.
- Main startup and JavaFX lifecycle methods are covered by dedicated tests.

```

