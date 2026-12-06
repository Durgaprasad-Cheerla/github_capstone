@SCRUM-240
Feature: Dashboard status filters with counts
  The dashboard provides client-side filtering by status and per-status counts.

  @SCRUM-240 @AC1
  Scenario: Filter controls show All/To Read/Reading/Finished with counts
    Given the dashboard is loaded
    When the user views the filter controls
    Then the UI shows filters for All, To Read, Reading, and Finished
    And each filter shows a numeric count
    And All shows the total count of all books

  @SCRUM-240 @AC2
  Scenario: Selecting a status filter shows only matching books without a full page reload
    Given at least one book exists in each status
    When the user selects the Reading filter
    Then only books with status READING are shown
    And the browser does not perform a full page reload

  @SCRUM-240 @AC3
  Scenario: Switching between filters updates immediately and shows active state
    Given at least one book exists
    When the user selects the Finished filter
    Then the Finished filter is visually indicated as active
    When the user selects the All filter
    Then the All filter is visually indicated as active
    And the visible list updates immediately to match the selected filter

  @SCRUM-240 @AC4
  Scenario Outline: Filtered empty-state messaging is specific to the selected filter
    Given the user has no books in <filter>
    When the user selects the <filter> filter
    Then the dashboard shows the empty-state message "<message>"

    Examples:
      | filter    | message                   |
      | TO_READ   | No books in To Read yet.  |
      | READING   | No books in Reading yet.  |
      | FINISHED  | No books in Finished yet. |

  @SCRUM-240 @AC4
  Scenario: Empty shelf message for All filter with no books
    Given the user has no books
    When the user selects the All filter
    Then the dashboard shows the empty-state message "No books yet. Add your first book above."

  @SCRUM-240 @AC5
  Scenario: Add book success updates counts immediately and appears in correct filtered view
    Given the dashboard is loaded
    And the user selects the To Read filter
    When the user adds a book with status TO_READ
    Then the To Read count increases by 1
    And the All count increases by 1
    And the new book appears in the list

  @SCRUM-240 @AC6
  Scenario: Status update success moves book and updates counts immediately
    Given the dashboard is loaded
    And a book exists with status TO_READ
    When the user changes the book status to FINISHED
    Then the Finished count increases by 1
    And the To Read count decreases by 1
    And the book appears under the Finished filter

  @SCRUM-240 @AC7
  Scenario: All filter remains visible and reflects current dataset after changes
    Given the dashboard is loaded
    And the All filter is selected
    When the user adds a book
    Then the list remains visible and includes the new book
    When the user changes the book status
    Then the list remains visible and reflects the current data set

  @SCRUM-240
  Scenario: Add book validation errors do not change counts or list
    Given the dashboard is loaded
    And the current counts are captured
    When the user submits the add form with blank title and author
    Then inline validation errors are shown
    And the counts remain unchanged
    And the list remains unchanged

  @SCRUM-240
  Scenario: Persistence/server error shows global error and does not apply optimistic UI updates
    Given the dashboard is loaded
    And a persistence failure will occur on the next update
    When the user attempts to change a book status
    Then a global error message is shown
    And the book status in the UI is reverted to the previous value
