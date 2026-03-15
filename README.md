# Thesis Management Tool (TMT)

**Team of 3 Developers**  
University of Marburg - Software Engineering Project

---

## 📋 Overview

### Task Definition
The Thesis Management Tool (TMT) is a desktop application designed to streamline and automate the administration of bachelor's and master's thesis registrations at the University of Marburg's Computer Science department (Prüfungsbüro). The system addresses the challenge of managing thesis records across multiple independent workstations that need to merge data into a master record-keeping system.

### Topic
Development of a JavaFX-based thesis management system with:
- Student and thesis record management
- QR code scanning for quick data entry
- Automated email notifications for deadlines and submissions
- CSV import/export and Entire DB Backup
- Advanced search, sort, filter, and full-text search capabilities
- Operable from multiple independent workstations

---

## 🎯 Requirements

### Functional Requirements
- **Thesis Tracking**: Complete lifecycle management from registration to completion
- **Email Automation**: Registration confirmations, deadline reminders, submission acknowledgments with document support
- **QR Scanning**: Serial port integration for QR code scanner input
- **Data Import/Export**: CSV-based bulk operations with duplicate detection
- **Search & Filter**: Full-text search (H2), advanced filtering, pagination
- **Dashboard**: Real-time thesis data statistics and upcoming deadline information
- **Audit Trail**: undo/redo functionality and Grid inline record edit

### Non-Functional Requirements
- **Performance**: Handle 10,000+ records with <2s query response time
- **Usability**: Intuitive UI and grid with inline record editing features
- **Reliability**: Database integrity with transaction support
- **Scalability**: Prepared for migration to MySQL/PostgreSQL
- **Maintainability**: Clean architecture with service layer separation

### Technical Requirements
- Java 21
- JavaFX 21.0.1
- Hibernate 6.4.8 (ORM)
- H2 Database 2.2.224 (embedded)
- Maven build system
- Git version control

### Installer Build Commands

Run the installer script for your current platform from the project root:

- **Linux (.deb)**: `./scripts/package-linux.sh`
- **Windows (.exe)**: `scripts\package-windows.bat` (run on Windows CMD)
- **macOS (.dmg)**: `./scripts/package-macos.sh` (run on macOS)

Installer icon files used by each platform script:

- **Linux**: `src/main/resources/icons/philipps-blue-installer.png`
- **Windows**: `src/main/resources/icons/philipps-blue.ico`
- **macOS**: `src/main/resources/icons/philipps-blue.icns`

Linux launcher/dock mapping note:

- The Linux package build also patches the generated desktop entries to include
  `StartupWMClass=app.Main` and `X-GNOME-WMClass=app.Main`.
- This aligns GNOME dock grouping with the JavaFX window class so the installed app
  uses the branded launcher/icon instead of a generic Java entry.
- After installing a new `.deb`, unpin old launcher entries and re-pin once.

---

## 👥 Management

### Team Structure
**Total Team Members**: 3

| Role | Responsibilities |
|------|------------------|
| **Backend Developer** | Database design, Hibernate entities, service layer, email scheduler, backup system |
| **Frontend Developer** | JavaFX UI design, FXML layouts, controllers, dialogs, CSS styling, user interaction |
| **QA & DevOps** | Testing and deployment pipeline configuration |

### Distribution of Tasks

#### Phase 1: Foundation & Setup (Weeks 1-4)
- **Backend**: Requirements analysis, database schema design, Hibernate configuration, entity models, basic CRUD services, validation logic
- **Frontend**: UI/UX mockups, wireframes, JavaFX setup, main window layout, navigation system, login screen, user management UI
- **QA & DevOps**: Maven build setup, Git workflow establishment, development environment configuration, H2 database setup, testing framework, documentation templates, code review process

#### Phase 2: Core Features (Weeks 5-8)
- **Backend**: Email service integration, SMTP configuration, thesis management service, composite key implementation, search service, filter logic, notification service
- **Frontend**: Student grid view with inline editing, thesis grid view, add/edit dialogs, filter panels, search UI, dashboard design, statistics widgets
- **QA & DevOps**: CSV export/import modules, duplicate detection, full-text search setup, unit tests, integration tests, performance testing, bug tracking

