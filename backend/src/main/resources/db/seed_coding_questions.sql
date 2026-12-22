-- Career Compass: LeetCode-style Coding Questions & Test Cases for Piston (Python, JavaScript, Java)
-- Run the ENTIRE script in pgAdmin Query Tool on career_compass_db AFTER seed_career_question_bank.sql.

BEGIN;

TRUNCATE TABLE coding_submissions, test_cases, coding_questions RESTART IDENTITY CASCADE;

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
        q.constraints, q.starter_code, 2000, 256, 10,
        'CODE_EXECUTION', 'PISTON_CONSOLE', true
    FROM topic_lookup tl
    JOIN (VALUES
        ('Full Stack Web Developer', 'JavaScript', 'Scope & Closures',
         'Even or Odd', 'EASY',
         $$Implement the function isEvenOrOdd(n) that takes an integer n and returns "Even" if n is divisible by 2, or "Odd" otherwise.$$,
         $$Parameter: integer n$$,
         $$Return "Even" or "Odd"$$,
         $$-10^6 <= n <= 10^6$$,
         jsonb_build_object(
           'python', E'def is_even_or_odd(n: int) -> str:\n    # Write your code here\n    return ""\n',
           'javascript', E'function isEvenOrOdd(n) {\n  // Write your code here\n  return "";\n}\n',
           'java', E'class Solution {\n  public static String isEvenOrOdd(int n) {\n    // Write your code here\n    return "";\n  }\n}\n',
           '__driver_python', E'{{USER_CODE}}\n\nn = int(input().strip())\nprint(is_even_or_odd(n))\n',
           '__driver_javascript', E'{{USER_CODE}}\n\nconst fs = require("fs");\nconst n = parseInt(fs.readFileSync(0, "utf8").trim(), 10);\nconsole.log(isEvenOrOdd(n));\n',
           '__driver_java', E'import java.util.*;\n{{USER_CODE}}\npublic class Main {\n  public static void main(String[] args) {\n    Scanner sc = new Scanner(System.in);\n    int n = sc.nextInt();\n    System.out.println(Solution.isEvenOrOdd(n));\n  }\n}\n'
         )),

        ('Full Stack Web Developer', 'JavaScript', 'Promises & async/await',
         'Sum of Array Elements', 'EASY',
         $$Implement the function sumArray(nums) that takes an integer array nums and returns the sum of all its elements.$$,
         $$Parameter: integer array nums$$,
         $$Return an integer representing the sum$$,
         $$1 <= nums.length <= 1000$$,
         jsonb_build_object(
           'python', E'def sum_array(nums: list[int]) -> int:\n    # Write your code here\n    return 0\n',
           'javascript', E'function sumArray(nums) {\n  // Write your code here\n  return 0;\n}\n',
           'java', E'class Solution {\n  public static int sumArray(int[] nums) {\n    // Write your code here\n    return 0;\n  }\n}\n',
           '__driver_python', E'{{USER_CODE}}\n\nn = int(input().strip())\nnums = list(map(int, input().split()))\nprint(sum_array(nums))\n',
           '__driver_javascript', E'{{USER_CODE}}\n\nconst fs = require("fs");\nconst tokens = fs.readFileSync(0, "utf8").trim().split(/\\s+/).map(Number);\nconst nums = tokens.slice(1, 1 + tokens[0]);\nconsole.log(sumArray(nums));\n',
           '__driver_java', E'import java.util.*;\n{{USER_CODE}}\npublic class Main {\n  public static void main(String[] args) {\n    Scanner sc = new Scanner(System.in);\n    int n = sc.nextInt();\n    int[] nums = new int[n];\n    for (int i = 0; i < n; i++) nums[i] = sc.nextInt();\n    System.out.println(Solution.sumArray(nums));\n  }\n}\n'
         )),

        ('Java Backend Developer', 'Data Structures & Algorithms', 'Time Complexity & Hash Tables',
         'Two Sum Indices', 'MEDIUM',
         $$Implement twoSum(nums, target) to return a 2-element array [i, j] (i < j) of 0-based indices whose values add up to target, or [-1] if none exist.$$,
         $$Parameters: integer array nums, integer target$$,
         $$Return [i, j] or [-1]$$,
         $$2 <= nums.length <= 10^4$$,
         jsonb_build_object(
           'python', E'def two_sum(nums: list[int], target: int) -> list[int]:\n    # Write your code here\n    return [-1]\n',
           'javascript', E'function twoSum(nums, target) {\n  // Write your code here\n  return [-1];\n}\n',
           'java', E'class Solution {\n  public static int[] twoSum(int[] nums, int target) {\n    // Write your code here\n    return new int[]{-1};\n  }\n}\n',
           '__driver_python', E'{{USER_CODE}}\n\nn, target = map(int, input().split())\nnums = list(map(int, input().split()))\nres = two_sum(nums, target)\nprint(" ".join(map(str, res)))\n',
           '__driver_javascript', E'{{USER_CODE}}\n\nconst fs = require("fs");\nconst tokens = fs.readFileSync(0, "utf8").trim().split(/\\s+/).map(Number);\nconst n = tokens[0], target = tokens[1], nums = tokens.slice(2, 2 + n);\nconsole.log(twoSum(nums, target).join(" "));\n',
           '__driver_java', E'import java.util.*;\n{{USER_CODE}}\npublic class Main {\n  public static void main(String[] args) {\n    Scanner sc = new Scanner(System.in);\n    int n = sc.nextInt();\n    int target = sc.nextInt();\n    int[] nums = new int[n];\n    for (int i = 0; i < n; i++) nums[i] = sc.nextInt();\n    int[] res = Solution.twoSum(nums, target);\n    if (res == null || res.length == 0) res = new int[]{-1};\n    StringBuilder sb = new StringBuilder();\n    for (int i = 0; i < res.length; i++) {\n      if (i > 0) sb.append(" ");\n      sb.append(res[i]);\n    }\n    System.out.println(sb.toString());\n  }\n}\n'
         )),

        ('Java Backend Developer', 'Core Java', 'Java Streams & Map/Set',
         'Reverse a String', 'EASY',
         $$Implement reverseString(s) that takes a string s and returns the reversed string.$$,
         $$Parameter: string s$$,
         $$Return the reversed string$$,
         $$1 <= s.length <= 1000$$,
         jsonb_build_object(
           'python', E'def reverse_string(s: str) -> str:\n    # Write your code here\n    return ""\n',
           'javascript', E'function reverseString(s) {\n  // Write your code here\n  return "";\n}\n',
           'java', E'class Solution {\n  public static String reverseString(String s) {\n    // Write your code here\n    return "";\n  }\n}\n',
           '__driver_python', E'{{USER_CODE}}\n\ns = input()\nprint(reverse_string(s))\n',
           '__driver_javascript', E'{{USER_CODE}}\n\nconst fs = require("fs");\nconst s = fs.readFileSync(0, "utf8").replace(/\\r?\\n$/, "");\nconsole.log(reverseString(s));\n',
           '__driver_java', E'import java.util.*;\n{{USER_CODE}}\npublic class Main {\n  public static void main(String[] args) {\n    Scanner sc = new Scanner(System.in);\n    String s = sc.nextLine();\n    System.out.println(Solution.reverseString(s));\n  }\n}\n'
         )),

        ('Data & AI Engineer', 'Python', 'Lists, Dicts & Comprehensions',
         'Count Vowels', 'EASY',
         $$Implement countVowels(s) that takes a string s and returns the count of vowels (a, e, i, o, u, case-insensitive).$$,
         $$Parameter: string s$$,
         $$Return an integer count$$,
         $$1 <= s.length <= 1000$$,
         jsonb_build_object(
           'python', E'def count_vowels(s: str) -> int:\n    # Write your code here\n    return 0\n',
           'javascript', E'function countVowels(s) {\n  // Write your code here\n  return 0;\n}\n',
           'java', E'class Solution {\n  public static int countVowels(String s) {\n    // Write your code here\n    return 0;\n  }\n}\n',
           '__driver_python', E'{{USER_CODE}}\n\ns = input().strip()\nprint(count_vowels(s))\n',
           '__driver_javascript', E'{{USER_CODE}}\n\nconst fs = require("fs");\nconst s = fs.readFileSync(0, "utf8").trim();\nconsole.log(countVowels(s));\n',
           '__driver_java', E'import java.util.*;\n{{USER_CODE}}\npublic class Main {\n  public static void main(String[] args) {\n    Scanner sc = new Scanner(System.in);\n    String s = sc.nextLine().trim();\n    System.out.println(Solution.countVowels(s));\n  }\n}\n'
         ))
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
    ('Even or Odd', '0', 'Even', false),
    ('Even or Odd', '-13', 'Odd', true),
    ('Even or Odd', '100000', 'Even', true),

    ('Sum of Array Elements', E'4\n1 2 3 4', '10', false),
    ('Sum of Array Elements', E'3\n10 -2 5', '13', false),
    ('Sum of Array Elements', E'1\n42', '42', false),
    ('Sum of Array Elements', E'5\n-5 -10 0 10 5', '0', true),
    ('Sum of Array Elements', E'4\n100 200 300 400', '1000', true),

    ('Two Sum Indices', E'4 9\n2 7 11 15', '0 1', false),
    ('Two Sum Indices', E'3 6\n3 2 4', '1 2', false),
    ('Two Sum Indices', E'2 6\n3 3', '0 1', false),
    ('Two Sum Indices', E'4 10\n1 5 5 9', '0 3', true),
    ('Two Sum Indices', E'3 100\n1 2 3', '-1', true),

    ('Reverse a String', 'career', 'reerac', false),
    ('Reverse a String', 'Java21', '12avaJ', false),
    ('Reverse a String', 'madam', 'madam', false),
    ('Reverse a String', 'Compass', 'ssapmoC', true),
    ('Reverse a String', 'abc123', '321cba', true),

    ('Count Vowels', 'CareerCompass', '4', false),
    ('Count Vowels', 'AEIOUxyz', '5', false),
    ('Count Vowels', 'rhythm', '0', false),
    ('Count Vowels', 'OpenAI', '4', true),
    ('Count Vowels', 'SpringBoot', '3', true)
) AS tc(title, input_data, expected_output, is_hidden)
ON iq.title = tc.title;

COMMIT;
