-- Career Compass: Starter Coding Questions & Test Cases for Piston (Python, JavaScript, Java)
-- Run in pgAdmin Query Tool on career_compass_db AFTER seed_career_question_bank.sql.

BEGIN;

WITH topic_lookup AS (
    SELECT tp.topic_id, c.career_name, tech.technology_name, tp.topic_name
    FROM topics tp
    JOIN skills s ON s.skill_id = tp.skill_id
    JOIN technologies tech ON tech.technology_id = s.technology_id
    JOIN careers c ON c.career_id = tech.career_id
),
inserted_questions AS (
    INSERT INTO coding_questions (
        topic_id, title, difficulty, problem_statement, input_format, output_format,
        constraints, starter_code, time_limit_ms, memory_limit_mb, points,
        assessment_mode, evaluation_mode, is_active
    )
    SELECT
        tl.topic_id, q.title, q.difficulty, q.problem_statement, q.input_format, q.output_format,
        q.constraints, q.starter_code::jsonb, 2000, 256, 10,
        'CODE_EXECUTION', 'PISTON_CONSOLE', true
    FROM topic_lookup tl
    JOIN (VALUES
        ('Full Stack Web Developer', 'JavaScript', 'Scope & Closures',
         'Even or Odd', 'EASY',
         'Given an integer N, print "Even" if N is divisible by 2, otherwise print "Odd".',
         'A single integer N on one line.',
         'Print Even or Odd.',
         '-10^6 <= N <= 10^6',
         '{"python":"n = int(input().strip())\n# write your code here\n","javascript":"const fs = require(\"fs\");\nconst n = parseInt(fs.readFileSync(0, \"utf8\").trim(), 10);\n// write your code here\n","java":"import java.util.*;\npublic class Main {\n  public static void main(String[] args) {\n    Scanner sc = new Scanner(System.in);\n    int n = sc.nextInt();\n    // write your code here\n  }\n}\n"}'),

        ('Full Stack Web Developer', 'JavaScript', 'Promises & async/await',
         'Sum of Array Elements', 'EASY',
         'Given N followed by N space-separated integers, print the sum of all integers.',
         'First line contains N. Second line contains N space-separated integers.',
         'Print a single integer representing the sum.',
         '1 <= N <= 1000',
         '{"python":"n = int(input().strip())\narr = list(map(int, input().split()))\nprint(sum(arr))\n","javascript":"const fs = require(\"fs\");\nconst tokens = fs.readFileSync(0, \"utf8\").trim().split(/\\s+/);\nconst n = parseInt(tokens[0], 10);\n// write your code here\n","java":"import java.util.*;\npublic class Main {\n  public static void main(String[] args) {\n    Scanner sc = new Scanner(System.in);\n    int n = sc.nextInt();\n    // write your code here\n  }\n}\n"}'),

        ('Java Backend Developer', 'Data Structures & Algorithms', 'Time Complexity & Hash Tables',
         'Two Sum Indices', 'MEDIUM',
         'Given N, target T, and N integers, print the 0-based indices i j (i < j) of two numbers that add up to T, or -1 if none exist.',
         'First line: N T. Second line: N space-separated integers.',
         'Two space-separated indices or -1.',
         '2 <= N <= 10^4',
         '{"java":"import java.util.*;\npublic class Main {\n  public static void main(String[] args) {\n    Scanner sc = new Scanner(System.in);\n    int n = sc.nextInt();\n    int target = sc.nextInt();\n    int[] nums = new int[n];\n    for (int i = 0; i < n; i++) nums[i] = sc.nextInt();\n    // write your code here\n  }\n}\n","python":"n, target = map(int, input().split())\nnums = list(map(int, input().split()))\n# write your code here\n","javascript":"const fs = require(\"fs\");\nconst tokens = fs.readFileSync(0, \"utf8\").trim().split(/\\s+/).map(Number);\nconst n = tokens[0], target = tokens[1], nums = tokens.slice(2, 2 + n);\n// write your code here\n"}'),

        ('Java Backend Developer', 'Core Java', 'Java Streams & Map/Set',
         'Reverse a String', 'EASY',
         'Given a single-line string S, print S reversed.',
         'A single line string S.',
         'The reversed string.',
         '1 <= |S| <= 1000',
         '{"java":"import java.util.*;\npublic class Main {\n  public static void main(String[] args) {\n    Scanner sc = new Scanner(System.in);\n    String s = sc.nextLine();\n    // write your code here\n  }\n}\n","python":"s = input()\n# write your code here\n","javascript":"const fs = require(\"fs\");\nconst s = fs.readFileSync(0, \"utf8\").replace(/\\r?\\n$/, \"\");\n// write your code here\n"}'),

        ('Data & AI Engineer', 'Python', 'Lists, Dicts & Comprehensions',
         'Count Vowels', 'EASY',
         'Given a string S, count and print the number of vowels (a, e, i, o, u, case-insensitive) in S.',
         'A single line string S.',
         'An integer count.',
         '1 <= |S| <= 1000',
         '{"python":"s = input().strip()\n# write your code here\n","javascript":"const fs = require(\"fs\");\nconst s = fs.readFileSync(0, \"utf8\").trim();\n// write your code here\n","java":"import java.util.*;\npublic class Main {\n  public static void main(String[] args) {\n    Scanner sc = new Scanner(System.in);\n    String s = sc.nextLine().trim();\n    // write your code here\n  }\n}\n"}')
    ) AS q(career_name, tech_name, topic_name, title, difficulty, problem_statement, input_format, output_format, constraints, starter_code)
    ON tl.career_name = q.career_name
       AND tl.technology_name = q.tech_name
       AND tl.topic_name = q.topic_name
    RETURNING coding_id, title
)
INSERT INTO test_cases (coding_id, input_data, expected_output, is_hidden)
SELECT iq.coding_id, tc.input_data, tc.expected_output, tc.is_hidden
FROM inserted_questions iq
JOIN (VALUES
    ('Even or Odd', '4', 'Even', false),
    ('Even or Odd', '7', 'Odd', false),
    ('Even or Odd', '0', 'Even', true),
    ('Even or Odd', '-13', 'Odd', true),

    ('Sum of Array Elements', E'4\n1 2 3 4', '10', false),
    ('Sum of Array Elements', E'3\n10 -2 5', '13', true),

    ('Two Sum Indices', E'4 9\n2 7 11 15', '0 1', false),
    ('Two Sum Indices', E'3 6\n3 2 4', '1 2', true),

    ('Reverse a String', 'career', 'reerac', false),
    ('Reverse a String', 'Java21', '12avaJ', true),

    ('Count Vowels', 'CareerCompass', '4', false),
    ('Count Vowels', 'AEIOUxyz', '5', true)
) AS tc(title, input_data, expected_output, is_hidden)
ON iq.title = tc.title;

COMMIT;
