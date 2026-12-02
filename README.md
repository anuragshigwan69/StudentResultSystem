# Student Result Processing System

A desktop application built with **Java Swing** that lets you enter student marks, then automatically calculates the total, percentage, CGPA, grade, pass/fail result and class rank. Records are stored in a plain CSV file, and report cards can be exported as text files.

The project is a single Java file with no external libraries or build tools, so it runs anywhere a JDK is installed.

![Java](https://img.shields.io/badge/Java-8%2B-orange)
![GUI](https://img.shields.io/badge/GUI-Swing-blue)
![Dependencies](https://img.shields.io/badge/dependencies-none-brightgreen)

---

## Features

- **Student entry form** for roll number, name and marks in five subjects, with full input validation
- **Automatic calculations** for total, percentage, CGPA, grade and PASS/FAIL result
- **Class ranking** with ties sharing the same rank
- **Add, update and delete** records, with confirmation before overwriting or deleting
- **Persistent storage** in `students.csv`, loaded automatically on startup
- **Live search** by roll number or name
- **Sortable result table** (click any column header) with colour-coded grades, results and rank badges, and failing marks in red
- **Dashboard cards** showing total students, passed, failed, class average and topper
- **Report card preview** that updates when you select a student
- **Export** a single report card or all report cards as `.txt` files
- **Keyboard friendly**: press Enter to move between fields, and Enter in the last marks field to save

---

## Requirements

- **JDK 8 or later** (check with `java -version` and `javac -version`)

No Maven, Gradle or third-party libraries are needed.

---

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/<your-username>/<your-repo-name>.git
cd <your-repo-name>
```

### 2. Compile

```bash
javac -encoding UTF-8 StudentResultSystem.java
```

### 3. Run

```bash
java StudentResultSystem
```

The `students.csv` data file is created in the folder you run the program from, the first time you save a student.

---

## How to Use

| Task | How |
|------|-----|
| **Add a student** | Fill in roll number, name and all five marks, then click **Save Student** |
| **Update a student** | Click the row in the table (the form fills automatically), change the values, then click **Save Student** and confirm the update |
| **Delete a student** | Select a row, then click **Delete Selected** and confirm |
| **Clear the form** | Click **Clear Form** |
| **Search** | Type in the search box to filter by roll number or name |
| **Sort** | Click a column header in the result table |
| **View a report card** | Select a student; the preview appears below the table |
| **Export one report card** | Select a student, then click **Export Report Card** |
| **Export all report cards** | Click **Export All Report Cards** above the table |

Saving a student with an existing roll number asks whether you want to update that record.

---

## Calculation Rules

**Pass condition:** a student must score at least **40** in **every** subject. Scoring below 40 in any one subject means the overall result is FAIL.

**Percentage**

```
percentage = total marks * 100 / (100 * number of subjects)
```

**CGPA**

```
CGPA = percentage / 9.5     (capped at 10.0)
```

**Grade**

| Percentage | Grade |
|-----------|-------|
| 90 and above | O |
| 80 to 89.99 | A+ |
| 70 to 79.99 | A |
| 60 to 69.99 | B+ |
| 50 to 59.99 | B |
| Below 50 (but passed) | C |
| Failed any subject | F |

**Rank:** students are ranked by total marks. Rank is `1 + number of students with a higher total`, so students with equal totals share the same rank.

---

## Data File Format

Records are stored in `students.csv`, one student per line, as:

```
roll,name,marks1,marks2,marks3,marks4,marks5
```

Example:

```csv
101,Aarav Patil,88,76,91,84,79
102,Sneha Kulkarni,72,65,80,70,68
103,Rohan Deshmukh,35,58,62,49,55
```

Notes:

- Commas typed into a student name are replaced with a space so the file stays valid.
- Lines that are corrupted or have the wrong number of columns are skipped when loading instead of crashing the app.
- The file is rewritten every time you add, update or delete a record.

---

## Sample Report Card

```
==================================================================
                       STUDENT REPORT CARD
          Diploma in Computer Engineering - Semester VI
==================================================================
Roll Number  : 101
Student Name : Aarav Patil
Issued On    : 02 Dec 2026, 10:30
------------------------------------------------------------------
Subject                                      Marks    Max   Status
------------------------------------------------------------------
Advanced Java Programming                       88    100     Pass
Mobile Application Development                  76    100     Pass
Software Testing                                91    100     Pass
Web Based Application Development               84    100     Pass
Emerging Trends in Computer Engineering         79    100     Pass
------------------------------------------------------------------
Total Marks                   : 418 / 500
Percentage                    : 83.60%
CGPA                          : 8.80 / 10
Grade                         : A+
Class Rank                    : 1 of 3 students
Final Result                  : PASS
==================================================================
CGPA = Percentage / 9.5.  A student must score at least 40 in every subject to pass.
==================================================================
```

---

## Customisation

All settings are constants at the top of `StudentResultSystem.java`:

```java
private static final String[] SUBJECTS = { ... };   // full subject names
private static final String[] CODES    = { ... };   // short codes shown as table headers
private static final int MAX_MARKS     = 100;       // maximum marks per subject
private static final int PASS_MARKS    = 40;        // minimum marks to pass each subject
private static final String DATA_FILE  = "students.csv";
private static final String COURSE_LINE = "Diploma in Computer Engineering - Semester VI";
```

Colours and fonts are defined just below them if you want to restyle the interface.

> **Important:** `SUBJECTS` and `CODES` must have the same number of entries. If you change the number of subjects, existing rows in `students.csv` will no longer match and will be skipped on load, so start with a fresh data file.

---

## Project Structure

```
.
├── StudentResultSystem.java   # the whole application
├── students.csv               # created automatically when you save a record
└── README.md
```

Inside `StudentResultSystem.java`:

| Part | Responsibility |
|------|---------------|
| `Student` (inner class) | Holds marks and computes total, percentage, CGPA, grade and pass status |
| `buildHeader`, `buildBody`, `buildFooter` | Construct the interface |
| `saveStudent`, `deleteSelected`, `clearForm` | Form actions and validation |
| `calculateAll`, `refreshAll` | Recalculate results, assign ranks and refresh the table and dashboard |
| `saveToFile`, `loadFromFile` | CSV storage |
| `buildReportCard`, `exportSelectedReport`, `exportAllReports` | Report card generation and export |
| Custom Swing components | Rounded cards, fields, buttons, badges, table renderers and scroll bars |

---

## Troubleshooting

**Garbled characters when compiling:** compile with `-encoding UTF-8`, as shown above.

**The window looks different on my system:** the app uses Segoe UI and Consolas when available and falls back to your system's default sans-serif and monospaced fonts otherwise.

**My records disappeared:** the data file is read from the folder you start the program in. Run `java StudentResultSystem` from the same folder every time, or the app will start with an empty list.

**"Could not save data file" error:** make sure the current folder is writable.

---

## Suggested `.gitignore`

Student records can be personal data, so it is a good idea not to commit them:

```
*.class
students.csv
```

---

## Contributing

Suggestions and pull requests are welcome. For larger changes, please open an issue first to discuss what you would like to change.

---

## License

This project is released under the [MIT License](LICENSE). Add a `LICENSE` file to your repository, or replace this section with the license you prefer.

---

## Author

Created by **<your name>**. Replace this line with your name and a link to your GitHub profile.
