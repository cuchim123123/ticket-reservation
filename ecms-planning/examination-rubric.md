**FINAL REPORT EXAMINATION**

**Course: REQUIREMENTS ANALYSIS AND DESIGN**

*Format: Group work – Written report + Presentation & Product demo*

###### **1. Examination format**

Students work in their registered groups to carry out a requirements analysis and design project for a specific, assigned management information system.

The final examination consists of two mandatory components:

- A requirements analysis and design report (soft copy in PDF/Word, submitted before the specified deadline).
- An in-class presentation and product demo (presentation, prototype demonstration, and answering review questions).

###### **Detailed rubric**

| **Criterion**                                     | **CLO**    | **Col.** | **Weight**  | **Excellent (8.5 - 10)**                                                                                                                                                                                                               | **Good (7.0 - 8.4)**                                                                                                             | **Average (5.0 - 6.9)**                                                                                                  | **Poor (0 - 4.9)**                                                                                                        |
| ------------------------------------------------- | ---------- | -------- | ----------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------- |
| Report Formatting                                 | CLO3       | 1        | 10% (10/30) | The report is clearly structured and coherent; free of spelling/grammar errors; attractive, professional presentation.                                                                                                                 | Well structured, with a few minor spelling/grammar errors; acceptable formatting.                                                | Fairly acceptable structure but with noticeable issues in formatting or language expression.                             | Poor structure, many spelling/grammar errors, unprofessional and unappealing presentation.                                |
| Content/Quality – analysis & design documentation | CLO3, CLO4 | 1        | 20% (20/30) | Fully meets 80–100% of the required report content (current-state survey, requirements specification, UML/ERD models, database design, user interface...); accurate analysis, logical solutions, demonstrating in-depth understanding. | Meets 70–80% of the required content; generally accurate but missing some important elements.                                    | Meets 50–70% of the required content; analysis lacks detail or depth.                                                    | Meets less than 50% of the required content; incomplete analysis or poor solution/design.                                 |
| Content/Quality – UI/prototype demo               | CLO3, CLO4 | 2        | 10% (10/70) | The UI/prototype is complete and faithful to the specified design, clearly and coherently illustrates the main business flows, with a smooth experience.                                                                               | The UI/prototype is fairly complete and faithful to the design, with a few minor rough spots or insignificant omissions.         | The UI/prototype reflects only part of the design, is missing many functions, or does not fully match the specification. | No UI/prototype, or one is provided but does not correctly reflect the specified design.                                  |
| Content/Quality – Java implementation demo        | CLO3, CLO4 | 2        | 10% (10/70) | Implements and runs ≥80% of the main functions in Java, with correct business logic, no serious errors, and clearly structured, readable code.                                                                                         | Implements and runs 70–80% of the main functions, relatively stable, with a few minor errors or code that is not entirely clear. | Implements and runs 50–70% of the main functions, with errors or unstable execution.                                     | Implements less than 50% of the main functions, the program has serious errors/does not run, or there is no Java product. |
| Presentation Skills                               | CLO5       | 2        | 10% (10/70) | Confident, clear, engaging, and maintains strong interaction with the audience throughout the presentation.                                                                                                                            | Confident and clear, at times lacking interaction with or engagement of the audience.                                            | Fairly clear but lacking confidence and interaction with the audience.                                                   | Unclear presentation, lacking confidence, no interaction with the audience.                                               |
| Response to Questions                             | CLO4, CLO5 | 2        | 20% (20/70) | Answers all questions correctly and confidently, with complete and thorough explanations.                                                                                                                                              | Answers more than 2/3 of the questions correctly with reasonable confidence.                                                     | Answers more than 1/2 of the questions correctly but lacks depth.                                                        | Answers less than 1/2 of the questions correctly, with poor or unconvincing explanations.                                 |
| Team Participation                                | CLO3, CLO5 | 2        | 20% (20/70) | All members contribute equally to the project work and the presentation.                                                                                                                                                               | About 80% of members actively contribute.                                                                                        | About 60% of members actively contribute.                                                                                | Fewer than 40% of members contribute or show effort within the group.                                                     |



*Total weight: Column 1 (Written report) = 30% = 10% (Report Formatting) + 20% (Content – documentation). Column 2 (Presentation, demo) = 70% = 10% (Content – UI demo) + 10% (Content – Java demo) + 10% (Presentation Skills) + 20% (Response to Questions) + 20% (Team Participation).*

*Note: the lecturer grades the written report (Column 1) independently before the presentation session; Column 2 is graded live during the presentation/demo (including both the UI/prototype demo and the Java program demo), using the detailed rubric above for conversion.*

###### **3. General requirements**

###### **3.1. Mandatory content of the report**

1. Cover page, inner cover page, table of contents, list of figures/tables, and full page numbering.
2. Project introduction: rationale for choosing the topic, objectives, system scope (what the system does and does not do).
3. Survey and description of the current state: description of actual business operations, relevant stakeholders (customers, staff, managers...), current business processes, and problems/limitations to be addressed.
4. **Requirements identification and specification:**

- List of functional requirements – at least 10–15 requirements, each assigned an ID (FR-01, FR-02, …).
- List of non-functional requirements: performance, security, scalability, usability, etc.
- Requirements prioritization table (must-have/should-have/could-have or MoSCoW).

**5. Requirements modeling with UML:**

- An overall Use Case diagram and detailed specifications of at least 5–7 main use cases (actors, preconditions, postconditions, main/alternative flows of events, exception flows).
- A Class Diagram or an Entity–Relationship Diagram (ERD) showing entities, attributes, and relationships.
- Sequence Diagrams or Activity Diagrams for at least 3 important use cases.

6\. Database design: relational schema (list of tables, primary/foreign keys, constraints), optionally accompanied by a data dictionary.

7\. User interface design: wireframes/mockups for the main screens, with an explanation of the navigation flow.

8\. Plan/results of building the illustrative prototype (see Section 3.2).

9\. Conclusion: self-assessment of achieved results, limitations, and future development directions.

10\. Appendix: task assignment table for each member (full name, student ID, tasks, contribution percentage, confirmation signature).

###### **3.2. Prototype/demo requirements**

- UI/prototype part (10%): the group builds at least one prototype that illustrates the specified main use cases — this may be an interactive mockup (Figma) or a basic working application interface; it must correctly reflect the UI design and business flows presented in the report.
- Java implementation demo part (10%): the group must implement and demonstrate live in the Java language (console, Swing/JavaFX, or Java web/Spring…) at least 3–5 of the specified main functions. The program must actually run on the machine during the presentation; mockups may not be used as a substitute for this part.
- Prepare a demo script following the selected use cases, with reasonable sample data for both the UI/prototype part and the Java program part.
- Submit the Java source code together with the report as a compressed file (.zip) or a repository link (GitHub/GitLab…).