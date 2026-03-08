assumptions:

- profungburo employees work on different machines independently and then merges individual data to master record keeping (integrity constraint violations).
- matriculation id of existing students doesnt change when they progress from bachelors to masters degree.


Solution :

- to check for student duplication we need a composite key (student_id + degree + degree_program)
- student's composite key fields must also be duplicated in thesis table for it to function as foreign key, making thesis grid 28 columns wide.
- or we could have a single table that is 38 columns wide.






- Internationalization
- Fragmentation (optional)

Composite key settings: 

Thesis Records  : student_id + degree + field_of_study + submitted_date
single table 38 columns 

<!-- Student Records : student_id + degree + field_of_study -->

<!-- duplicate degree field in thesis table. -->

- add a popup with options to skip or modify conflicting record on db merge

2 thesis same student same descipline - true , when student failed 1st thesis.
2 thesis same student same descipline - false , when student has not yet failed 1st thesis.




