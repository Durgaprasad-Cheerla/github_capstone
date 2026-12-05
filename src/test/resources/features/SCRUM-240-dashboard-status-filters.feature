@SCRUM-240
Feature: Dashboard status filters and counts
  As a reader
  I want to filter my dashboard by book status and see counts per status
  So that I can quickly understand and manage my reading progress.

  @SCRUM-240 @AC1
  Scenario: Filter controls show All/To Read/Reading/Finished with counts
    Given the dashboard is loaded
    When the user views the status filter controls
    Then the UI shows filters All, To Read, Reading, and Finished
    And each filter shows a numeric count for that status
    And All shows the total count of books

  @SCRUM-240 @AC2
  Scenario Outline: Selecting a status filter shows only matching books without page reload
    Given at least one book exists in status <status>
    And at least one book exists in a different status
    When the user selects the <status> filter
    Then only books with status <status> are shown in the list
    And the page does not fully reload

    Examples:
      | status    |
      | TO_READ   |
      | READING   |
      | FINISHED  |

  @SCRUM-240 @AC3
  Scenario: Switching filters updates the list immediately and indicates the active filter
    Given at least one book exists in status TO_READ
    And at least one book exists in status READING
    When the user selects the TO_READ filter
    Then the TO_READ filter is visually indicated as selected
    And only TO_READ books are shown
    When the user selects the READING filter
    Then the READING filter is visually indicated as selected
    And only READING books are shown

  @SCRUM-240 @AC4
  Scenario Outline: Filtered empty state message is specific to the selected status
    Given no books exist in status <status>
    When the user selects the <status> filter
    Then the dashboard shows an empty-state message specific to <status>

    Examples:
      | status    |
      | TO_READ   |
      | READING   |
      | FINISHED  |

  @SCRUM-240 @AC5
  Scenario: Adding a new book updates counts and appears in the correct filtered views
    Given the dashboard is loaded
    When the user adds a new book with status TO_READ
    Then the counts update immediately
    And the book appears in the All view
    And the book appears in the TO_READ filtered view

  @SCRUM-240 @AC6
  Scenario: Updating a book status updates counts and moves the book without reload
    Given a book exists in status TO_READ
    And the dashboard is loaded
    When the user changes that book status to FINISHED
    Then the counts update immediately
    And the book appears in the FINISHED filtered view
    And the book does not appear in the TO_READ filtered view

  @SCRUM-240 @AC7
  Scenario: All filter remains visible and reflects the current dataset after changes
    Given the All filter is selected
    And the dashboard shows at least one book
    When the user adds a new book
    Then the list remains visible
    And the All view reflects the updated dataset