#### Phase 3: Advanced Features (Weeks 9-12)
- **Backend**: Scheduler service, background jobs, backup automation, data migration tools, transaction management, error handling, optimization, caching strategy
- **Frontend**: History tracking UI, undo/redo functionality, advanced filters, export dialogs, settings panel, configuration UI, accessibility features, keyboard navigation
- **QA & DevOps**: QR scanner integration, serial port testing, load testing, performance optimization, end-to-end testing, regression tests, security testing, deployment scripts

#### Phase 4: Testing, Polish & Deployment (Weeks 13-16)
- **Backend**: Bug fixes, performance tuning, database optimization, query tuning, code cleanup, deployment support, hotfix preparation
- **Frontend**: UI polish, responsive design, error handling, user feedback integration, final UI tweaks, help system, demo preparation, training materials
- **QA & DevOps**: User acceptance testing, integration fixes, smoke tests, documentation finalization, user manual, final deployment, post-deployment monitoring

### Development Process
- **Methodology**: Agile/Scrum with 2-week sprints
- **Version Control**: Git with feature branches (main, develop, feature/*)
- **Code Reviews**: Pull requests require 1 approval before merge
- **Meetings**: 
  - **Daily standups**: 15 minutes/day (Monday-Friday) - Status updates, blockers
  - **Sprint planning**: 2 hours every 2 weeks - Task breakdown, estimation
  - **Sprint retrospective**: 1.5 hours every 2 weeks - Process improvement
  - **Technical discussions**: 1 hour/week - Architecture, design decisions
  - **Phase reviews**: 1.5-2 hours per phase - Demo, feedback, planning
  - **Ad-hoc discussions**: As needed for urgent issues
- **Communication**: Discord for daily coordination, GitHub Issues for task tracking
- **Total Meeting Time**: ~7 hours/week for the team (20-25 hours/week per developer including dev work)

---

## 🔧 Implementation

### Technical Framework

#### Architecture
```
┌─────────────────────────────────────────┐
│          Presentation Layer             │
│  (JavaFX Controllers, FXML, Dialogs)    │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│          Service Layer                  │
│  (Business Logic, Validation, Email)    │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│          Data Access Layer              │
│  (Hibernate ORM, Repository Pattern)    │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│          Database Layer                 │
│  (H2 Embedded Database)                 │
└─────────────────────────────────────────┘
```

#### Technology Stack
- **UI**: JavaFX 21 with FXML and CSS
- **ORM**: Hibernate 6.4.8 with Jakarta Persistence API
- **Database**: H2 2.2.224 (file-based, MV_STORE)
- **Email**: Jakarta Mail 2.0.1 with SMTP
- **Serial I/O**: jSerialComm 2.10.3 for QR scanner
- **Logging**: Log4j 2.21.1
- **Build**: Maven 3.x

#### Database Schema
**Core Tables**:
<!-- - `students`: Student master data (student_id, name, degree, field_of_study) -->
- `thesis`: Thesis records (composite key: student_id + degree + start_date)
- `app_user`: User accounts with role-based access
- `config`: Application configuration (email settings, scheduler)

**Indexes**:
- Primary keys on all tables
<!-- - Foreign key indexes for joins -->
- Full-text indexes on searchable fields (H2 FTS)
- Composite index on (student_id, degree, start_date)

### Previous Requirements

#### MVP (Minimum Viable Product) ✅
- [x] Student CRUD operations
- [x] Thesis CRUD operations
- [x] Basic search and filter
- [x] CSV export
- [x] User authentication
- [x] Dashboard with statistics

#### Mandatory Features ✅
- [x] Email notifications (registration, deadline, submission)
- [x] CSV import with duplicate detection
- [x] Full-text search
- [x] Advanced filtering and pagination
- [x] undo/redo
- [x] 
- [x] Automated deadline email scheduler
QR code scanning
Multi-language support (planned)

#### Optional Features ⏳
- [x] QR code scanning
- [x] Automated backup scheduler
- [x] Desktop notifications
Role-based access control (Admin, User, Guest)
- [ ] PDF report generation
- [ ] Multi-language support (planned)
- [ ] Database migration to MySQL/PostgreSQL (planned)

---

## 📅 Planning

### Time Planning

#### Development Timeline (16 Weeks / 4 Months)

**Phase 1: Foundation & Setup (Weeks 1-4)**
| Week | Backend | Frontend | QA & DevOps |
|------|---------|----------|-------------|
| 1 | Requirements analysis (8h)<br>Database schema design (8h) | UI/UX mockups (8h)<br>Wireframes (8h) | Maven setup (6h)<br>Git workflow (6h)<br>Dev environment (4h) |
| 2 | Hibernate configuration (10h)<br>Entity design (10h) | JavaFX project setup (8h)<br>CSS framework (8h) | H2 database setup (6h)<br>Testing framework (6h) |
| 3 | Student entity & service (12h)<br>Thesis entity & service (12h) | Main window layout (10h)<br>Navigation (10h) | Documentation templates (8h)<br>Build scripts (6h) |
| 4 | Basic CRUD operations (10h)<br>Validation logic (6h)<br>**Bug fixes (4h)** | Login screen (8h)<br>User management UI (6h)<br>**UI refinement (4h)** | Integration testing (8h)<br>Code review (4h)<br>**Buffer time (4h)** |

**Phase 2: Core Features (Weeks 5-8)**
| Week | Backend | Frontend | QA & DevOps |
|------|---------|----------|-------------|
| 5 | Email service integration (12h)<br>SMTP configuration (6h)<br>**Bug fixes (2h)** | Student grid view (10h)<br>Inline editing (8h)<br>**UI polish (2h)** | CSV export module (8h)<br>Unit tests (6h)<br>**Testing buffer (2h)** |
| 6 | Thesis service (12h)<br>Composite key logic (6h)<br>**Bug fixes (2h)** | Thesis grid view (10h)<br>Add/edit dialogs (8h)<br>**UI rework (2h)** | CSV import module (8h)<br>Duplicate detection (6h)<br>**Integration tests (4h)** |
| 7 | Search service (10h)<br>Filter logic (8h)<br>**Performance fixes (2h)** | Filter panels (10h)<br>Search UI (6h)<br>**UX improvements (4h)** | Full-text search (8h)<br>Performance tests (6h)<br>**Bug tracking (4h)** |
| 8 | Email templates (6h)<br>Notification service (8h)<br>**Backend polish (4h)<br>Bug fixes (2h)** | Dashboard design (8h)<br>Statistics widgets (6h)<br>**UI refinement (4h)<br>Responsive fixes (2h)** | Integration tests (8h)<br>Bug tracking (4h)<br>**Phase 2 review (4h)<br>Buffer time (2h)** |

**Phase 3: Advanced Features (Weeks 9-12)**
| Week | Backend | Frontend | QA & DevOps |
|------|---------|----------|-------------|
| 9 | Scheduler service (12h)<br>Background jobs (6h)<br>**Bug fixes (2h)** | History tracking UI (8h)<br>Undo/redo (8h)<br>**UI polish (4h)** | QR scanner integration (10h)<br>Serial port testing (4h)<br>**Hardware testing (4h)** |
| 10 | Backup automation (10h)<br>Data migration (8h)<br>**Error handling (2h)** | Advanced filters (8h)<br>Export dialogs (6h)<br>**UI rework (4h)<br>Usability fixes (2h)** | Load testing (8h)<br>Performance optimization (6h)<br>**Regression tests (4h)** |
| 11 | Transaction mgmt (8h)<br>Error handling (6h)<br>**Bug fixes (4h)<br>Code review (2h)** | Settings panel (8h)<br>Configuration UI (6h)<br>**UI consistency fixes (4h)<br>Layout improvements (2h)** | End-to-end testing (8h)<br>Regression tests (6h)<br>**Security audit (4h)** |
| 12 | Optimization (8h)<br>Caching (6h)<br>**Performance tuning (4h)<br>Bug fixes (2h)** | Accessibility (8h)<br>Keyboard nav (6h)<br>**Final UI polish (4h)<br>Cross-platform fixes (2h)** | Deployment scripts (6h)<br>**Bug fixes (6h)<br>Phase 3 review (4h)<br>Buffer time (2h)** |

**Phase 4: Testing, Polish & Deployment (Weeks 13-16)**
| Week | Backend | Frontend | QA & DevOps |
|------|---------|----------|-------------|
| 13 | **Major bug fixes (10h)**<br>Performance tuning (6h)<br>Code cleanup (4h) | **UI bug fixes (8h)**<br>**Visual polish (6h)**<br>Error dialogs (4h)<br>**Responsive design fixes (2h)** | User acceptance testing (10h)<br>**Bug verification (6h)**<br>Test report (4h) |
| 14 | **Critical bug fixes (8h)**<br>Database optimization (6h)<br>Query tuning (4h)<br>**Edge case handling (2h)** | **UI rework based on feedback (8h)**<br>**Usability improvements (6h)**<br>**Visual consistency (4h)**<br>Help tooltips (2h) | **Integration bug fixes (8h)**<br>Smoke tests (6h)<br>**Regression testing (4h)** |
| 15 | **Final bug fixes (8h)**<br>**Hotfix preparation (6h)**<br>Code cleanup (4h)<br>**Buffer for critical issues (2h)** | **Final UI tweaks (8h)**<br>**Polish & animations (4h)**<br>Help system (4h)<br>**Last-minute fixes (4h)** | Documentation (8h)<br>User manual (6h)<br>**Final testing (4h)<br>Bug verification (2h)** |
| 16 | Deployment support (6h)<br>**Production fixes (6h)**<br>**Monitoring setup (4h)<br>Emergency buffer (4h)** | Demo preparation (6h)<br>Training materials (4h)<br>**UI final review (4h)<br>Polish buffer (4h)** | Final deployment (8h)<br>**Post-deployment monitoring (6h)**<br>**Hotfix readiness (4h)<br>Handover (2h)** |

**Total Effort**: ~1,800 hours (~367h per developer over 4 months)

**Time Allocation Breakdown**:
- **Core Development**: 60% (~660 hours)
- **Bug Fixing**: 15% (~165 hours)
- **UI Polish & Rework**: 10% (~110 hours)
- **Meetings & Planning**: 10% (~110 hours)
- **Buffer & Contingency**: 5% (~55 hours)

**Meeting Time Breakdown** (per 4-month project):
- **Daily Standups**: 15 min/day × 5 days × 16 weeks = 20 hours
- **Sprint Planning**: 2 hours every 2 weeks × 8 sprints = 16 hours
- **Sprint Retrospectives**: 1.5 hours every 2 weeks × 8 sprints = 12 hours
- **Technical Discussions**: 1-2 hours/week × 16 weeks = 24 hours
- **Phase Review Meetings**: 1.5-2 hours per phase × 4 phases = 7 hours
- **UAT & Demo Preparation**: 8 hours in final phase
- **Ad-hoc Meetings & Planning**: ~23 hours buffer
- **Total Meeting Time**: ~110 hours (~7h per week for the team)

#### Availability Planning
- **Average**: 23 hours/week per developer (increased to include meetings)
- **Total Duration**: 16 weeks (4 months)
- **Peak Workload**: 27 hours/week during Phase 3 (Weeks 9-12)
- **Light Periods**: 18 hours/week during Phase 1 (learning curve)
- **Bug Fixing Allocation**: 15% of total time (~3.5 hours/week per developer)
- **UI Polish & Rework**: 10% of total time (~2.3 hours/week per developer)
- **Meetings & Coordination**: 10% of total time (~2.3 hours/week per developer)
- **Buffer Time**: 5% of total time (~1.2 hours/week per developer)
- **Contingency Reserve**: 20% overall buffer for unexpected scope changes and critical issues

**Weekly Time Distribution** (per developer):
- Core Development: 14 hours/week
- Bug Fixes & Polish: 3.5 hours/week
- Meetings & Planning: 2.3 hours/week
- Code Review & Testing: 2 hours/week
- Buffer Time: 1.2 hours/week

**Meeting Schedule**:
- **Daily Standups**: 15 minutes/day (Monday-Friday) = 1.25h/week
- **Sprint Planning**: 2 hours every 2 weeks = 1h/week average
- **Sprint Retrospective**: 1.5 hours every 2 weeks = 0.75h/week average
- **Technical Discussions**: 1 hour/week (ad-hoc)
- **Phase Reviews**: Scheduled at end of each phase (Weeks 4, 8, 12, 16)

#### Cost Estimation (Academic Project)
- **Development**: 1,100 hours total effort
  - Backend Developer: 367 hours (including 37h meetings)
  - Frontend Developer: 367 hours (including 37h meetings)
  - QA & DevOps: 367 hours (including 36h meetings)
- **Meeting Time**: 110 hours total (distributed across team)
- **Duration**: 16 weeks (4 months)
- **Average Commitment**: 23 hours/week per developer
- **Hardware**: €0 (using university lab equipment)
- **Software**: €0 (open-source stack)
- **Infrastructure**: €0 (embedded database, local deployment)
- **Total Cost**: Academic project (no monetary cost)

### Risks

| Risk | Probability | Impact | Mitigation |
| QR scanner hardware compatibility | High | Medium | Test with multiple scanner models early, allocate 1 week buffer for hardware issues |
| Email delivery reliability | Medium | Medium | Implement retry logic and error logging, test with multiple SMTP providers |
| Data duplication during merge | High | High | Implement composite key validation and duplicate detection, allocate dedicated testing time |
| **Scope creep** | **High** | **High** | **Strict change management process, 20% buffer time, feature freeze after Week 12** |
| Team member unavailability | Medium | Medium | Cross-training and documentation, buffer time for handoffs |
| Performance with 10M+ records | Low | High | Early load testing in Week 10-12, dedicated optimization time in Phase 4 |
| UI complexity and usability | Medium | Medium | User testing with Prüfungsbüro staff, iterative UI rework in Weeks 14-15 |
| **Integration issues** | **Medium** | **High** | **Continuous integration from Week 2, dedicated integration testing in Weeks 11-12, 8h buffer per phase** |
| **Critical bugs late in project** | **Medium** | **High** | **Dedicated bug fixing time in Phase 4 (Weeks 13-16), emergency buffer in Week 16**

| Risk | Probability | Impact | Mitigation |
|------|-------------|--------|------------|
| Database migration complexity | Medium | High | Start with H2, design schema to be DB-agnostic |
| QR scanner hardware compatibility | High | Medium | Test with multiple scanner models early |
| Email delivery reliability | Medium | Medium | Implement retry logic and error logging |
| Data duplication during merge | High | High | Implement composite key validation and duplicate detection |
| Performance with 10M+ records | Low | High | Early load testing and index optimization |
| UI complexity and usability | Medium | Medium | User testing with Prüfungsbüro staff |

### Quality Assurance

#### Testing Strategy
- **Unit Tests**: JUnit 5 for service layer (target: 70% coverage)
- **Integration Tests**: Database operations and email sending
- **UI Tests**: Manual testing with test cases
- **Performance Tests**: Load testing with 50,000+ records
- **User Acceptance Testing**: With Prüfungsbüro staff

#### Code Quality
- **Code Reviews**: Mandatory for all pull requests
- **Documentation**: Javadoc

#### Continuous Integration
- **Build**: Maven clean compile on every commit
- **Tests**: Automated test execution on pull requests

---

## 🎯 Goals Until Next Milestone Meeting

### Milestone 1: Foundation Complete (End of Week 4)

#### Backend Goals
- [x] Complete all CRUD services for Student and Thesis entities
- [ ] **Fix database connection edge cases**
- [ ] **Allocate 4h buffer for unexpected backend issues**

#### Frontend Goals
- [x] Complete student and thesis grid views with inline editing
- [x] Implement all add/edit dialogs with validation
- [x] Create dashboard with real-time statistics
- [ ] Add keyboard shortcuts for common operations
- [ ] Implement accessibility features (tab navigation, screen reader support)
- [ ] **UI consistency review and fixes (4h)**
- [ ] **Responsive layout adjustments (4h)**
- [ ] **Buffer time for UI rework based on feedback (4h)**

#### Integration Goals
- [x] CSV import/export fully functional
- [x] QR scanner integration complete
- [x] Full-text search working with H2
- [ ] Performance testing with 10,000 records
- [ ] Deploy alpha version for user testing
- [ ] **Integration bug fixes (6h)**
- [ ] **Cross-platform testing and fixes (4h)**
- [ ] **Buffer for testing issues (4h)**

#### Documentation Goals
- [ ] User manual (first draft)
- [ ] Installation guide
- [ ] Database schema diagram
- [ ] **Known issues and workarounds document**

#### Demo Preparation
- [ ] Prepare demo dataset (100 students, 200 theses)
- [ ] Create demo script showcasing key features
- [ ] Prepare presentation slides
- [ ] Record demo video (backup)
- [ ] **Prepare bug fix showcase for transparency**

**Total Buffer Time for Milestone 1**: 26 hours (distributed across all teams
- [ ] Prepare demo dataset (100 students, 200 theses)
- [ ] Create demo script showcasing key features
- [ ] Prepare presentation slides
- [ ] Record demo video (backup)

---

**Last Updated**: January 2026  
**Project Status**: Active Development  
**Current Version**: 1.0  
**Project Duration**: 16 weeks (4 months)  
**Next Milestone**: Milestone 1 - Foundation Complete (End of Week 4)


