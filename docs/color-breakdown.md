# App Color Breakdown

Source: src/main/resources/styles/main.css and inline styles in src/main/resources/ui/*.fxml

## CSS Selector Color Rules

| Selector | Property | Value |
|---|---|---|
| .header-bar | -fx-background-color | linear-gradient(to bottom, #2c3e50, #34495e) |
| .header-bar | -fx-border-color | #1a252f |
| .app-title | -fx-text-fill | white |
| .menu-toggle-btn | -fx-background-color | transparent |
| .menu-toggle-btn | -fx-text-fill | white |
| .menu-toggle-btn:hover | -fx-background-color | rgba(255, 255, 255, 0.1) |
| .header-btn | -fx-background-color | transparent |
| .header-btn | -fx-text-fill | white |
| .header-btn:hover | -fx-background-color | rgba(255, 255, 255, 0.1) |
| .sidebar | -fx-background-color | #004899 |
| .sidebar | -fx-border-color | #1a252f |
| .logo-label | -fx-text-fill | white |
| .sidebar-section-title | -fx-text-fill | #bdc3c7 |
| .sidebar-btn | -fx-background-color | transparent |
| .sidebar-btn | -fx-text-fill | #ecf0f1 |
| .sidebar-btn:hover | -fx-background-color | rgba(52, 152, 219, 0.2) |
| .sidebar-btn:hover | -fx-text-fill | white |
| .sidebar-btn-active | -fx-background-color | rgba(52, 152, 219, 0.2) |
| .sidebar-btn-active | -fx-text-fill | white |
| .sidebar-btn-active | -fx-border-color | #3498db |
| .sidebar-btn.sidebar-btn-active:hover | -fx-background-color | rgba(52, 152, 219, 0.2) |
| .sidebar-btn.sidebar-btn-active:hover | -fx-border-color | #3498db |
| .sidebar-btn-secondary | -fx-background-color | transparent |
| .sidebar-btn-secondary | -fx-text-fill | #95a5a6 |
| .sidebar-btn-secondary:hover | -fx-background-color | rgba(149, 165, 166, 0.2) |
| .sidebar-btn-secondary:hover | -fx-text-fill | #bdc3c7 |
| .content-area | -fx-background-color | #ffffff |
| .content-title | -fx-text-fill | #2c3e50 |
| .search-field | -fx-background-color | white |
| .search-field | -fx-border-color | #dee2e6 |
| .search-field:focused | -fx-border-color | #3498db |
| .search-field:focused | -fx-effect | dropshadow(gaussian, rgba(52, 152, 219, 0.3), 5, 0, 0, 0) |
| .primary-btn | -fx-background-color | linear-gradient(to bottom, #3498db, #2980b9) |
| .primary-btn | -fx-text-fill | white |
| .primary-btn | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.1), 2, 0, 0, 1) |
| .primary-btn:hover | -fx-background-color | linear-gradient(to bottom, #2980b9, #21618c) |
| .primary-btn:hover | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.2), 4, 0, 0, 2) |
| .primary-btn:pressed | -fx-background-color | #1f4e79 |
| .settings-action-btn | -fx-background-color | linear-gradient(to bottom, #3498db, #2980b9) |
| .settings-action-btn | -fx-text-fill | white |
| .settings-action-btn | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.1), 2, 0, 0, 1) |
| .settings-action-btn:hover | -fx-background-color | linear-gradient(to bottom, #2980b9, #21618c) |
| .settings-action-btn:hover | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.2), 4, 0, 0, 2) |
| .settings-action-btn:pressed | -fx-background-color | #1f4e79 |
| .settings-manage-btn | -fx-background-color | linear-gradient(to bottom, #6cbc48, #6fc33b) |
| .settings-manage-btn | -fx-text-fill | white |
| .settings-manage-btn | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.1), 2, 0, 0, 1) |
| .settings-manage-btn:hover | -fx-background-color | linear-gradient(to bottom, #3fab2a, #34b939) |
| .settings-manage-btn:hover | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.2), 4, 0, 0, 2) |
| .settings-manage-btn:pressed | -fx-background-color | #047857 |
| .settings-utility-btn | -fx-background-color | linear-gradient(to bottom, #3498db, #2980b9) |
| .settings-utility-btn | -fx-text-fill | white |
| .settings-utility-btn | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.1), 2, 0, 0, 1) |
| .settings-utility-btn:hover | -fx-background-color | linear-gradient(to bottom, #2980b9, #21618c) |
| .settings-utility-btn:hover | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.2), 4, 0, 0, 2) |
| .settings-utility-btn:pressed | -fx-background-color | #1f4e79 |
| .primary-button | -fx-background-color | linear-gradient(to bottom, #3498db, #2980b9) |
| .primary-button | -fx-text-fill | white |
| .primary-button | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.1), 2, 0, 0, 1) |
| .primary-button:hover | -fx-background-color | linear-gradient(to bottom, #2980b9, #21618c) |
| .primary-button:hover | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.2), 4, 0, 0, 2) |
| .primary-button:pressed | -fx-background-color | #1f4e79 |
| .secondary-btn | -fx-background-color | linear-gradient(to bottom, #7bbd11, #94cd18) |
| .secondary-btn | -fx-text-fill | white |
| .secondary-btn | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.1), 2, 0, 0, 1) |
| .secondary-btn:hover | -fx-background-color | linear-gradient(to bottom, #3fab2a, #34b939) |
| .secondary-btn:hover | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.2), 4, 0, 0, 2) |
| .secondary-btn:pressed | -fx-background-color | #047857 |
| .main-table | -fx-background-color | white |
| .main-table | -fx-border-color | #dee2e6 |
| .main-table | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.1), 5, 0, 0, 2) |
| .main-table .column-header-background | -fx-background-color | linear-gradient(to bottom, #f1f3f4, #e9ecef) |
| .main-table .column-header-background | -fx-border-color | #dee2e6 |
| .main-table .column-header | -fx-text-fill | #495057 |
| .main-table .table-row-cell | -fx-background-color | white |
| .main-table .table-row-cell | -fx-border-color | #f8f9fa |
| .main-table .table-row-cell:hover | -fx-background-color | #f8f9fa |
| .main-table .table-row-cell:selected | -fx-background-color | rgba(52, 152, 219, 0.1) |
| .main-table .table-row-cell:selected | -fx-border-color | #3498db |
| .status-bar | -fx-background-color | linear-gradient(to bottom, #e9ecef, #dee2e6) |
| .status-bar | -fx-border-color | #adb5bd |
| .status-bar | -fx-text-fill | #6c757d |
| .scroll-bar | -fx-background-color | transparent |
| .scroll-bar .track | -fx-background-color | #ffffff |
| .scroll-bar .thumb | -fx-background-color | #adb5bd |
| .scroll-bar .thumb:hover | -fx-background-color | #6c757d |
| .separator .line | -fx-border-color | rgba(255, 255, 255, 0.1) |
| .edge-to-edge | -fx-background-color | transparent |
| .edge-to-edge > .viewport | -fx-background-color | transparent |
| .edge-to-edge .content | -fx-background-color | transparent |
| .tooltip | -fx-background-color | #2c3e50 |
| .tooltip | -fx-text-fill | white |
| .dashboard-greeting | -fx-text-fill | #2c3e50 |
| .greeting-subtitle | -fx-text-fill | #7f8c8d |
| .dashboard-tile | -fx-background-color | #ffffff |
| .dashboard-tile | -fx-border-color | #f3f4f6 |
| .dashboard-tile | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.03), 10, 0, 0, 1) |
| .dashboard-tile:hover | -fx-border-color | #e5e7eb |
| .dashboard-tile:hover | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.08), 20, 0, 0, 4) |
| .clickable-tile:hover | -fx-background-color | #f8fafc |
| .clickable-tile:hover | -fx-border-color | #3498db |
| .clickable-tile:hover | -fx-effect | dropshadow(gaussian, rgba(52, 152, 219, 0.15), 20, 0, 0, 4) |
| .clickable-tile:pressed | -fx-background-color | #f1f5f9 |
| .clickable-tile:pressed | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.05), 8, 0, 0, 2) |
| .tile-completed | -fx-background-color | #ffffff |
| .tile-completed | -fx-border-color | #e5e7eb |
| .tile-in-progress | -fx-background-color | #ffffff |
| .tile-in-progress | -fx-border-color | #e5e7eb |
| .tile-in-review | -fx-background-color | #ffffff |
| .tile-in-review | -fx-border-color | #e5e7eb |
| .tile-deadline | -fx-background-color | #ffffff |
| .tile-deadline | -fx-border-color | #e5e7eb |
| .tile-overdue | -fx-background-color | #ffffff |
| .tile-overdue | -fx-border-color | #e5e7eb |
| .tile-scheduler | -fx-background-color | #ffffff |
| .tile-scheduler | -fx-border-color | #e5e7eb |
| .tile-actions | -fx-background-color | #ffffff |
| .tile-actions | -fx-border-color | #e5e7eb |
| .tile-students | -fx-border-color | #6f42c1 |
| .tile-meetings | -fx-border-color | #20c997 |
| .tile-title | -fx-text-fill | #374151 |
| .tile-number | -fx-text-fill | #3789cb |
| .tile-subtitle | -fx-text-fill | #a2a3a5 |
| .tile-arrow-icon-filled | -fx-effect | dropshadow(gaussian, #4c57d8, 4, 0.4, 0, 0) |
| .tile-arrow-icon-filled:hover | -fx-effect | dropshadow(gaussian, #3d48c9, 6, 0.5, 0, 0) |
| .tile-overdue-filled | -fx-background-color | #4c57d8 !important |
| .tile-scroll | -fx-background-color | transparent |
| .tile-scroll | -fx-border-color | transparent |
| .tile-scroll .scroll-pane | -fx-background-color | transparent |
| .tile-scroll .viewport | -fx-background-color | transparent |
| .student-type-title | -fx-text-fill | #495057 |
| .student-count | -fx-text-fill | #6f42c1 |
| .student-label | -fx-text-fill | #6c757d |
| .deadline-item | -fx-background-color | #fafafa |
| .deadline-item | -fx-border-color | #f3f4f6 |
| .deadline-item:hover | -fx-background-color | #ffffff |
| .deadline-item:hover | -fx-border-color | #e5e7eb |
| .deadline-item:hover | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.08), 10, 0, 0, 2) |
| .deadline-id | -fx-text-fill | #4b5563 |
| .deadline-title | -fx-text-fill | #111827 |
| .deadline-date | -fx-text-fill | #9ca3af |
| .deadline-critical | -fx-text-fill | #7c3aed |
| .deadline-urgent | -fx-text-fill | #ea580c |
| .deadline-warning | -fx-text-fill | #ca8a04 |
| .deadline-normal | -fx-text-fill | #059669 |
| .overdue-item | -fx-background-color | #fafafa |
| .overdue-item | -fx-border-color | #f3f4f6 |
| .overdue-item:hover | -fx-background-color | #ffffff |
| .overdue-item:hover | -fx-border-color | #e5e7eb |
| .overdue-item:hover | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.08), 10, 0, 0, 2) |
| .overdue-id | -fx-text-fill | #4b5563 |
| .overdue-title | -fx-text-fill | #111827 |
| .overdue-date | -fx-text-fill | #9333ea |
| .scheduler-info | -fx-text-fill | #2c3e50 |
| .scheduler-card | -fx-background-color | #fafafa |
| .scheduler-card | -fx-border-color | #f3f4f6 |
| .scheduler-card:hover | -fx-background-color | #f8fafc |
| .scheduler-card:hover | -fx-border-color | #3498db |
| .scheduler-card:hover | -fx-effect | dropshadow(gaussian, rgba(52, 152, 219, 0.15), 20, 0, 0, 4) |
| .scheduler-card:pressed | -fx-background-color | #f1f5f9 |
| .scheduler-card:pressed | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.05), 8, 0, 0, 2) |
| .scheduler-card-label | -fx-text-fill | #374151 |
| .view-records-label | -fx-text-fill | #374151 |
| .scheduler-time | -fx-text-fill | #111827 |
| .email-category-title | -fx-text-fill | #495057 |
| .email-type-label | -fx-text-fill | #6c757d |
| .email-count | -fx-text-fill | #3498db |
| .email-count-card | -fx-background-color | #fafafa |
| .email-count-card | -fx-border-color | #f3f4f6 |
| .email-count-card:hover | -fx-background-color | #f8fafc |
| .email-count-card:hover | -fx-border-color | #3498db |
| .email-count-card:hover | -fx-effect | dropshadow(gaussian, rgba(52, 152, 219, 0.15), 20, 0, 0, 4) |
| .email-count-card:pressed | -fx-background-color | #f1f5f9 |
| .email-count-card:pressed | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.05), 8, 0, 0, 2) |
| .email-card-registration | -fx-border-color | #e5e7eb |
| .email-card-registration:hover | -fx-border-color | #3498db |
| .email-card-submission | -fx-border-color | #e5e7eb |
| .email-card-submission:hover | -fx-border-color | #3498db |
| .email-card-deadline | -fx-border-color | #e5e7eb |
| .email-card-deadline:hover | -fx-border-color | #3498db |
| .email-count-number | -fx-text-fill | #4c57d8 |
| .email-count-label | -fx-text-fill | #696a6b |
| .export-action-btn | -fx-background-color | #fafafa |
| .export-action-btn | -fx-border-color | #f3f4f6 |
| .export-action-btn:hover | -fx-background-color | #f8fafc |
| .export-action-btn:hover | -fx-border-color | #3498db |
| .export-action-btn:hover | -fx-effect | dropshadow(gaussian, rgba(52, 152, 219, 0.15), 20, 0, 0, 4) |
| .export-action-btn:pressed | -fx-background-color | #f1f5f9 |
| .export-action-btn:pressed | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.05), 8, 0, 0, 2) |
| .export-btn-today | -fx-border-color | #e5e7eb |
| .export-btn-today:hover | -fx-border-color | #3498db |
| .export-btn-week | -fx-border-color | #e5e7eb |
| .export-btn-week:hover | -fx-border-color | #3498db |
| .export-btn-month | -fx-border-color | #e5e7eb |
| .export-btn-month:hover | -fx-border-color | #3498db |
| .export-btn-title | -fx-text-fill | #111827 |
| .export-btn-subtitle | -fx-text-fill | #6c757d |
| .meeting-item | -fx-background-color | #f8f9fa |
| .meeting-item | -fx-border-color | #dee2e6 |
| .meeting-item:hover | -fx-background-color | #e9ecef |
| .meeting-date | -fx-text-fill | #20c997 |
| .meeting-day | -fx-text-fill | #6c757d |
| .meeting-count | -fx-text-fill | #495057 |
| .quick-action-btn | -fx-background-color | linear-gradient(to bottom, #f8f9fa, #e9ecef) |
| .quick-action-btn | -fx-text-fill | #495057 |
| .quick-action-btn | -fx-border-color | #dee2e6 |
| .quick-action-btn:hover | -fx-background-color | linear-gradient(to bottom, #e9ecef, #dee2e6) |
| .quick-action-btn:hover | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.1), 4, 0, 0, 2) |
| .section-title | -fx-text-fill | #495057 |
| .header-btn-secondary | -fx-background-color | #f3f4f6 |
| .header-btn-secondary | -fx-text-fill | #374151 |
| .header-btn-secondary | -fx-border-color | #e5e7eb |
| .header-btn-secondary:hover | -fx-background-color | #ffffff |
| .header-btn-secondary:hover | -fx-border-color | #d1d5db |
| .header-btn-secondary:hover | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.1), 8, 0, 0, 2) |
| .show-more-btn | -fx-background-color | transparent |
| .show-more-btn | -fx-text-fill | #6b7280 |
| .show-more-btn | -fx-border-color | transparent |
| .show-more-btn:hover | -fx-background-color | #fafafa |
| .show-more-btn:hover | -fx-text-fill | #111827 |
| .search-action-bar | -fx-background-color | #ffffff |
| .search-action-bar | -fx-border-color | #d0d0d0 |
| .full-search-field | -fx-background-color | #ffffff |
| .full-search-field | -fx-border-color | #c2c2c2 |
| .full-search-field:focused | -fx-border-color | #007cba |
| .full-search-field:focused | -fx-effect | dropshadow(gaussian, rgba(0, 124, 186, 0.2), 3, 0, 0, 0) |
| .search-btn | -fx-background-color | #007cba |
| .search-btn | -fx-text-fill | white |
| .search-btn | -fx-border-color | #007cba |
| .search-btn:hover | -fx-background-color | #006ba6 |
| .search-btn:hover | -fx-border-color | #006ba6 |
| .clear-search-btn | -fx-background-color | #666666 |
| .clear-search-btn | -fx-text-fill | white |
| .clear-search-btn | -fx-border-color | #666666 |
| .clear-search-btn:hover | -fx-background-color | #555555 |
| .clear-search-btn:hover | -fx-border-color | #555555 |
| .bulk-actions-btn | -fx-background-color | #f9f9f9 |
| .bulk-actions-btn | -fx-text-fill | #303030 |
| .bulk-actions-btn | -fx-border-color | #c2c2c2 |
| .bulk-actions-btn:hover | -fx-background-color | #e9e9e9 |
| .bulk-actions-btn:hover | -fx-border-color | #adadad |
| .bulk-actions-btn:disabled | -fx-background-color | #f9f9f9 |
| .bulk-actions-btn:disabled | -fx-text-fill | #999999 |
| .filter-btn | -fx-background-color | #f9f9f9 |
| .filter-btn | -fx-text-fill | #303030 |
| .filter-btn | -fx-border-color | #c2c2c2 |
| .filter-btn:hover | -fx-background-color | #e9e9e9 |
| .filter-btn:hover | -fx-border-color | #adadad |
| .view-btn | -fx-background-color | #f9f9f9 |
| .view-btn | -fx-text-fill | #303030 |
| .view-btn | -fx-border-color | #c2c2c2 |
| .view-btn:hover | -fx-background-color | #e9e9e9 |
| .view-btn:hover | -fx-border-color | #adadad |
| .active-filters-label | -fx-text-fill | #303030 |
| .filter-item | -fx-background-color | #e7f3ff |
| .filter-item | -fx-border-color | #3498db |
| .filter-tag | -fx-text-fill | #2980b9 |
| .filter-remove-btn | -fx-background-color | transparent |
| .filter-remove-btn | -fx-text-fill | #2980b9 |
| .filter-remove-btn:hover | -fx-text-fill | #1f4e79 |
| .clear-filters-btn | -fx-background-color | #dc3545 |
| .clear-filters-btn | -fx-text-fill | white |
| .clear-filters-btn:hover | -fx-background-color | #c82333 |
| .table-view | -fx-background-color | #ffffff |
| .table-view | -fx-border-color | #d0d0d0 |
| .table-view | -fx-table-cell-border-color | #d0d0d0 |
| .table-view .column-header-background | -fx-background-color | #f1f1f1 |
| .table-view .column-header | -fx-background-color | #f1f1f1 |
| .table-view .column-header | -fx-border-color | #d0d0d0 |
| .table-view .column-header | -fx-text-fill | #303030 |
| .table-view .column-header:hover | -fx-background-color | #e6e6e6 |
| .table-view .table-row-cell | -fx-background-color | #ffffff |
| .table-view .table-row-cell | -fx-border-color | #d0d0d0 |
| .table-view .table-row-cell:odd | -fx-background-color | #f9f9f9 |
| .table-view .table-row-cell:hover | -fx-background-color | #f0f8ff |
| .table-view .table-row-cell:selected | -fx-background-color | #cce7ff |
| .table-view .table-row-cell:selected | -fx-border-color | #007cba |
| .table-view .table-cell | -fx-border-color | #d0d0d0 |
| .table-view .table-cell | -fx-text-fill | #303030 |
| .sticky-column | -fx-background-color | #f9f9f9 |
| .sticky-column | -fx-border-color | #d0d0d0 |
| .sticky-column .check-box .box | -fx-background-color | #ffffff |
| .sticky-column .check-box .box | -fx-border-color | #c2c2c2 |
| .sticky-column .check-box:hover .box | -fx-border-color | #007cba |
| .sticky-column .check-box:selected .box | -fx-background-color | #007cba |
| .sticky-column .check-box:selected .box | -fx-border-color | #007cba |
| .sticky-column .check-box:selected .mark | -fx-background-color | #ffffff |
| .grid-checkbox .box | -fx-background-color | #ffffff |
| .grid-checkbox .box | -fx-border-color | #c2c2c2 |
| .grid-checkbox .mark | -fx-background-color | transparent |
| .grid-checkbox:hover .box | -fx-border-color | #007cba |
| .grid-checkbox:selected .box | -fx-background-color | #007cba |
| .grid-checkbox:selected .box | -fx-border-color | #007cba |
| .grid-checkbox:selected .mark | -fx-background-color | #ffffff |
| .grid-header-checkbox .box | -fx-background-color | #ffffff |
| .grid-header-checkbox .box | -fx-border-color | #c2c2c2 |
| .grid-header-checkbox .mark | -fx-background-color | transparent |
| .grid-header-checkbox:hover .box | -fx-border-color | #007cba |
| .grid-header-checkbox:selected .box | -fx-background-color | #007cba |
| .grid-header-checkbox:selected .box | -fx-border-color | #007cba |
| .grid-header-checkbox:selected .mark | -fx-background-color | #ffffff |
| .sticky-header | -fx-background-color | #f1f1f1 |
| .sticky-header | -fx-border-color | #d0d0d0 |
| .sticky-header | -fx-text-fill | #303030 |
| .table-container | -fx-background-color | #ffffff |
| .table-container | -fx-border-color | #d0d0d0 |
| .content-title | -fx-text-fill | #2c3e50 |
| .pagination-bar | -fx-background-color | #ffffff |
| .pagination-bar | -fx-border-color | #d0d0d0 |
| .pagination-label | -fx-text-fill | #303030 |
| .records-combo | -fx-background-color | #ffffff |
| .records-combo | -fx-border-color | #c2c2c2 |
| .page-info | -fx-text-fill | #303030 |
| .records-info | -fx-text-fill | #303030 |
| .selected-info | -fx-text-fill | #007cba |
| .pagination-btn | -fx-background-color | #ffffff |
| .pagination-btn | -fx-border-color | #c2c2c2 |
| .pagination-btn | -fx-text-fill | #303030 |
| .pagination-btn:hover | -fx-background-color | #f0f8ff |
| .pagination-btn:hover | -fx-border-color | #007cba |
| .pagination-btn:hover | -fx-text-fill | #007cba |
| .pagination-btn:disabled | -fx-text-fill | #999999 |
| .pagination-btn-active | -fx-background-color | #007cba |
| .pagination-btn-active | -fx-text-fill | #ffffff |
| .pagination-btn-active | -fx-border-color | #007cba |
| .pagination-btn-active:hover | -fx-background-color | #006ba6 |
| .pagination-btn-active:hover | -fx-border-color | #006ba6 |
| .timeline-container | -fx-background-color | #f8f9fa |
| .timeline-header | -fx-background-color | #ffffff |
| .timeline-header | -fx-border-color | #e0e0e0 |
| .month-navigation | -fx-background-color | #ffffff |
| .month-year-label | -fx-text-fill | #2c3e50 |
| .nav-button | -fx-background-color | #3498db |
| .nav-button | -fx-text-fill | white |
| .nav-button:hover | -fx-background-color | #2980b9 |
| .today-button | -fx-background-color | #95a5a6 |
| .today-button | -fx-text-fill | white |
| .today-button:hover | -fx-background-color | #7f8c8d |
| .add-meeting-button | -fx-background-color | #27ae60 |
| .add-meeting-button | -fx-text-fill | white |
| .add-meeting-button:hover | -fx-background-color | #229954 |
| .day-header-grid | -fx-background-color | #f5f6fa |
| .day-header-grid | -fx-border-color | #e0e0e0 |
| .day-header | -fx-text-fill | #555555 |
| .calendar-container | -fx-background-color | #ffffff |
| .calendar-grid | -fx-background-color | #ffffff |
| .calendar-grid | -fx-border-color | #e0e0e0 |
| .calendar-day-cell | -fx-background-color | #ffffff |
| .calendar-day-cell | -fx-border-color | #e0e0e0 |
| .calendar-day-cell:hover | -fx-background-color | #f0f8ff |
| .calendar-day-cell.empty-day | -fx-background-color | #fafafa |
| .calendar-day-cell.empty-day:hover | -fx-background-color | #fafafa |
| .calendar-day-cell.today | -fx-background-color | #e8f5e9 |
| .calendar-day-cell.today | -fx-border-color | #27ae60 |
| .calendar-day-cell.today:hover | -fx-background-color | #c8e6c9 |
| .calendar-day-cell.selected-day | -fx-background-color | #e3f2fd |
| .calendar-day-cell.selected-day | -fx-border-color | #3498db |
| .calendar-day-cell.selected-day:hover | -fx-background-color | #bbdefb |
| .calendar-day-cell.has-meetings | -fx-background-color | #fff9e6 |
| .calendar-day-cell.has-meetings:hover | -fx-background-color | #fff3cd |
| .day-number | -fx-text-fill | #333333 |
| .meeting-count-badge | -fx-background-color | #e74c3c |
| .meeting-count-badge | -fx-text-fill | white |
| .details-panel | -fx-background-color | #ffffff |
| .details-panel | -fx-border-color | #e0e0e0 |
| .details-header | -fx-background-color | #f5f6fa |
| .details-header | -fx-border-color | #e0e0e0 |
| .details-header:hover | -fx-background-color | #ebedf2 |
| .details-title-label | -fx-text-fill | #2c3e50 |
| .toggle-indicator | -fx-text-fill | #7f8c8d |
| .details-scroll-pane | -fx-background-color | #ffffff |
| .details-scroll-pane > .viewport | -fx-background-color | #ffffff |
| .details-content | -fx-background-color | #ffffff |
| .details-date-label | -fx-text-fill | #34495e |
| .no-meetings-label | -fx-text-fill | #95a5a6 |
| .meeting-card | -fx-background-color | #f8f9fa |
| .meeting-card | -fx-border-color | #dee2e6 |
| .meeting-card | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.1), 3, 0, 0, 1) |
| .meeting-card:hover | -fx-background-color | #e9ecef |
| .meeting-card:hover | -fx-border-color | #3498db |
| .meeting-card:hover | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.15), 5, 0, 0, 2) |
| .meeting-time | -fx-text-fill | #3498db |
| .meeting-title | -fx-text-fill | #2c3e50 |
| .meeting-description | -fx-text-fill | #555555 |
| .meeting-location | -fx-text-fill | #7f8c8d |
| .meeting-duration | -fx-text-fill | #7f8c8d |
| .meeting-action-btn | -fx-background-color | #3498db |
| .meeting-action-btn | -fx-text-fill | white |
| .meeting-action-btn:hover | -fx-background-color | #2980b9 |
| .meeting-action-btn.delete-btn | -fx-background-color | #e74c3c |
| .meeting-action-btn.delete-btn:hover | -fx-background-color | #c0392b |
| .main-content-area | -fx-background-color | #f8f9fa |
| .details-panel-bottom | -fx-background-color | #ffffff |
| .details-panel-bottom | -fx-border-color | #e0e0e0 |
| .details-header-bottom | -fx-background-color | #2c3e50 |
| .details-header-bottom | -fx-border-color | #1a252f |
| .details-header-bottom:hover | -fx-background-color | #34495e |
| .details-header-bottom .details-date-label | -fx-text-fill | #ffffff |
| .details-header-bottom .toggle-indicator | -fx-text-fill | #ffffff |
| .details-scroll-pane-horizontal | -fx-background-color | #f8f9fa |
| .details-scroll-pane-horizontal > .viewport | -fx-background-color | #f8f9fa |
| .details-scroll-pane-horizontal .scroll-bar:horizontal .thumb | -fx-background-color | #bdc3c7 |
| .details-scroll-pane-horizontal .scroll-bar:horizontal .track | -fx-background-color | #ecf0f1 |
| .meetings-list-container-horizontal | -fx-background-color | #f8f9fa |
| .settings-container | -fx-background-color | #f8f9fa |
| .settings-header | -fx-background-color | #ffffff |
| .settings-header | -fx-border-color | #e0e0e0 |
| .settings-title | -fx-text-fill | #2c3e50 |
| .save-settings-btn | -fx-background-color | linear-gradient(to bottom, #3498db, #2980b9) |
| .save-settings-btn | -fx-text-fill | white |
| .save-settings-btn | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.1), 2, 0, 0, 1) |
| .save-settings-btn:hover | -fx-background-color | linear-gradient(to bottom, #2980b9, #21618c) |
| .save-settings-btn:hover | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.2), 4, 0, 0, 2) |
| .settings-tab-pane | -fx-background-color | #ffffff |
| .settings-tab-pane .tab-header-area | -fx-background-color | #ffffff |
| .settings-tab-pane .tab-header-area | -fx-border-color | #e0e0e0 |
| .settings-tab-pane .tab-header-area .tab-header-background | -fx-background-color | #ffffff |
| .settings-tab | -fx-background-color | #ffffff |
| .settings-tab:selected | -fx-background-color | #3498db |
| .settings-tab .tab-label | -fx-text-fill | #2c3e50 |
| .settings-tab:selected .tab-label | -fx-text-fill | white |
| .settings-scroll-pane | -fx-background-color | #ffffff |
| .settings-scroll-pane > .viewport | -fx-background-color | #ffffff |
| .settings-content | -fx-background-color | #ffffff |
| .settings-section | -fx-background-color | #ffffff |
| .settings-section | -fx-border-color | #e0e0e0 |
| .section-title | -fx-text-fill | #2c3e50 |
| .subsection-label | -fx-text-fill | #34495e |
| .setting-row Label | -fx-text-fill | #555555 |
| .setting-row ComboBox | -fx-background-color | white |
| .setting-row ComboBox | -fx-border-color | #d0d0d0 |
| .setting-row PasswordField | -fx-background-color | white |
| .setting-row PasswordField | -fx-border-color | #d0d0d0 |
| .setting-row PasswordField:focused | -fx-border-color | #3498db |
| .setting-row CheckBox | -fx-text-fill | #555555 |
| .setting-row Spinner | -fx-background-color | white |
| .setting-row Spinner | -fx-border-color | #d0d0d0 |
| .setting-row TextArea | -fx-background-color | white |
| .setting-row TextArea | -fx-border-color | #d0d0d0 |
| .setting-row TextArea:focused | -fx-border-color | #3498db |
| .help-text | -fx-text-fill | #7f8c8d |
| .variables-list | -fx-background-color | #f8f9fa |
| .variables-list | -fx-border-color | #e0e0e0 |
| .variable-item | -fx-text-fill | #34495e |
| .test-connection-btn | -fx-background-color | #3498db |
| .test-connection-btn | -fx-text-fill | white |
| .test-connection-btn:hover | -fx-background-color | #2980b9 |
| .login-root | -fx-background-color | linear-gradient(to bottom right, #2c3e50, #3498db) |
| .login-container | -fx-background-color | white |
| .login-container | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.3), 20, 0, 0, 5) |
| .app-logo | -fx-fill | #2c3e50 |
| .app-subtitle | -fx-fill | #7f8c8d |
| .form-label | -fx-text-fill | #34495e |
| .form-input | -fx-background-color | white |
| .form-input | -fx-border-color | #bdc3c7 |
| .form-input:focused | -fx-border-color | #3498db |
| .form-input:focused | -fx-effect | dropshadow(gaussian, rgba(52, 152, 219, 0.3), 5, 0, 0, 0) |
| .error-message | -fx-text-fill | #e74c3c |
| .remember-checkbox | -fx-text-fill | #34495e |
| .forgot-link | -fx-text-fill | #3498db |
| .forgot-link:hover | -fx-text-fill | #2980b9 |
| .login-button | -fx-background-color | #3498db |
| .login-button | -fx-text-fill | white |
| .login-button:hover | -fx-background-color | #2980b9 |
| .login-button:hover | -fx-effect | dropshadow(gaussian, rgba(52, 152, 219, 0.5), 10, 0, 0, 3) |
| .login-button:pressed | -fx-background-color | #21618c |
| .login-button:disabled | -fx-background-color | #95a5a6 |
| .register-text | -fx-text-fill | #7f8c8d |
| .register-link | -fx-text-fill | #3498db |
| .register-link:hover | -fx-text-fill | #2980b9 |
| .info-text | -fx-text-fill | #95a5a6 |
| .loading-overlay | -fx-background-color | rgba(0, 0, 0, 0.5) |
| .loading-box | -fx-background-color | white |
| .loading-box | -fx-effect | dropshadow(gaussian, rgba(0, 0, 0, 0.5), 20, 0, 0, 5) |
| .loading-text | -fx-text-fill | #34495e |
| .user-label | -fx-text-fill | white |
| .logout-btn | -fx-background-color | #e74c3c |
| .logout-btn | -fx-text-fill | white |
| .logout-btn:hover | -fx-background-color | #c0392b |
| .scanner-status-box | -fx-background-color | rgba(255, 255, 255, 0.05) |
| .scanner-label | -fx-text-fill | #ecf0f1 |
| .scanner-status-disconnected | -fx-text-fill | #e74c3c |
| .scanner-status-connected | -fx-text-fill | #27ae60 |
| .scanner-status-scanning | -fx-text-fill | #f39c12 |
| .scanner-btn | -fx-background-color | #3498db |
| .scanner-btn | -fx-text-fill | white |
| .scanner-btn:hover | -fx-background-color | #2980b9 |
| .scanner-btn:pressed | -fx-background-color | #21618c |
| .import-export-scroll | -fx-background-color | #ecf0f1 |
| .import-export-scroll > .viewport | -fx-background-color | #ecf0f1 |
| .import-export-container | -fx-background-color | #ecf0f1 |
| .section-box | -fx-background-color | white |
| .section-box | -fx-effect | dropshadow(gaussian, rgba(0,0,0,0.15), 12, 0, 0, 3) |
| .section-box | -fx-border-color | #e0e0e0 |
| .section-title | -fx-text-fill | #2c3e50 |
| .section-subtitle | -fx-text-fill | #34495e |
| .help-text | -fx-text-fill | #7f8c8d |
| .info-box | -fx-background-color | #e8f4f8 |
| .info-box | -fx-border-color | #3498db |
| .info-title | -fx-text-fill | #2980b9 |
| .format-label | -fx-text-fill | #34495e |
| .format-detail | -fx-text-fill | #7f8c8d |
| .note-text | -fx-text-fill | #95a5a6 |
| .log-section | -fx-background-color | white |
| .log-section | -fx-effect | dropshadow(gaussian, rgba(0,0,0,0.1), 10, 0, 0, 2) |
| .log-area | -fx-control-inner-background | #f8f9fa |
| .log-area | -fx-text-fill | #2c3e50 |
| .log-area | -fx-border-color | #bdc3c7 |
| .page-title | -fx-text-fill | #2c3e50 |

## Inline FXML Color Overrides

- src/main/resources/ui/import-export.fxml:110 ->       <VBox spacing="5" styleClass="warning-box" style="-fx-background-color  #fff3cd; -fx-border-color  #ffc107; -fx-border-width  2; -fx-padding  10; -fx-background-radius  5; -fx-border-radius  5;">
- src/main/resources/ui/import-export.fxml:111 ->           <Label text="%importexport.import.warning.title" styleClass="warning-title" style="-fx-font-weight  bold; -fx-font-size  15px; -fx-text-fill  #856404;"/>
- src/main/resources/ui/import-export.fxml:113 ->                  wrapText="true" styleClass="warning-text" style="-fx-font-size  14px; -fx-text-fill  #856404;"/>
- src/main/resources/ui/thesis-grid.fxml:189 ->            style="-fx-background-color  #ecf0f1; -fx-background-radius  8; -fx-border-color  #bdc3c7; -fx-border-width  1; -fx-border-radius  8;">
- src/main/resources/ui/thesis-grid.fxml:192 ->               style="-fx-padding  10; -fx-background-color  #dfe6e9; -fx-background-radius  7 0 0 7; -fx-border-color  #bdc3c7; -fx-border-width  0 1 0 0;">
- src/main/resources/ui/thesis-grid.fxml:193 ->            <Label text="%thesisgrid.activefilters" style="-fx-font-weight  bold; -fx-text-fill  #2d3436; -fx-font-size  14px;" />
- src/main/resources/ui/thesis-grid.fxml:194 ->            <Separator style="-fx-background-color  #b2bec3;" />
- src/main/resources/ui/thesis-grid.fxml:197 ->                    style="-fx-background-color  #e74c3c; -fx-text-fill  white; -fx-font-weight  bold; -fx-padding  6 16; -fx-background-radius  15; -fx-cursor  hand; -fx-font-size  13px;" />
- src/main/resources/ui/thesis-grid.fxml:201 ->                     style="-fx-background-color  transparent; -fx-background  transparent;" 

## Unique Color Tokens

- #004899
- #006ba6
- #007cba
- #047857
- #059669
- #111827
- #1a252f
- #1f4e79
- #20c997
- #21618c
- #229954
- #27ae60
- #2980b9
- #2c3e50
- #303030
- #333333
- #34495e
- #3498db
- #34b939
- #374151
- #3789cb
- #3d48c9
- #3fab2a
- #495057
- #4b5563
- #4c57d8
- #555555
- #666666
- #696a6b
- #6b7280
- #6c757d
- #6cbc48
- #6f42c1
- #6fc33b
- #7bbd11
- #7c3aed
- #7f8c8d
- #9333ea
- #94cd18
- #95a5a6
- #999999
- #9ca3af
- #a2a3a5
- #adadad
- #adb5bd
- #bbdefb
- #bdc3c7
- #c0392b
- #c2c2c2
- #c82333
- #c8e6c9
- #ca8a04
- #cce7ff
- #d0d0d0
- #d1d5db
- #dc3545
- #dee2e6
- #e0e0e0
- #e3f2fd
- #e5e7eb
- #e6e6e6
- #e74c3c
- #e7f3ff
- #e8f4f8
- #e8f5e9
- #e9e9e9
- #e9ecef
- #ea580c
- #ebedf2
- #ecf0f1
- #f0f8ff
- #f1f1f1
- #f1f3f4
- #f1f5f9
- #f39c12
- #f3f4f6
- #f5f6fa
- #f8f9fa
- #f8fafc
- #f9f9f9
- #fafafa
- #fff3cd
- #fff9e6
- #ffffff
- rgba(0, 0, 0, 0.03)
- rgba(0, 0, 0, 0.05)
- rgba(0, 0, 0, 0.08)
- rgba(0, 0, 0, 0.1)
- rgba(0,0,0,0.1)
- rgba(0, 0, 0, 0.15)
- rgba(0,0,0,0.15)
- rgba(0, 0, 0, 0.2)
- rgba(0, 0, 0, 0.3)
- rgba(0, 0, 0, 0.5)
- rgba(0, 124, 186, 0.2)
- rgba(149, 165, 166, 0.2)
- rgba(255, 255, 255, 0.05)
- rgba(255, 255, 255, 0.1)
- rgba(52, 152, 219, 0.1)
- rgba(52, 152, 219, 0.15)
- rgba(52, 152, 219, 0.2)
- rgba(52, 152, 219, 0.3)
- rgba(52, 152, 219, 0.5)
- transparent
- white
